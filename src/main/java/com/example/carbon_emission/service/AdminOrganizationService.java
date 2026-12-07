package com.example.carbon_emission.service;

import com.example.carbon_emission.entity.ActivityLog;
import com.example.carbon_emission.entity.Organization;
import com.example.carbon_emission.entity.User;

import com.example.carbon_emission.repository.ActivityLogRepository;
import com.example.carbon_emission.repository.OrganizationRepository;
import com.example.carbon_emission.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.*;

@Service
public class AdminOrganizationService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final ActivityLogRepository activityRepository;

    public AdminOrganizationService(
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            ActivityLogRepository activityRepository) {

        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAnalytics(String month) {

        YearMonth selectedMonth =
                month == null || month.isBlank()
                        ? null
                        : YearMonth.parse(month);

        List<Organization> organizations =
                organizationRepository.findAll();

        List<Map<String, Object>> results =
                new ArrayList<>();

        double platformEmission = 0;
        long platformActivities = 0;
        long platformEmployees = 0;

        for (Organization organization : organizations) {

            List<User> employees =
                    userRepository.findByOrganization_IdAndRole(
                            organization.getId(),
                            "EMPLOYEE"
                    );

            List<ActivityLog> activities =
                    activityRepository
                            .findByUser_Organization_IdAndUser_Role(
                                    organization.getId(),
                                    "EMPLOYEE"
                            );

            List<ActivityLog> validActivities =
                    activities.stream()
                            .filter(a -> a.getLogDate() != null)
                            .filter(a -> a.getEmission() != null)
                            .filter(a ->
                                    Double.isFinite(a.getEmission())
                                    && a.getEmission() >= 0)
                            .toList();

            List<ActivityLog> filteredActivities =
                    validActivities.stream()
                            .filter(a -> selectedMonth == null
                                    || YearMonth.from(a.getLogDate())
                                    .equals(selectedMonth))
                            .toList();

            double totalEmission = filteredActivities.stream()
                    .mapToDouble(ActivityLog::getEmission)
                    .sum();

            long activeEmployees = employees.stream()
                    .filter(User::isActive)
                    .count();

            long trackingEmployees = filteredActivities.stream()
                    .map(a -> a.getUser().getId())
                    .distinct()
                    .count();

            Map<String, Double> categoryEmissions =
                    new LinkedHashMap<>();

            categoryEmissions.put("transport", 0.0);
            categoryEmissions.put("electricity", 0.0);
            categoryEmissions.put("food", 0.0);
            categoryEmissions.put("shopping", 0.0);

            Map<String, Long> categoryActivityCounts =
                    new LinkedHashMap<>();

            categoryActivityCounts.put("transport", 0L);
            categoryActivityCounts.put("electricity", 0L);
            categoryActivityCounts.put("food", 0L);
            categoryActivityCounts.put("shopping", 0L);

            for (ActivityLog activity : filteredActivities) {

                String category =
                        activity.getCategory() == null
                                ? "other"
                                : activity.getCategory()
                                .toLowerCase(Locale.ROOT);

                categoryEmissions.merge(
                        category,
                        activity.getEmission(),
                        Double::sum
                );

                categoryActivityCounts.merge(
                        category,
                        1L,
                        Long::sum
                );
            }

            List<Map<String, Object>> monthlyTrends =
                    new ArrayList<>();

            YearMonth trendEnd = selectedMonth == null
                    ? YearMonth.now()
                    : selectedMonth;

            for (int i = 5; i >= 0; i--) {

                YearMonth trendMonth =
                        trendEnd.minusMonths(i);

                List<ActivityLog> monthlyActivities =
                        validActivities.stream()
                                .filter(a -> YearMonth
                                        .from(a.getLogDate())
                                        .equals(trendMonth))
                                .toList();

                double monthlyEmission =
                        monthlyActivities.stream()
                                .mapToDouble(
                                        ActivityLog::getEmission)
                                .sum();

                Map<String, Object> trend =
                        new LinkedHashMap<>();

                trend.put("month", trendMonth.toString());
                trend.put("emission", monthlyEmission);
                trend.put("activityCount",
                        monthlyActivities.size());

                monthlyTrends.add(trend);
            }

            Map<String, Object> row =
                    new LinkedHashMap<>();

            row.put("id", organization.getId());
            row.put("organizationName", organization.getName());
            row.put("industry", organization.getIndustry());
            row.put("email", organization.getEmail());
            row.put("contactNumber",
                    organization.getContactNumber());

            row.put("createdAt", organization.getCreatedAt());
            row.put("totalEmployees", employees.size());
            row.put("activeEmployees", activeEmployees);
            row.put("trackingEmployees", trackingEmployees);

            row.put("totalEmission", totalEmission);
            row.put("activityCount", filteredActivities.size());

            row.put("averageEmission",
                    trackingEmployees == 0
                            ? 0
                            : totalEmission / trackingEmployees);

            row.put("categoryEmissions", categoryEmissions);
            row.put("categoryActivityCounts",
                    categoryActivityCounts);

            row.put("monthlyTrends", monthlyTrends);

            results.add(row);

            platformEmission += totalEmission;
            platformActivities += filteredActivities.size();
            platformEmployees += employees.size();
        }

        results.sort(
                Comparator.comparingDouble(
                        row -> ((Number)
                                row.get("totalEmission"))
                                .doubleValue()
                )
        );

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("totalOrganizations", organizations.size());
        response.put("totalEmployees", platformEmployees);
        response.put("totalEmission", platformEmission);
        response.put("totalActivities", platformActivities);

        response.put("selectedMonth",
                selectedMonth == null
                        ? "all"
                        : selectedMonth.toString());

        response.put("organizations", results);

        return response;
    }
}