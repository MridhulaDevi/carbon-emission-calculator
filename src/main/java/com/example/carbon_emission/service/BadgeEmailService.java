package com.example.carbon_emission.service;

import org.springframework.stereotype.Service;

@Service
public class BadgeEmailService {

    private final HtmlMailService htmlMailService;

    public BadgeEmailService(
            HtmlMailService htmlMailService) {

        this.htmlMailService = htmlMailService;
    }

    public void sendBadgeEarnedEmail(
            String email,
            String name,
            String badgeName,
            String description) {

        String content =
                CarbonEmailTemplate.paragraph(
                        "Congratulations! Your commitment to "
                        + "sustainability has earned you a new "
                        + "CarbonDown achievement badge."
                )

                + """
                    <div style="background:#fff8e5;
                    border:1px solid #ecdba6;
                    border-radius:16px;padding:28px;
                    text-align:center;margin:25px 0;">

                        <div style="font-size:65px;">
                            🏅
                        </div>

                        <div style="color:#a1843e;
                        font-size:11px;font-weight:bold;
                        letter-spacing:2px;margin:12px 0;">
                            NEW BADGE UNLOCKED
                        </div>

                        <h2 style="color:#8b6b23;
                        font-size:24px;margin:12px 0;">
                            %s
                        </h2>

                        <p style="color:#89794f;
                        font-size:14px;line-height:1.8;">
                            %s
                        </p>

                        <div style="display:inline-block;
                        background:#f4e5b5;color:#84651f;
                        padding:8px 16px;border-radius:20px;
                        font-size:12px;font-weight:bold;">
                            ACHIEVEMENT EARNED
                        </div>

                    </div>
                    """.formatted(
                        CarbonEmailTemplate.escape(badgeName),
                        CarbonEmailTemplate.escape(description)
                )

                + CarbonEmailTemplate.paragraph(
                        "Your achievement is now available in "
                        + "the Badges section of your CarbonDown "
                        + "dashboard."
                )

                + CarbonEmailTemplate.paragraph(
                        "Keep tracking your activities, reducing "
                        + "your emissions and working towards "
                        + "your next achievement."
                )

                + CarbonEmailTemplate.paragraph(
                        "We are proud to be part of your "
                        + "sustainability journey!"
                );

        String html = CarbonEmailTemplate.build(
                "CARBONDOWN ACHIEVEMENTS",
                "🎉",
                "Congratulations!",
                "You have unlocked a new sustainability badge",
                name,
                content
        );

        htmlMailService.send(
                email,
                "CarbonDown - New Badge Unlocked: " + badgeName,
                html
        );
    }
}