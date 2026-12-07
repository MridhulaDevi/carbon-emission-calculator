package com.example.carbon_emission.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class OrganizationEmailService {

    private final HtmlMailService htmlMailService;

    @Value("${app.frontend.url:}")
    private String frontendUrl;

    public OrganizationEmailService(
            HtmlMailService htmlMailService) {

        this.htmlMailService = htmlMailService;
    }

    public void sendEmployeeInvitation(
            String email,
            String employeeName,
            String organizationName,
            String temporaryPassword) {

        String content =
                CarbonEmailTemplate.paragraph(
                        "Welcome to CarbonDown!"
                )

                + CarbonEmailTemplate.paragraph(
                        "You have been registered as an employee of "
                        + organizationName + "."
                )

                + CarbonEmailTemplate.paragraph(
                        "Your login credentials are:"
                )

                + CarbonEmailTemplate.details(
                        CarbonEmailTemplate.row(
                                "Organization", organizationName
                        )
                        + CarbonEmailTemplate.row(
                                "Email", email
                        )
                        + CarbonEmailTemplate.row(
                                "Login Type", "Organization"
                        )
                )

                + CarbonEmailTemplate.highlight(
                        "TEMPORARY PASSWORD",
                        temporaryPassword,
                        "Valid for 24 hours"
                )

                + CarbonEmailTemplate.paragraph(
                        "Please select Organization on the "
                        + "CarbonDown sign-in page and log in "
                        + "using these credentials."
                )

                + CarbonEmailTemplate.paragraph(
                        "You must change your temporary password "
                        + "before accessing your dashboard."
                )

                + CarbonEmailTemplate.paragraph(
                        "Your temporary password expires in 24 hours."
                )

                + CarbonEmailTemplate.paragraph(
                        "Please do not share your credentials "
                        + "with anyone."
                )

                + signInButton()

                + CarbonEmailTemplate.paragraph(
                        "Together, let's build a greener future."
                );

        String html = CarbonEmailTemplate.build(
                "ORGANIZATION INVITATION",
                "🏢",
                "Welcome to CarbonDown!",
                "Your organization workspace is ready",
                employeeName,
                content
        );

        htmlMailService.send(
                email,
                "Welcome to CarbonDown - " + organizationName,
                html
        );
    }

    public void sendOrganizationApproval(
            String email,
            String headName,
            String organizationName) {

        String content =
                CarbonEmailTemplate.paragraph(
                        "Congratulations! We are pleased to inform "
                        + "you that your organization application "
                        + "and submitted legal documents have been "
                        + "successfully verified by our administration team."
                )

                + """
                    <div style="background:#edf7ef;
                    border:1px solid #c8e5ce;
                    border-radius:14px;padding:25px;
                    text-align:center;margin:24px 0;">

                        <div style="font-size:48px;">
                            ✅
                        </div>

                        <h2 style="color:#246747;margin:12px 0;">
                            APPLICATION APPROVED
                        </h2>

                        <p style="color:#548367;font-size:14px;">
                            Your organization workspace is now active.
                        </p>

                    </div>
                    """

                + CarbonEmailTemplate.details(
                        CarbonEmailTemplate.row(
                                "Organization", organizationName
                        )
                        + CarbonEmailTemplate.row(
                                "Registered Email", email
                        )
                        + CarbonEmailTemplate.row(
                                "Verification Status", "APPROVED"
                        )
                        + CarbonEmailTemplate.row(
                                "Account Status", "ACTIVE"
                        )
                        + CarbonEmailTemplate.row(
                                "Account Role", "Organization Head"
                        )
                        + CarbonEmailTemplate.row(
                                "Login Type", "Organization"
                        )
                )

                + CarbonEmailTemplate.paragraph(
                        "You can now sign in to CarbonDown using "
                        + "your registered email address and the "
                        + "password you created during registration."
                )

                + CarbonEmailTemplate.paragraph(
                        "Please select Organization on the sign-in page."
                )

                + """
                    <div style="background:#f1f7f2;
                    border-radius:12px;padding:22px;
                    margin:24px 0;">

                        <h3 style="color:#174d38;margin-top:0;">
                            Explore your organization workspace
                        </h3>

                        <p style="color:#52645a;line-height:1.8;">
                            👥 Manage and invite employees
                        </p>

                        <p style="color:#52645a;line-height:1.8;">
                            🌱 Monitor organizational carbon emissions
                        </p>

                        <p style="color:#52645a;line-height:1.8;">
                            📊 Explore sustainability analytics
                        </p>

                        <p style="color:#52645a;line-height:1.8;">
                            📄 Generate organizational reports
                        </p>

                    </div>
                    """

                + signInButton()

                + CarbonEmailTemplate.paragraph(
                        "We are excited to support your organization "
                        + "in building a greener and more sustainable future."
                );

        String html = CarbonEmailTemplate.build(
                "ORGANIZATION VERIFICATION",
                "🎉",
                "Congratulations! You're Approved",
                "Your organization is officially part of CarbonDown",
                headName,
                content
        );

        htmlMailService.send(
                email,
                "CarbonDown - Organization Application Approved",
                html
        );
    }

    public void sendOrganizationRejection(
            String email,
            String headName,
            String organizationName,
            String reason) {

        String content =
                CarbonEmailTemplate.paragraph(
                        "Thank you for your interest in joining CarbonDown."
                )

                + CarbonEmailTemplate.paragraph(
                        "After reviewing your organization application "
                        + "and submitted legal documents, our administration "
                        + "team was unable to approve your registration."
                )

                + """
                    <div style="background:#fff2f1;
                    border:1px solid #edceca;
                    border-radius:14px;padding:25px;
                    text-align:center;margin:24px 0;">

                        <div style="font-size:42px;">
                            📋
                        </div>

                        <h2 style="color:#a44848;margin:12px 0;">
                            APPLICATION REJECTED
                        </h2>

                        <p style="color:#a46b65;font-size:14px;">
                            Your organization account has not been activated.
                        </p>

                    </div>
                    """

                + CarbonEmailTemplate.details(
                        CarbonEmailTemplate.row(
                                "Organization", organizationName
                        )
                        + CarbonEmailTemplate.row(
                                "Registered Email", email
                        )
                        + CarbonEmailTemplate.row(
                                "Verification Status", "REJECTED"
                        )
                        + CarbonEmailTemplate.row(
                                "Account Status", "NOT ACTIVATED"
                        )
                )

                + """
                    <div style="background:#fff5f4;
                    border-left:4px solid #b45353;
                    border-radius:8px;padding:20px;
                    margin:24px 0;">

                        <strong style="color:#a44848;font-size:15px;">
                            Reason for rejection
                        </strong>

                        <p style="color:#795b57;font-size:14px;
                        line-height:1.8;white-space:pre-wrap;
                        overflow-wrap:anywhere;">%s</p>

                    </div>
                    """.formatted(
                        CarbonEmailTemplate.escape(reason)
                )

                + CarbonEmailTemplate.paragraph(
                        "You will not be able to access the "
                        + "organization workspace at this time."
                )

                + CarbonEmailTemplate.paragraph(
                        "Please contact the CarbonDown administration "
                        + "team for further clarification or assistance "
                        + "regarding your application."
                )

                + CarbonEmailTemplate.paragraph(
                        "We appreciate your interest in sustainability "
                        + "and thank you for your understanding."
                );

        String html = CarbonEmailTemplate.build(
                "ORGANIZATION VERIFICATION",
                "📋",
                "Application Status Update",
                "An update regarding your organization registration",
                headName,
                content
        );

        htmlMailService.send(
                email,
                "CarbonDown - Organization Application Rejected",
                html
        );
    }

    private String signInButton() {

        return frontendUrl.isBlank()
                ? ""
                : CarbonEmailTemplate.button(
                        "Sign in to CarbonDown",
                        frontendUrl
                );
    }
}