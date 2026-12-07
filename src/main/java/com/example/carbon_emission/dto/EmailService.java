package com.example.carbon_emission.dto;

import com.example.carbon_emission.service.CarbonEmailTemplate;
import com.example.carbon_emission.service.HtmlMailService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final HtmlMailService htmlMailService;

    @Value("${app.frontend.url:}")
    private String frontendUrl;

    public EmailService(HtmlMailService htmlMailService) {
        this.htmlMailService = htmlMailService;
    }

    public void sendOtp(
            String email,
            String name,
            String otp) {

        String content =
                CarbonEmailTemplate.paragraph(
                        "We received a request to reset your "
                        + "CarbonDown account password."
                )

                + CarbonEmailTemplate.highlight(
                        "Your verification code is:",
                        otp,
                        "This code is valid for 5 minutes."
                )

                + CarbonEmailTemplate.paragraph(
                        "Please do not share this code with anyone."
                )

                + CarbonEmailTemplate.paragraph(
                        "If you did not request a password reset, "
                        + "you can safely ignore this email."
                )

                + CarbonEmailTemplate.paragraph(
                        "Small steps today. A greener tomorrow."
                );

        String html = CarbonEmailTemplate.build(
                "ACCOUNT SECURITY",
                "🔐",
                "Password Reset Verification",
                "Secure access to your CarbonDown account",
                name,
                content
        );

        htmlMailService.send(
                email,
                "CarbonDown - Password Reset Verification",
                html
        );
    }

    public void sendTicketConfirmation(
            String email,
            String name,
            String ticketNumber,
            String title,
            String priority) {

        String content =
                CarbonEmailTemplate.paragraph(
                        "Your support request has been "
                        + "received successfully."
                )

                + CarbonEmailTemplate.details(

                        CarbonEmailTemplate.row(
                                "Ticket ID", ticketNumber
                        )

                        + CarbonEmailTemplate.row(
                                "Issue", title
                        )

                        + CarbonEmailTemplate.row(
                                "Priority", priority
                        )

                        + CarbonEmailTemplate.row(
                                "Status", "OPEN"
                        )
                )

                + CarbonEmailTemplate.paragraph(
                        "Our support team will review your issue."
                )

                + CarbonEmailTemplate.paragraph(
                        "You can track your ticket status from "
                        + "the Support Center in CarbonDown."
                )

                + CarbonEmailTemplate.paragraph(
                        "Thank you for your patience."
                );

        String html = CarbonEmailTemplate.build(
                "SUPPORT CENTER",
                "🎫",
                "Support Ticket Received",
                "Your request has been successfully registered",
                name,
                content
        );

        htmlMailService.send(
                email,
                "CarbonDown - Support Ticket Received #"
                        + ticketNumber,
                html
        );
    }

    public void sendTicketResolved(
            String email,
            String name,
            String ticketNumber,
            String title,
            String resolution) {

        String content =
                CarbonEmailTemplate.paragraph(
                        "We are happy to inform you that your "
                        + "support ticket has been resolved."
                )

                + CarbonEmailTemplate.details(

                        CarbonEmailTemplate.row(
                                "Ticket ID", ticketNumber
                        )

                        + CarbonEmailTemplate.row(
                                "Issue", title
                        )

                        + CarbonEmailTemplate.row(
                                "Status", "RESOLVED"
                        )
                )

                + """
                    <div style="background:#edf6ee;
                    border-left:4px solid #44875d;
                    border-radius:8px;padding:20px;
                    margin:20px 0;">

                        <strong style="color:#174d38;">
                            Resolution:
                        </strong>

                        <p style="font-size:14px;color:#52645a;
                        line-height:1.8;white-space:pre-wrap;">%s</p>
                    </div>
                    """.formatted(
                        CarbonEmailTemplate.escape(resolution)
                )

                + CarbonEmailTemplate.paragraph(
                        "You can view the complete details "
                        + "in your Support Center."
                )

                + CarbonEmailTemplate.paragraph(
                        "Thank you for helping us improve CarbonDown."
                );

        String html = CarbonEmailTemplate.build(
                "SUPPORT CENTER",
                "✅",
                "Support Ticket Resolved",
                "Your reported issue has been addressed",
                name,
                content
        );

        htmlMailService.send(
                email,
                "CarbonDown - Support Ticket Resolved #"
                        + ticketNumber,
                html
        );
    }

    public void sendWelcomeEmail(
            String email,
            String name) {

        String content =
                CarbonEmailTemplate.paragraph(
                        "Welcome to CarbonDown! We are delighted "
                        + "to have you join our sustainability community."
                )

                + CarbonEmailTemplate.paragraph(
                        "Your personal CarbonDown account has been "
                        + "successfully created. Your journey towards "
                        + "a greener and more sustainable future "
                        + "starts today."
                )

                + """
                    <div style="background:#f1f7f2;
                    border-radius:12px;padding:22px;
                    margin:24px 0;">

                        <h3 style="color:#174d38;margin-top:0;">
                            Discover your CarbonDown workspace
                        </h3>

                        <p style="color:#52645a;line-height:1.8;">
                            🌱 Track your daily carbon footprint
                        </p>

                        <p style="color:#52645a;line-height:1.8;">
                            📊 Explore personalized emission analytics
                        </p>

                        <p style="color:#52645a;line-height:1.8;">
                            🎯 Create meaningful sustainability goals
                        </p>

                        <p style="color:#52645a;line-height:1.8;">
                            ✨ Receive AI-powered recommendations
                        </p>

                        <p style="color:#52645a;line-height:1.8;">
                            🏆 Earn badges and celebrate achievements
                        </p>

                        <p style="color:#52645a;line-height:1.8;">
                            🌍 Connect with a greener community
                        </p>

                    </div>
                    """

                + (frontendUrl.isBlank()
                        ? ""
                        : CarbonEmailTemplate.button(
                                "Explore CarbonDown",
                                frontendUrl
                        ))

                + CarbonEmailTemplate.paragraph(
                        "Every small action counts. Together, "
                        + "we can make a meaningful difference."
                );

        String html = CarbonEmailTemplate.build(
                "WELCOME TO OUR COMMUNITY",
                "🌍",
                "Welcome to CarbonDown!",
                "Your sustainability journey begins here",
                name,
                content
        );

        htmlMailService.send(
                email,
                "Welcome to CarbonDown - Your Green Journey Begins!",
                html
        );
    }
}