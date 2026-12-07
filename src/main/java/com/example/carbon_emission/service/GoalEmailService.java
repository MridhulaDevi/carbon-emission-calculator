package com.example.carbon_emission.service;

import com.example.carbon_emission.entity.Goal;
import com.example.carbon_emission.entity.User;

import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class GoalEmailService {

    private final HtmlMailService htmlMailService;

    public GoalEmailService(
            HtmlMailService htmlMailService) {

        this.htmlMailService = htmlMailService;
    }

    private String emission(double value) {

        return String.format(
                Locale.ROOT,
                "%.2f kg CO₂e",
                value
        );
    }

    public void sendGoalCreationEmail(Goal goal) {

        User user = goal.getUser();

        String content =
                CarbonEmailTemplate.paragraph(
                        "Congratulations on taking another step "
                        + "towards a more sustainable lifestyle!"
                )

                + CarbonEmailTemplate.paragraph(
                        "Your new sustainability goal has been "
                        + "successfully created."
                )

                + CarbonEmailTemplate.details(

                        CarbonEmailTemplate.row(
                                "Goal", goal.getTitle()
                        )

                        + CarbonEmailTemplate.row(
                                "Emission Budget",
                                emission(goal.getTarget())
                        )

                        + CarbonEmailTemplate.row(
                                "Start Date",
                                goal.getStartDate()
                        )

                        + CarbonEmailTemplate.row(
                                "End Date",
                                goal.getEndDate()
                        )

                        + CarbonEmailTemplate.row(
                                "Status", goal.getStatus()
                        )
                )

                + CarbonEmailTemplate.paragraph(
                        "Keep logging your daily activities and "
                        + "monitor your progress to stay within "
                        + "your carbon emission budget."
                )

                + CarbonEmailTemplate.paragraph(
                        "Every conscious decision brings you "
                        + "closer to your sustainability goal."
                );

        String html = CarbonEmailTemplate.build(
                "SUSTAINABILITY GOALS",
                "🎯",
                "New Goal Created!",
                "A new milestone in your green journey",
                user.getName(),
                content
        );

        htmlMailService.send(
                user.getEmail(),
                "CarbonDown - Your New Sustainability Goal",
                html
        );
    }

    public void sendGoalCompletionEmail(Goal goal) {

        User user = goal.getUser();

        double target = goal.getTarget();
        double actual = goal.getProgress();

        double remaining = Math.max(
                0,
                target - actual
        );

        String content =
                CarbonEmailTemplate.paragraph(
                        "Congratulations on successfully completing "
                        + "your sustainability goal and staying within "
                        + "your carbon emission budget!"
                )

                + CarbonEmailTemplate.highlight(
                        "UNUSED EMISSION BUDGET",
                        emission(remaining),
                        "You successfully stayed within your target"
                )

                + CarbonEmailTemplate.details(

                        CarbonEmailTemplate.row(
                                "Goal", goal.getTitle()
                        )

                        + CarbonEmailTemplate.row(
                                "Emission Budget",
                                emission(target)
                        )

                        + CarbonEmailTemplate.row(
                                "Actual Emissions",
                                emission(actual)
                        )

                        + CarbonEmailTemplate.row(
                                "Unused Budget",
                                emission(remaining)
                        )

                        + CarbonEmailTemplate.row(
                                "Start Date",
                                goal.getStartDate()
                        )

                        + CarbonEmailTemplate.row(
                                "End Date",
                                goal.getEndDate()
                        )

                        + CarbonEmailTemplate.row(
                                "Status",
                                "Successfully Completed ✓"
                        )
                )

                + CarbonEmailTemplate.paragraph(
                        "Your commitment to sustainability is worth "
                        + "celebrating. Keep tracking your activities, "
                        + "setting meaningful goals and making "
                        + "environmentally conscious choices."
                )

                + CarbonEmailTemplate.paragraph(
                        "Keep growing. Keep inspiring. Keep going green!"
                );

        String html = CarbonEmailTemplate.build(
                "ACHIEVEMENT UNLOCKED",
                "🏆",
                "Goal Accomplished!",
                "You made a difference",
                user.getName(),
                content
        );

        htmlMailService.send(
                user.getEmail(),
                "Congratulations! Your sustainability goal is complete!",
                html
        );
    }
}