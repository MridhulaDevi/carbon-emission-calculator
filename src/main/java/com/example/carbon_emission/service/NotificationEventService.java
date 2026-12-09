package com.example.carbon_emission.service;

import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.entity.SupportTicket;
import com.example.carbon_emission.entity.ActivityLog;
import com.example.carbon_emission.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.Objects;
import java.util.Locale;

@Service
@Transactional
public class NotificationEventService {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public NotificationEventService(
            NotificationService notificationService,
            UserRepository userRepository) {

        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    private void notifyUser(
            User user,
            String type,
            String title,
            String message,
            String page,
            String key) {

        if (user == null || !user.isActive()) {
            return;
        }

        notificationService.createNotification(
                user.getId(),
                type,
                title,
                message,
                page,
                key
        );
    }

    public void notifyAdmins(
            String type,
            String title,
            String message,
            String page,
            String key) {

        for (User admin :
                userRepository.findByRoleAndActiveTrue("ADMIN")) {

            notifyUser(admin, type, title, message, page, key);
        }
    }

    private void notifyOrganizationHeads(
            User employee,
            String title,
            String message,
            String key) {

        notifyOrganizationHeads(
                employee, "EMPLOYEE", title,
                message, "org-employees", key
        );
    }

    private void notifyOrganizationHeads(
            User employee,
            String type,
            String title,
            String message,
            String page,
            String key) {

        if (employee == null ||
                !"EMPLOYEE".equals(employee.getRole()) ||
                employee.getOrganization() == null) {
            return;
        }

        for (User head :
                userRepository.findByOrganization_IdAndRole(
                        employee.getOrganization().getId(),
                        "ORG_HEAD")) {

            notifyUser(head, type, title, message, page, key);
        }
    }

    public void userRegistered(User user) {

        notifyAdmins(
                "USER",
                "New user registered",
                user.getName() + " (" + user.getEmail()
                        + ") has joined CarbonDown.",
                "admin-users",
                "USER_REGISTERED_" + user.getId()
        );

        notifyUser(
                user,
                "WELCOME",
                "Welcome to CarbonDown!",
                "Your account is ready. Start your sustainability journey.",
                "dashboard",
                "WELCOME_" + user.getId()
        );
    }

    public void organizationRequested(
            String email,
            String organizationName,
            String headName) {

        notifyAdmins(
                "ORGANIZATION",
                "New organization application",
                organizationName
                        + " has submitted legal documents for verification. "
                        + "Applicant: " + headName,
                "admin-organizations",
                "ORG_REQUEST_" + email
        );
    }

    public void organizationApproved(
            Long applicationId,
            User head,
            String organizationName) {

        notifyAdmins(
                "ORGANIZATION",
                "Organization approved",
                organizationName + " has been verified and activated.",
                "admin-organizations",
                "ORG_APPROVED_" + applicationId
        );

        notifyUser(
                head,
                "ORGANIZATION",
                "Your organization is approved!",
                organizationName + " is now active. Your workspace is ready.",
                "org-dashboard",
                "ORG_APPROVED_" + applicationId
        );
    }

    public void organizationRejected(
            Long applicationId,
            String organizationName) {

        notifyAdmins(
                "ORGANIZATION",
                "Organization application rejected",
                organizationName + "'s application has been rejected.",
                "admin-organizations",
                "ORG_REJECTED_" + applicationId
        );
    }

    public void employeeAdded(User employee) {

        String key = "EMPLOYEE_ADDED_" + employee.getId();

        String organizationName =
                employee.getOrganization().getName();

        String message = employee.getName()
                + " has been added to " + organizationName + ".";

        notifyAdmins(
                "EMPLOYEE",
                "New employee registered",
                message,
                "admin-organizations",
                key
        );

        notifyOrganizationHeads(
                employee,
                "New employee added",
                message,
                key
        );

        notifyUser(
                employee,
                "WELCOME",
                "Welcome to " + organizationName,
                "Your employee account has been created.",
                "dashboard",
                key
        );
    }

    public void employeeActivated(User employee) {

        String key = "EMPLOYEE_ACTIVATED_"
                + employee.getId() + "_" + UUID.randomUUID();

        String message = employee.getName()
                + " has activated their employee account.";

        notifyAdmins(
                "EMPLOYEE",
                "Employee account activated",
                message,
                "admin-organizations",
                key
        );

        notifyOrganizationHeads(
                employee,
                "Employee account activated",
                message,
                key
        );

        notifyUser(
                employee,
                "EMPLOYEE",
                "Account activated successfully",
                "Your workspace is ready.",
                "dashboard",
                key
        );
    }

    public void employeeDeactivated(User employee) {

        String key = "EMPLOYEE_DEACTIVATED_"
                + employee.getId() + "_" + UUID.randomUUID();

        String message = employee.getName()
                + " has been deactivated in "
                + employee.getOrganization().getName() + ".";

        notifyAdmins(
                "EMPLOYEE",
                "Employee account deactivated",
                message,
                "admin-organizations",
                key
        );

        notifyOrganizationHeads(
                employee,
                "Employee account deactivated",
                message,
                key
        );
    }

    public void supportTicketCreated(SupportTicket ticket) {

        User user = ticket.user;

        String key = "SUPPORT_CREATED_" + ticket.id;

        String ticketNumber = ticket.getTicketNumber();

        notifyUser(
                user,
                "SUPPORT",
                "Support ticket submitted",
                "Your ticket " + ticketNumber
                        + " regarding \"" + ticket.title
                        + "\" has been received.",
                "support",
                key
        );

        notifyAdmins(
                "SUPPORT",
                "New support ticket received",
                user.getName()
                        + " submitted ticket " + ticketNumber
                        + ": " + ticket.title
                        + ". Priority: " + ticket.priority,
                "admin-support",
                key
        );

        notifyOrganizationHeads(
                user,
                "SUPPORT",
                "Employee submitted a support ticket",
                user.getName()
                        + " submitted ticket " + ticketNumber
                        + ". Status: OPEN.",
                "org-employees",
                key
        );
    }

    public void supportTicketUpdated(
            SupportTicket ticket,
            String previousStatus) {

        if (Objects.equals(ticket.status, previousStatus)) {
            return;
        }

        String key = "SUPPORT_" + ticket.id
                + "_" + ticket.status
                + "_" + UUID.randomUUID();

        String title = switch (ticket.status) {

            case "IN_PROGRESS" ->
                    "Support ticket in progress";

            case "RESOLVED" ->
                    "Your support ticket has been resolved!";

            case "REJECTED" ->
                    "Support ticket rejected";

            case "OPEN" ->
                    "Support ticket reopened";

            default ->
                    "Support ticket updated";
        };

        String status = ticket.status.replace("_", " ");

        notifyUser(
                ticket.user,
                "SUPPORT",
                title,
                "Your ticket " + ticket.getTicketNumber()
                        + " regarding \"" + ticket.title
                        + "\" is now " + status
                        + ". Open Support to view details.",
                "support",
                key
        );

        notifyAdmins(
                "SUPPORT",
                "Support ticket " + status.toLowerCase(Locale.ROOT),
                "Ticket " + ticket.getTicketNumber()
                        + " submitted by "
                        + ticket.user.getName()
                        + " changed to " + status + ".",
                "admin-support",
                key
        );

        notifyOrganizationHeads(
                ticket.user,
                "SUPPORT",
                "Employee support ticket updated",
                ticket.user.getName()
                        + "'s ticket " + ticket.getTicketNumber()
                        + " is now " + status + ".",
                "org-employees",
                key
        );
    }

    public void activityCreated(User user, ActivityLog activity) {

        notifyOrganizationHeads(
                user,
                "EMPLOYEE",
                "New employee activity",
                user.getName() + " logged "
                        + activity.getActivityType().replace("_", " ")
                        + " under " + activity.getCategory()
                        + ". Emissions: "
                        + activity.getEmission() + " kg CO2e.",
                "org-dashboard",
                "ACTIVITY_CREATED_" + activity.getId()
        );
    }

    public void activityUpdated(User user, ActivityLog activity) {

        notifyOrganizationHeads(
                user,
                "EMPLOYEE",
                "Employee activity updated",
                user.getName() + " updated a "
                        + activity.getCategory()
                        + " activity. Updated emissions: "
                        + activity.getEmission() + " kg CO2e.",
                "org-dashboard",
                "ACTIVITY_UPDATED_" + activity.getId()
                        + "_" + UUID.randomUUID()
        );
    }

    public void activityDeleted(User user, ActivityLog activity) {

        notifyOrganizationHeads(
                user,
                "EMPLOYEE",
                "Employee activity deleted",
                user.getName() + " deleted a "
                        + activity.getCategory() + " activity.",
                "org-dashboard",
                "ACTIVITY_DELETED_" + activity.getId()
        );
    }

    public void goalCompleted(
            User user,
            Long goalId,
            String goalTitle) {

        String message = user.getName()
                + " successfully completed \""
                + goalTitle + "\".";

        notifyAdmins(
                "GOAL",
                "User completed a sustainability goal",
                message,
                "admin-analytics",
                "ADMIN_GOAL_COMPLETED_" + goalId
        );

        notifyOrganizationHeads(
                user,
                "GOAL",
                "Employee completed a sustainability goal",
                message,
                "org-dashboard",
                "ORG_GOAL_COMPLETED_" + goalId
        );
    }

    public void badgeEarned(
            User user,
            Long badgeId,
            String badgeName) {

        String message = user.getName()
                + " earned the " + badgeName + " badge.";

        notifyAdmins(
                "BADGE",
                "New badge achievement",
                message,
                "adminBadges",
                "ADMIN_BADGE_" + user.getId() + "_" + badgeId
        );

        notifyOrganizationHeads(
                user,
                "BADGE",
                "Employee earned a badge",
                message,
                "org-dashboard",
                "ORG_BADGE_" + user.getId() + "_" + badgeId
        );
    }
}