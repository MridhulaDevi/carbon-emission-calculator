package com.example.carbon_emission.service;

import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class ChatbotContextService {

    @PersistenceContext
    private EntityManager em;

    private final UserRepository userRepository;
    private final CommunityAnalyticsService communityService;

    private final ObjectMapper mapper = new ObjectMapper();

    public ChatbotContextService(
            UserRepository userRepository,
            CommunityAnalyticsService communityService) {

        this.userRepository = userRepository;
        this.communityService = communityService;
    }

    @Transactional(readOnly = true)
    public String buildContext(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));

        if (!user.isActive() || user.isMustChangePassword()) {
            throw new AccessDeniedException("Access denied");
        }

        String role = user.getRole();

        if (!List.of(
                "USER", "EMPLOYEE", "ORG_HEAD", "ADMIN"
        ).contains(role)) {

            throw new AccessDeniedException("Invalid role");
        }

        Map<String, Object> context = new LinkedHashMap<>();

        context.put("today", LocalDate.now().toString());
        context.put("currentMonth", YearMonth.now().toString());
        context.put("role", role);
        context.put("emissionUnit", "kg CO2e");

        context.put("profile", row(
                "name", user.getName(),
                "email", user.getEmail(),
                "age", user.getAge(),
                "gender", user.getGender(),
                "department", user.getDepartment(),
                "designation", user.getDesignation(),
                "employeeCode", user.getEmployeeCode(),
                "preferredTransport", user.getPreferredTransport(),
                "dietPreference", user.getDietPreference(),
                "energySource", user.getEnergySource(),
                "sustainabilityGoal", user.getSustainabilityGoal()
        ));

        if (user.getOrganization() != null) {

            context.put("organization", row(
                    "name", user.getOrganization().getName(),
                    "industry", user.getOrganization().getIndustry()
            ));
        }

        context.put(
                "mySupportTickets",
                getTickets(user.getId(), false)
        );

        context.put(
                "myNotifications",
                getNotifications(user.getId())
        );

        context.put(
                "emissionFactors",
                getEmissionFactors()
        );

        switch (role) {

            case "USER":
            case "EMPLOYEE":

                addPersonalContext(context, user);
                addCommunityContext(context, user);
                break;

            case "ORG_HEAD":

                if (user.getOrganization() == null) {
                    throw new AccessDeniedException(
                            "Organization unavailable"
                    );
                }

                addOrganizationContext(
                        context,
                        user.getOrganization().getId()
                );

                break;

            case "ADMIN":

                addAdminContext(context);
                break;

            default:

                throw new AccessDeniedException("Access denied");
        }

        try {

            return mapper.writeValueAsString(context);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Unable to prepare chatbot context", e
            );
        }
    }

    private void addPersonalContext(
            Map<String, Object> context,
            User user) {

        Long userId = user.getId();

        String scope = "a.user.id = :id";

        context.put(
                "myEmissionAnalytics",
                activitySummary(scope, userId)
        );

        context.put(
                "myRecentActivities",
                queryRows(
                        """
                        select a.id, a.category, a.activityType,
                               a.quantity, a.unit, a.logDate,
                               a.emission
                        from ActivityLog a
                        where a.user.id = :id
                        order by a.logDate desc, a.id desc
                        """,
                        userId,
                        100,
                        "id", "category", "activityType",
                        "quantity", "unit", "date", "emission"
                )
        );

        context.put(
                "myGoals",
                getGoals(userId)
        );

        context.put(
                "myBadges",
                queryRows(
                        """
                        select b.badge.name,
                               b.badge.description,
                               b.earnedAt
                        from UserBadge b
                        where b.user.id = :id
                        order by b.earnedAt desc
                        """,
                        userId,
                        100,
                        "name", "description", "earnedAt"
                )
        );

        context.put(
                "myBadgeCount",
                count(
                        """
                        select count(b)
                        from UserBadge b
                        where b.user.id = :id
                        """,
                        userId
                )
        );

        context.put(
                "availableBadges",
                getBadges(true)
        );

        LocalDate today = LocalDate.now();

        context.put(
                "recommendationActivityData",
                queryRows(
                        """
                        select a.category, a.activityType,
                               sum(a.emission), count(a)
                        from ActivityLog a
                        where a.user.id = :id
                        and a.logDate between :start and :end
                        group by a.category, a.activityType
                        order by sum(a.emission) desc
                        """,
                        Map.of(
                                "id", userId,
                                "start", today.minusDays(29),
                                "end", today
                        ),
                        20,
                        "category", "activityType",
                        "totalEmission", "activityCount"
                )
        );
    }

    private void addCommunityContext(
            Map<String, Object> context,
            User user) {

        Map<String, Object> community = new LinkedHashMap<>();

        Map<String, Object> all =
                communityService.getCommunityAnalytics(
                        user.getEmail(),
                        "all",
                        "all",
                        null,
                        null
                );

        Map<String, Object> month =
                communityService.getCommunityAnalytics(
                        user.getEmail(),
                        "month",
                        "all",
                        null,
                        YearMonth.now().toString()
                );

        community.put(
                "allTime",
                compactCommunity(all)
        );

        community.put(
                "thisMonth",
                compactCommunity(month)
        );

        context.put("communityAnalytics", community);
    }

    private Map<String, Object> compactCommunity(
            Map<String, Object> data) {

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("activeUsers", data.get("activeUsers"));
        result.put("totalActivities", data.get("totalActivities"));
        result.put("myRank", data.get("myRank"));
        result.put("myActivityRank", data.get("myActivityRank"));
        result.put("benchmark", data.get("benchmark"));

        result.put(
                "leaderboardTop20",
                limitList(data.get("leaderboard"), 20)
        );

        result.put(
                "activityLeaderboardTop20",
                limitList(data.get("activityLeaderboard"), 20)
        );

        return result;
    }

    private List<?> limitList(Object value, int limit) {

        if (value instanceof List<?> list) {

            return list.subList(
                    0,
                    Math.min(list.size(), limit)
            );
        }

        return Collections.emptyList();
    }

    private void addOrganizationContext(
            Map<String, Object> context,
            Long organizationId) {

        context.put(
                "registeredEmployeeCount",
                count(
                        """
                        select count(u)
                        from User u
                        where u.organization.id = :id
                        and u.role = 'EMPLOYEE'
                        """,
                        organizationId
                )
        );

        context.put(
                "activeEmployeeCount",
                userRepository
                        .countByOrganization_IdAndRoleAndActiveTrue(
                                organizationId,
                                "EMPLOYEE"
                        )
        );

        context.put(
                "employees",
                queryRows(
                        """
                        select u.id, u.name, u.employeeCode,
                               u.department, u.designation,
                               u.active
                        from User u
                        where u.organization.id = :id
                        and u.role = 'EMPLOYEE'
                        order by u.name
                        """,
                        organizationId,
                        200,
                        "id", "name", "employeeCode",
                        "department", "designation", "active"
                )
        );

        context.put(
                "departmentEmployeeCounts",
                queryRows(
                        """
                        select u.department, count(u)
                        from User u
                        where u.organization.id = :id
                        and u.role = 'EMPLOYEE'
                        group by u.department
                        """,
                        organizationId,
                        100,
                        "department", "employeeCount"
                )
        );

        String scope =
                "a.user.organization.id = :id "
                + "and a.user.role = 'EMPLOYEE'";

        context.put(
                "organizationEmissionAnalytics",
                activitySummary(scope, organizationId)
        );

        context.put(
                "employeeEmissionComparison",
                queryRows(
                        """
                        select a.user.id, a.user.name,
                               sum(a.emission), count(a)
                        from ActivityLog a
                        where a.user.organization.id = :id
                        and a.user.role = 'EMPLOYEE'
                        group by a.user.id, a.user.name
                        order by sum(a.emission) desc
                        """,
                        organizationId,
                        200,
                        "employeeId", "employeeName",
                        "totalEmission", "activityCount"
                )
        );

        LocalDate today = LocalDate.now();

        context.put(
                "employeeComparisonThisMonth",
                queryRows(
                        """
                        select a.user.id, a.user.name,
                               sum(a.emission), count(a)
                        from ActivityLog a
                        where a.user.organization.id = :id
                        and a.user.role = 'EMPLOYEE'
                        and a.logDate between :start and :end
                        group by a.user.id, a.user.name
                        order by sum(a.emission) desc
                        """,
                        Map.of(
                                "id", organizationId,
                                "start", today.withDayOfMonth(1),
                                "end", today
                        ),
                        200,
                        "employeeId", "employeeName",
                        "totalEmission", "activityCount"
                )
        );

        context.put(
                "employeesWithoutActivitiesThisMonth",
                queryRows(
                        """
                        select u.id, u.name
                        from User u
                        where u.organization.id = :id
                        and u.role = 'EMPLOYEE'
                        and u.active = true
                        and not exists (
                            select a.id from ActivityLog a
                            where a.user.id = u.id
                            and a.logDate between :start and :end
                        )
                        order by u.name
                        """,
                        Map.of(
                                "id", organizationId,
                                "start", today.withDayOfMonth(1),
                                "end", today
                        ),
                        200,
                        "employeeId", "employeeName"
                )
        );

        context.put(
                "recentOrganizationActivities",
                queryRows(
                        """
                        select a.user.name, a.category,
                               a.activityType, a.quantity,
                               a.unit, a.logDate, a.emission
                        from ActivityLog a
                        where a.user.organization.id = :id
                        and a.user.role = 'EMPLOYEE'
                        order by a.logDate desc, a.id desc
                        """,
                        organizationId,
                        100,
                        "employeeName", "category",
                        "activityType", "quantity",
                        "unit", "date", "emission"
                )
        );
    }

    private void addAdminContext(
            Map<String, Object> context) {

        context.put(
                "totalRegisteredAccounts",
                count(
                        "select count(u) from User u",
                        null
                )
        );

        context.put(
                "userCountsByRole",
                queryRows(
                        """
                        select u.role, count(u)
                        from User u
                        group by u.role
                        """,
                        (Long) null,
                        20,
                        "role", "count"
                )
        );

        context.put(
                "activeUserCountsByRole",
                queryRows(
                        """
                        select u.role, count(u)
                        from User u
                        where u.active = true
                        group by u.role
                        """,
                        (Long) null,
                        20,
                        "role", "count"
                )
        );

        context.put(
                "totalOrganizations",
                count(
                        "select count(o) from Organization o",
                        null
                )
        );

        context.put(
                "organizations",
                queryRows(
                        """
                        select o.id, o.name, o.industry,
                               o.createdAt
                        from Organization o
                        order by o.createdAt desc
                        """,
                        (Long) null,
                        200,
                        "id", "name", "industry", "createdAt"
                )
        );

        context.put(
                "organizationEmissionComparison",
                queryRows(
                        """
                        select a.user.organization.id,
                               a.user.organization.name,
                               sum(a.emission), count(a)
                        from ActivityLog a
                        where a.user.organization is not null
                        and a.user.role = 'EMPLOYEE'
                        group by a.user.organization.id,
                                 a.user.organization.name
                        order by sum(a.emission) desc
                        """,
                        (Long) null,
                        200,
                        "organizationId", "organizationName",
                        "totalEmission", "activityCount"
                )
        );

        context.put(
                "organizationEmployeeCounts",
                queryRows(
                        """
                        select u.organization.id,
                               u.organization.name,
                               count(u)
                        from User u
                        where u.organization is not null
                        and u.role = 'EMPLOYEE'
                        group by u.organization.id,
                                 u.organization.name
                        """,
                        (Long) null,
                        200,
                        "organizationId", "organizationName",
                        "employeeCount"
                )
        );

        context.put(
                "registeredUsers",
                queryRows(
                        """
                        select u.id, u.name, u.role, u.active
                        from User u
                        order by u.id desc
                        """,
                        (Long) null,
                        200,
                        "id", "name", "role", "active"
                )
        );

        context.put(
                "platformEmissionAnalytics",
                activitySummary("1 = 1", null)
        );

        context.put(
                "recentPlatformActivities",
                queryRows(
                        """
                        select a.user.name, a.category,
                               a.activityType, a.logDate,
                               a.emission
                        from ActivityLog a
                        order by a.logDate desc, a.id desc
                        """,
                        (Long) null,
                        100,
                        "userName", "category",
                        "activityType", "date", "emission"
                )
        );

        context.put(
                "supportManagement",
                getTickets(null, true)
        );

        context.put(
                "badgeManagement",
                getBadges(false)
        );

        context.put(
                "badgeAwardCounts",
                queryRows(
                        """
                        select b.badge.name, count(b)
                        from UserBadge b
                        group by b.badge.name
                        """,
                        (Long) null,
                        100,
                        "badgeName", "awardCount"
                )
        );

        context.put(
                "organizationApprovalStatus",
                "Approval request data is not connected yet."
        );
    }

    private Map<String, Object> activitySummary(
            String scope,
            Long id) {

        Map<String, Object> result = new LinkedHashMap<>();

        Map<String, Object> parameters = new LinkedHashMap<>();

        if (id != null) {
            parameters.put("id", id);
        }

        LocalDate today = LocalDate.now();

        String base = """
                select count(a),
                       coalesce(sum(a.emission), 0)
                from ActivityLog a
                where
                """ + " " + scope;

        result.put(
                "allTime",
                queryRows(
                        base,
                        parameters,
                        1,
                        "activityCount", "totalEmission"
                )
        );

        result.put(
                "today",
                periodSummary(
                        base, parameters, today, today
                )
        );

        result.put(
                "thisMonth",
                periodSummary(
                        base,
                        parameters,
                        today.withDayOfMonth(1),
                        today
                )
        );

        YearMonth lastMonth =
                YearMonth.from(today).minusMonths(1);

        result.put(
                "lastMonth",
                periodSummary(
                        base,
                        parameters,
                        lastMonth.atDay(1),
                        lastMonth.atEndOfMonth()
                )
        );

        result.put(
                "last30Days",
                periodSummary(
                        base,
                        parameters,
                        today.minusDays(29),
                        today
                )
        );

        result.put(
                "thisYear",
                periodSummary(
                        base,
                        parameters,
                        today.withDayOfYear(1),
                        today
                )
        );

        result.put(
                "categoryTotals",
                queryRows(
                        """
                        select a.category, count(a),
                               coalesce(sum(a.emission), 0)
                        from ActivityLog a where
                        """ + " " + scope +
                        """
                         group by a.category
                         order by sum(a.emission) desc
                        """,
                        parameters,
                        30,
                        "category", "activityCount",
                        "totalEmission"
                )
        );

        result.put(
                "activityTypeTotals",
                queryRows(
                        """
                        select a.activityType, count(a),
                               coalesce(sum(a.emission), 0)
                        from ActivityLog a where
                        """ + " " + scope +
                        """
                         group by a.activityType
                         order by sum(a.emission) desc
                        """,
                        parameters,
                        100,
                        "activityType", "activityCount",
                        "totalEmission"
                )
        );

        result.put(
                "monthlyTrend",
                queryRows(
                        """
                        select year(a.logDate), month(a.logDate),
                               count(a), sum(a.emission)
                        from ActivityLog a where
                        """ + " " + scope +
                        """
                         and a.logDate is not null
                         group by year(a.logDate), month(a.logDate)
                         order by year(a.logDate) desc,
                                  month(a.logDate) desc
                        """,
                        parameters,
                        36,
                        "year", "month", "activityCount",
                        "totalEmission"
                )
        );

        return result;
    }

    private List<Map<String, Object>> periodSummary(
            String base,
            Map<String, Object> parameters,
            LocalDate start,
            LocalDate end) {

        Map<String, Object> params =
                new LinkedHashMap<>(parameters);

        params.put("start", start);
        params.put("end", end);

        return queryRows(
                base + " and a.logDate between :start and :end",
                params,
                1,
                "activityCount", "totalEmission"
        );
    }

    private Map<String, Object> getGoals(Long userId) {

        List<Object[]> goals = em.createQuery(
                """
                select g.id, g.title, g.target, g.progress,
                       g.status, g.startDate, g.endDate, g.unit
                from Goal g
                where g.user.id = :id
                order by g.id desc
                """,
                Object[].class
        ).setParameter("id", userId).getResultList();

        List<Map<String, Object>> details = new ArrayList<>();

        Map<String, Long> statuses = new LinkedHashMap<>();

        LocalDate today = LocalDate.now();

        for (Object[] goal : goals) {

            Double target = (Double) goal[2];
            LocalDate start = (LocalDate) goal[5];
            LocalDate end = (LocalDate) goal[6];

            String status = String.valueOf(goal[4]);

            double emission = goal[3] == null
                    ? 0.0
                    : ((Number) goal[3]).doubleValue();

            if (target != null && target > 0
                    && start != null && end != null) {

                Number total = em.createQuery(
                        """
                        select coalesce(sum(a.emission), 0)
                        from ActivityLog a
                        where a.user.id = :id
                        and a.logDate between :start and :end
                        """,
                        Number.class
                ).setParameter("id", userId)
                 .setParameter("start", start)
                 .setParameter("end", end)
                 .getSingleResult();

                emission = round(total.doubleValue());

                if (today.isBefore(start)) {

                    status = "UPCOMING";

                } else if (today.isAfter(end)) {

                    status = emission <= target
                            ? "COMPLETED"
                            : "EXPIRED";

                } else {

                    status = "ACTIVE";
                }
            }

            statuses.merge(status, 1L, Long::sum);

            details.add(row(
                    "id", goal[0],
                    "title", goal[1],
                    "targetBudget", target,
                    "currentEmission", emission,
                    "remainingBudget", target == null
                            ? null
                            : round(Math.max(0, target - emission)),
                    "status", status,
                    "startDate", start,
                    "endDate", end,
                    "unit", goal[7]
            ));
        }

        return row(
                "totalGoals", goals.size(),
                "statusCounts", statuses,
                "goalDetails", details
        );
    }

    private Map<String, Object> getTickets(
            Long userId,
            boolean admin) {

        String scope = admin
                ? "1 = 1"
                : "t.user.id = :id";

        List<Map<String, Object>> details = queryRows(
                """
                select t.id, t.title, t.category,
                       t.priority, t.status,
                       t.createdAt, t.updatedAt,
                       t.resolvedAt
                from SupportTicket t where
                """ + " " + scope +
                " order by t.createdAt desc",
                userId,
                100,
                "id", "title", "category",
                "priority", "status",
                "createdAt", "updatedAt", "resolvedAt"
        );

        for (Map<String, Object> ticket : details) {

            Number id = (Number) ticket.get("id");

            ticket.put(
                    "ticketNumber",
                    String.format("CD-%05d", id.longValue())
            );
        }

        return row(
                "totalTickets",
                count(
                        "select count(t) from SupportTicket t where "
                                + scope,
                        userId
                ),
                "statusCounts",
                queryRows(
                        """
                        select t.status, count(t)
                        from SupportTicket t where
                        """ + " " + scope +
                        " group by t.status",
                        userId,
                        30,
                        "status", "count"
                ),
                "recentTickets", details
        );
    }

    private Map<String, Object> getNotifications(Long userId) {

        return row(
                "unreadCount",
                count(
                        """
                        select count(n)
                        from Notification n
                        where n.userId = :id
                        and n.read = false
                        and n.deleted = false
                        """,
                        userId
                ),
                "recentNotifications",
                queryRows(
                        """
                        select n.type, n.title,
                               n.targetPage, n.read,
                               n.createdAt
                        from Notification n
                        where n.userId = :id
                        and n.deleted = false
                        order by n.createdAt desc
                        """,
                        userId,
                        30,
                        "type", "title",
                        "targetPage", "read", "createdAt"
                )
        );
    }

    private List<Map<String, Object>> getBadges(
            boolean activeOnly) {

        return queryRows(
                """
                select b.name, b.description,
                       b.criteriaType, b.targetValue,
                       b.active
                from Badge b
                """ + (activeOnly
                        ? " where b.active = true"
                        : ""),
                (Long) null,
                100,
                "name", "description",
                "criteriaType", "targetValue", "active"
        );
    }

    private List<Map<String, Object>> getEmissionFactors() {

        return queryRows(
                """
                select e.category, e.activityType,
                       e.unit, e.factor
                from EmissionFactor e
                order by e.category, e.activityType
                """,
                (Long) null,
                200,
                "category", "activityType", "unit", "factor"
        );
    }

    private long count(String jpql, Long id) {

        var query = em.createQuery(jpql, Long.class);

        if (id != null) {
            query.setParameter("id", id);
        }

        return query.getSingleResult();
    }

    private List<Map<String, Object>> queryRows(
            String jpql,
            Long id,
            int limit,
            String... columns) {

        Map<String, Object> parameters = new LinkedHashMap<>();

        if (id != null) {
            parameters.put("id", id);
        }

        return queryRows(
                jpql,
                parameters,
                limit,
                columns
        );
    }

    private List<Map<String, Object>> queryRows(
            String jpql,
            Map<String, Object> parameters,
            int limit,
            String... columns) {

        var query = em.createQuery(jpql, Object[].class);

        parameters.forEach(
                (key, value) ->
                        query.setParameter(key, value)
        );

        query.setMaxResults(limit);

        List<Map<String, Object>> result = new ArrayList<>();

        for (Object[] values : query.getResultList()) {

            Map<String, Object> item = new LinkedHashMap<>();

            for (int i = 0; i < columns.length; i++) {

                Object value = values[i];

                if (value instanceof Double number) {

                    value = round(number);

                } else if (
                        value instanceof java.time.temporal.TemporalAccessor
                ) {

                    value = value.toString();
                }

                item.put(columns[i], value);
            }

            result.add(item);
        }

        return result;
    }

    private Map<String, Object> row(Object... values) {

        Map<String, Object> result = new LinkedHashMap<>();

        for (int i = 0; i < values.length; i += 2) {

            Object value = values[i + 1];

            if (value instanceof java.time.temporal.TemporalAccessor) {
                value = value.toString();
            }

            result.put(
                    String.valueOf(values[i]),
                    value
            );
        }

        return result;
    }

    private double round(double value) {

        return Math.round(value * 100.0) / 100.0;
    }
}