package com.example.carbon_emission.service;

import com.example.carbon_emission.entity.ActivityLog;
import com.example.carbon_emission.entity.Organization;
import com.example.carbon_emission.entity.User;

import com.example.carbon_emission.repository.ActivityLogRepository;
import com.example.carbon_emission.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class OrganizationDashboardService {

    private final OrganizationService organizationService;
    private final ActivityLogRepository activityRepository;
    private final UserRepository userRepository;

    public OrganizationDashboardService(
            OrganizationService organizationService,
            ActivityLogRepository activityRepository,
            UserRepository userRepository) {

        this.organizationService = organizationService;
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboard(
            String email,
            String month,
            String department,
            String category) {

        Organization organization =
                organizationService.getOrganization(email);

        List<User> employees =
                userRepository.findByOrganization_IdAndRole(
                        organization.getId(),
                        "EMPLOYEE"
                );

        YearMonth selectedMonth =
                month == null || month.isBlank()
                        ? YearMonth.now()
                        : YearMonth.parse(month);

        LocalDate startDate = selectedMonth.atDay(1);
        LocalDate endDate = selectedMonth.atEndOfMonth();

        YearMonth previousMonth = selectedMonth.minusMonths(1);

        List<ActivityLog> allActivities =
                activityRepository
                .findByUser_Organization_IdAndUser_Role(
                        organization.getId(),
                        "EMPLOYEE"
                );

        List<User> filteredEmployees = employees.stream()
                .filter(employee ->
                        department == null
                        || department.isBlank()
                        || "all".equalsIgnoreCase(department)
                        || department.equalsIgnoreCase(
                                employee.getDepartment()
                        ))
                .toList();

        Set<Long> employeeIds = new HashSet<>();

        for (User employee : filteredEmployees) {
            employeeIds.add(employee.getId());
        }

        List<ActivityLog> filteredActivities =
                allActivities.stream()
                        .filter(activity ->
                                employeeIds.contains(
                                        activity.getUser().getId()
                                ))
                        .filter(activity ->
                                category == null
                                || category.isBlank()
                                || "all".equalsIgnoreCase(category)
                                || category.equalsIgnoreCase(
                                        activity.getCategory()
                                ))
                        .filter(activity ->
                                activity.getLogDate() != null
                                && activity.getEmission() != null)
                        .toList();

        Map<String, Double> categoryEmissions =
                new LinkedHashMap<>();

        categoryEmissions.put("transport", 0.0);
        categoryEmissions.put("electricity", 0.0);
        categoryEmissions.put("food", 0.0);
        categoryEmissions.put("shopping", 0.0);

        Map<String, Double> departmentEmissions =
                new LinkedHashMap<>();

        Map<Long, Double> employeeEmissions = new HashMap<>();

        Map<Long, Integer> employeeActivityCounts =
                new HashMap<>();

        double totalEmission = 0;
        double monthEmission = 0;
        double previousMonthEmission = 0;

        int activityCount = 0;

        for (ActivityLog activity : filteredActivities) {

            double emission = activity.getEmission();

            LocalDate date = activity.getLogDate();

            totalEmission += emission;

            if (YearMonth.from(date).equals(previousMonth)) {
                previousMonthEmission += emission;
            }

            if (!date.isBefore(startDate)
                    && !date.isAfter(endDate)) {

                monthEmission += emission;
                activityCount++;

                String activityCategory =
                        activity.getCategory() == null
                                ? "other"
                                : activity.getCategory()
                                .toLowerCase(Locale.ROOT);

                categoryEmissions.merge(
                        activityCategory,
                        emission,
                        Double::sum
                );

                User employee = activity.getUser();

                String employeeDepartment =
                        employee.getDepartment() == null
                                ? "Unassigned"
                                : employee.getDepartment();

                departmentEmissions.merge(
                        employeeDepartment,
                        emission,
                        Double::sum
                );

                employeeEmissions.merge(
                        employee.getId(),
                        emission,
                        Double::sum
                );

                employeeActivityCounts.merge(
                        employee.getId(),
                        1,
                        Integer::sum
                );
            }
        }

        Double reductionPercentage = null;

        if (previousMonthEmission > 0) {

            reductionPercentage =
                    ((previousMonthEmission - monthEmission)
                    / previousMonthEmission) * 100;
        }

        List<Map<String, Object>> monthlyTrends =
                new ArrayList<>();

        for (int i = 5; i >= 0; i--) {

            YearMonth trendMonth =
                    selectedMonth.minusMonths(i);

            double emission = filteredActivities.stream()
                    .filter(activity ->
                            YearMonth.from(activity.getLogDate())
                                    .equals(trendMonth))
                    .mapToDouble(ActivityLog::getEmission)
                    .sum();

            Map<String, Object> trend = new LinkedHashMap<>();

            trend.put("month", trendMonth.toString());
            trend.put("emission", emission);

            monthlyTrends.add(trend);
        }

        List<Map<String, Object>> employeeComparison =
                new ArrayList<>();

        for (User employee : filteredEmployees) {

            Map<String, Object> row = new LinkedHashMap<>();

            int count = employeeActivityCounts.getOrDefault(
                    employee.getId(), 0
            );

            row.put("id", employee.getId());
            row.put("name", employee.getName());
            row.put("email", employee.getEmail());
            row.put("employeeCode", employee.getEmployeeCode());
            row.put("department", employee.getDepartment());
            row.put("designation", employee.getDesignation());

            row.put("emission",
                    employeeEmissions.getOrDefault(
                            employee.getId(), 0.0
                    ));

            row.put("activityCount", count);
            row.put("active", employee.isActive());
            row.put("hasLoggedActivities", count > 0);

            employeeComparison.add(row);
        }

        employeeComparison.sort(
                Comparator
                        .<Map<String, Object>, Boolean>comparing(
                                row -> !(Boolean)
                                        row.get("hasLoggedActivities")
                        )
                        .thenComparingDouble(
                                row -> ((Number)
                                        row.get("emission"))
                                        .doubleValue()
                        )
        );

        int rank = 1;

        for (Map<String, Object> row : employeeComparison) {

            if (Boolean.TRUE.equals(
                    row.get("hasLoggedActivities"))) {

                row.put("rank", rank++);
            } else {
                row.put("rank", null);
            }
        }

        long activeEmployees = filteredEmployees.stream()
                .filter(User::isActive)
                .count();

        long pendingEmployees = filteredEmployees.stream()
                .filter(User::isActive)
                .filter(User::isMustChangePassword)
                .count();

        List<String> departments = employees.stream()
                .map(User::getDepartment)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();

        double averageEmission =
                employeeActivityCounts.isEmpty()
                        ? 0
                        : monthEmission
                        / employeeActivityCounts.size();

        Map<String, Object> dashboard = new LinkedHashMap<>();

        dashboard.put("organizationId", organization.getId());
        dashboard.put("organizationName", organization.getName());
        dashboard.put("industry", organization.getIndustry());

        dashboard.put("selectedMonth", selectedMonth.toString());

        dashboard.put("totalEmployees", filteredEmployees.size());
        dashboard.put("activeEmployees", activeEmployees);
        dashboard.put("pendingEmployees", pendingEmployees);

        dashboard.put("trackingEmployees",
                employeeActivityCounts.size());

        dashboard.put("totalEmission", totalEmission);
        dashboard.put("monthEmission", monthEmission);
        dashboard.put("previousMonthEmission", previousMonthEmission);

        dashboard.put("reductionPercentage", reductionPercentage);
        dashboard.put("averageEmission", averageEmission);
        dashboard.put("activityCount", activityCount);

        dashboard.put("categoryEmissions", categoryEmissions);
        dashboard.put("departmentEmissions", departmentEmissions);
        dashboard.put("monthlyTrends", monthlyTrends);
        dashboard.put("employeeComparison", employeeComparison);
        dashboard.put("departments", departments);

        dashboard.put("partialMonth",
                selectedMonth.equals(YearMonth.now()));

        return dashboard;
    }
}