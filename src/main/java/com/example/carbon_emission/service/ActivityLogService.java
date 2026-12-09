package com.example.carbon_emission.service;

import com.example.carbon_emission.dto.ActivityLogRequest;
import com.example.carbon_emission.entity.ActivityLog;
import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.ActivityLogRepository;
import com.example.carbon_emission.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityRepository;
    private final UserRepository userRepository;
    private final EmissionService emissionService;
    private final NotificationEventService notificationEventService;

    public ActivityLogService(
            ActivityLogRepository activityRepository,
            UserRepository userRepository,
            EmissionService emissionService,
            NotificationEventService notificationEventService) {

        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
        this.emissionService = emissionService;
        this.notificationEventService = notificationEventService;
    }

    @Transactional
    public ActivityLog addActivity(
            ActivityLogRequest request,
            String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        double emission = emissionService.calculateEmission(
                request.getActivityType(),
                request.getQuantity()
        );

        ActivityLog activity = new ActivityLog();

        activity.setCategory(request.getCategory());
        activity.setActivityType(request.getActivityType());
        activity.setQuantity(request.getQuantity());
        activity.setUnit(request.getUnit());
        activity.setLogDate(request.getLogDate());
        activity.setEmission(emission);
        activity.setUser(user);

        ActivityLog saved = activityRepository.save(activity);

        notificationEventService.activityCreated(user, saved);

        return saved;
    }

    public List<ActivityLog> getActivities(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        return activityRepository.findByUser(user);
    }

    @Transactional
    public ActivityLog updateActivity(
            Long id,
            ActivityLogRequest request,
            String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        ActivityLog activity = activityRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Activity not found"));

        if (!activity.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied");
        }

        double emission = emissionService.calculateEmission(
                request.getActivityType(),
                request.getQuantity()
        );

        activity.setCategory(request.getCategory());
        activity.setActivityType(request.getActivityType());
        activity.setQuantity(request.getQuantity());
        activity.setUnit(request.getUnit());
        activity.setLogDate(request.getLogDate());
        activity.setEmission(emission);

        ActivityLog updated = activityRepository.save(activity);

        notificationEventService.activityUpdated(user, updated);

        return updated;
    }

    @Transactional
    public void deleteActivity(Long id, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        ActivityLog activity = activityRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Activity not found"));

        if (!activity.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied");
        }

        activityRepository.delete(activity);

        notificationEventService.activityDeleted(user, activity);
    }
}