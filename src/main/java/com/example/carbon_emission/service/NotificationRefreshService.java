package com.example.carbon_emission.service;

import com.example.carbon_emission.entity.Goal;
import com.example.carbon_emission.entity.User;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class NotificationRefreshService {

    private final NotificationService notificationService;
    private final GoalService goalService;
    private final BadgeService badgeService;
    private final CommunityAnalyticsService communityService;
    private final JdbcTemplate jdbcTemplate;
    private final NotificationEventService notificationEventService;

    public NotificationRefreshService(
            NotificationService notificationService,
            GoalService goalService,
            BadgeService badgeService,
            CommunityAnalyticsService communityService,
            JdbcTemplate jdbcTemplate,
            NotificationEventService notificationEventService) {

        this.notificationService = notificationService;
        this.goalService = goalService;
        this.badgeService = badgeService;
        this.communityService = communityService;
        this.jdbcTemplate = jdbcTemplate;
        this.notificationEventService = notificationEventService;
    }

    @Transactional
    public void refreshNotifications(String email) {

        User user = notificationService.getUser(email);

        boolean individual =
                "USER".equals(user.getRole())
                        && user.getOrganization() == null;

        boolean employee =
                "EMPLOYEE".equals(user.getRole())
                        && user.getOrganization() != null;

        if (!individual && !employee) {
            return;
        }

        jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE id = ? FOR UPDATE",
                Long.class,
                user.getId()
        );

        checkGoals(user);
        checkBadges(user);
        checkLeaderboard(user);
    }

    private void checkGoals(User user) {

        List<Goal> goals = goalService.getGoals(user);

        LocalDate today = LocalDate.now();

        for (Goal goal : goals) {

            String key = "GOAL_" + goal.getId();

            if (goal.getStartDate() == null
                    || goal.getEndDate() == null
                    || goal.getTarget() == null
                    || goal.getTarget() <= 0) {

                continue;
            }

            notify(
                    user,
                    "GOAL",
                    "New sustainability goal",
                    "Your goal \"" + goal.getTitle()
                            + "\" is ready to track.",
                    "goals",
                    key + "_CREATED"
            );

            if ("COMPLETED".equals(goal.getStatus())) {

                notify(
                        user,
                        "GOAL",
                        "Goal successfully completed!",
                        "Congratulations! You stayed within "
                                + "your emission budget for \""
                                + goal.getTitle() + "\".",
                        "goals",
                        key + "_COMPLETED"
                );

                notificationEventService.goalCompleted(
                        user,
                        goal.getId(),
                        goal.getTitle()
                );

                continue;
            }

            if ("EXPIRED".equals(goal.getStatus())) {

                notify(
                        user,
                        "GOAL",
                        "Goal expired",
                        "Your goal \"" + goal.getTitle()
                                + "\" ended above its emission budget.",
                        "goals",
                        key + "_EXPIRED"
                );

                continue;
            }

            if (!"ACTIVE".equals(goal.getStatus())) {
                continue;
            }

            double progress = goal.getProgress();

            double percentage =
                    progress / goal.getTarget() * 100;

            if (percentage >= 100) {

                notify(
                        user,
                        "GOAL",
                        "Emission budget reached",
                        "You have used 100% or more of the "
                                + "emission budget for \""
                                + goal.getTitle() + "\".",
                        "goals",
                        key + "_100"
                );

            } else if (percentage >= 75) {

                notify(
                        user,
                        "GOAL",
                        "75% of emission budget consumed",
                        "Your goal \"" + goal.getTitle()
                                + "\" is approaching its limit.",
                        "goals",
                        key + "_75"
                );

            } else if (percentage >= 50) {

                notify(
                        user,
                        "GOAL",
                        "50% of emission budget consumed",
                        "You have used at least half of your "
                                + "budget for \""
                                + goal.getTitle() + "\".",
                        "goals",
                        key + "_50"
                );
            }

            long daysRemaining = ChronoUnit.DAYS.between(
                    today,
                    goal.getEndDate()
            );

            if (daysRemaining >= 0
                    && daysRemaining <= 3) {

                String message = daysRemaining == 0
                        ? "Your goal \"" + goal.getTitle()
                            + "\" ends today."
                        : "Your goal \"" + goal.getTitle()
                            + "\" ends in "
                            + daysRemaining + " day(s).";

                notify(
                        user,
                        "GOAL",
                        "Goal deadline approaching",
                        message,
                        "goals",
                        key + "_DEADLINE"
                );
            }
        }
    }

    private void checkBadges(User user) {

        List<Map<String, Object>> badges =
                badgeService.getBadges(user.getEmail());

        for (Map<String, Object> badge : badges) {

            if (!Boolean.TRUE.equals(badge.get("earned"))) {
                continue;
            }

            notify(
                    user,
                    "BADGE",
                    "New badge unlocked!",
                    "Congratulations! You earned the "
                            + badge.get("name") + " badge.",
                    "badges",
                    "BADGE_" + badge.get("id")
            );

            if (badge.get("id") instanceof Number badgeId) {

                notificationEventService.badgeEarned(
                        user,
                        badgeId.longValue(),
                        String.valueOf(badge.get("name"))
                );
            }
        }
    }

    private void checkLeaderboard(User user) {

        Map<String, Object> analytics =
                communityService.getCommunityAnalytics(
                        user.getEmail(),
                        "all",
                        "all",
                        null,
                        null
                );

        String scope =
                user.getOrganization() == null
                        ? "INDIVIDUAL"
                        : "ORG_" + user.getOrganization().getId();

        Integer emissionRank =
                getRank(analytics.get("myRank"));

        Integer activityRank =
                getRank(analytics.get("myActivityRank"));

        checkRankChange(
                user,
                scope,
                "EMISSION",
                "Lowest emission leaderboard",
                emissionRank
        );

        checkRankChange(
                user,
                scope,
                "ACTIVITY",
                "Most active users leaderboard",
                activityRank
        );
    }

    private Integer getRank(Object value) {

        if (value instanceof Number number) {
            return number.intValue();
        }

        return null;
    }

    private void checkRankChange(
            User user,
            String scope,
            String rankingType,
            String leaderboardName,
            Integer currentRank) {

        List<Integer> previousRanks =
                jdbcTemplate.query(
                        """
                        SELECT last_rank
                        FROM notification_rank_state
                        WHERE user_id = ?
                        AND scope = ?
                        AND ranking_type = ?
                        """,
                        (rs, rowNum) ->
                                rs.getObject(
                                        "last_rank",
                                        Integer.class
                                ),
                        user.getId(),
                        scope,
                        rankingType
                );

        Integer previousRank =
                previousRanks.isEmpty()
                        ? null
                        : previousRanks.get(0);

        if (currentRank != null) {

            String eventKey =
                    "RANK_" + scope + "_"
                            + rankingType + "_"
                            + UUID.randomUUID();

            if (previousRank == null) {

                notify(
                        user,
                        "LEADERBOARD",
                        "You joined the leaderboard!",
                        "You are ranked #" + currentRank
                                + " on the "
                                + leaderboardName + ".",
                        "leaderboard",
                        eventKey
                );

            } else if (currentRank < previousRank) {

                notify(
                        user,
                        "LEADERBOARD",
                        currentRank == 1
                                ? "You reached first place!"
                                : "Your leaderboard rank improved!",
                        "You moved from #" + previousRank
                                + " to #" + currentRank
                                + " on the "
                                + leaderboardName + ".",
                        "leaderboard",
                        eventKey
                );

            } else if (currentRank > previousRank) {

                notify(
                        user,
                        "LEADERBOARD",
                        "Leaderboard position updated",
                        "Your rank changed from #"
                                + previousRank
                                + " to #" + currentRank
                                + " on the "
                                + leaderboardName + ".",
                        "leaderboard",
                        eventKey
                );
            }

        } else if (previousRank != null) {

            notify(
                    user,
                    "LEADERBOARD",
                    "Leaderboard eligibility updated",
                    "You are currently unranked on the "
                            + leaderboardName + ".",
                    "leaderboard",
                    "RANK_" + UUID.randomUUID()
            );
        }

        jdbcTemplate.update(
                """
                INSERT INTO notification_rank_state
                (
                    user_id,
                    scope,
                    ranking_type,
                    last_rank
                )
                VALUES (?, ?, ?, ?)
                ON CONFLICT
                (user_id, scope, ranking_type)
                DO UPDATE SET
                    last_rank = EXCLUDED.last_rank
                """,
                user.getId(),
                scope,
                rankingType,
                currentRank
        );
    }

    private void notify(
            User user,
            String type,
            String title,
            String message,
            String targetPage,
            String eventKey) {

        notificationService.createNotification(
                user.getId(),
                type,
                title,
                message,
                targetPage,
                eventKey
        );
    }
}