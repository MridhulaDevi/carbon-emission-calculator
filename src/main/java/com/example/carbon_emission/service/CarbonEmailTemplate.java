package com.example.carbon_emission.service;

import org.springframework.web.util.HtmlUtils;

public final class CarbonEmailTemplate {

    private CarbonEmailTemplate() {
    }

    public static String escape(Object value) {
        return HtmlUtils.htmlEscape(
                value == null ? "" : String.valueOf(value)
        );
    }

    public static String paragraph(String text) {
        return """
                <p style="font-size:15px;line-height:1.8;
                color:#52645a;margin:16px 0;">
                %s
                </p>
                """.formatted(escape(text));
    }

    public static String row(String label, Object value) {
        return """
                <tr>
                    <td style="padding:12px 8px;color:#728478;
                    font-size:13px;border-bottom:1px solid #dce9df;">
                        %s
                    </td>
                    <td style="padding:12px 8px;color:#214d36;
                    font-size:14px;font-weight:bold;text-align:right;
                    border-bottom:1px solid #dce9df;">
                        %s
                    </td>
                </tr>
                """.formatted(escape(label), escape(value));
    }

    public static String details(String rows) {
        return """
                <div style="background:#f1f7f2;padding:18px;
                border:1px solid #dce9df;border-radius:12px;
                margin:24px 0;">
                    <table width="100%%" cellspacing="0"
                    cellpadding="0">
                        %s
                    </table>
                </div>
                """.formatted(rows);
    }

    public static String highlight(
            String label,
            String value,
            String caption) {

        return """
                <div style="background:#edf6ee;border:1px solid #d4e8d8;
                border-radius:14px;padding:26px;text-align:center;
                margin:24px 0;">

                    <div style="color:#65836e;font-size:13px;
                    font-weight:bold;letter-spacing:1px;">
                        %s
                    </div>

                    <div style="font-size:30px;color:#174d38;
                    font-weight:bold;margin:15px 0;
                    font-family:monospace;word-break:break-all;">
                        %s
                    </div>

                    <div style="color:#6a8271;font-size:12px;">
                        %s
                    </div>
                </div>
                """.formatted(
                escape(label),
                escape(value),
                escape(caption)
        );
    }

    public static String button(String label, String url) {
        return """
                <div style="text-align:center;margin:28px 0;">
                    <a href="%s" style="display:inline-block;
                    padding:15px 30px;background:#246747;
                    color:#ffffff;text-decoration:none;
                    font-size:14px;font-weight:bold;
                    border-radius:9px;">
                        %s
                    </a>
                </div>
                """.formatted(escape(url), escape(label));
    }

    public static String build(
            String category,
            String icon,
            String title,
            String subtitle,
            String name,
            String content) {

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                    content="width=device-width,initial-scale=1.0">
                </head>

                <body style="margin:0;padding:0;background:#edf3ee;
                font-family:Arial,Helvetica,sans-serif;">

                <table width="100%%" cellspacing="0" cellpadding="0"
                style="background:#edf3ee;">
                    <tr>
                        <td align="center" style="padding:30px 12px;">

                            <table width="100%%" cellspacing="0"
                            cellpadding="0" style="max-width:620px;
                            background:#ffffff;border-radius:18px;
                            overflow:hidden;">

                                <tr>
                                    <td align="center"
                                    style="background:#174d38;
                                    padding:35px 20px;">

                                        <div style="font-size:36px;">
                                            🌿
                                        </div>

                                        <h1 style="color:#ffffff;
                                        font-size:29px;margin:10px 0;">
                                            CarbonDown
                                        </h1>

                                        <p style="color:#c9e2d0;
                                        font-size:13px;margin:0;">
                                            Small steps. A greener tomorrow.
                                        </p>
                                    </td>
                                </tr>

                                <tr>
                                    <td style="height:5px;
                                    background:#b9df83;"></td>
                                </tr>

                                <tr>
                                    <td style="padding:32px 28px;">

                                        <div style="text-align:center;">

                                            <div style="font-size:44px;
                                            margin-bottom:14px;">
                                                %s
                                            </div>

                                            <div style="font-size:11px;
                                            color:#548367;
                                            letter-spacing:2px;
                                            font-weight:bold;">
                                                %s
                                            </div>

                                            <h2 style="font-size:27px;
                                            color:#174d38;
                                            margin:12px 0;">
                                                %s
                                            </h2>

                                            <p style="color:#819187;
                                            font-size:14px;
                                            line-height:1.7;">
                                                %s
                                            </p>
                                        </div>

                                        <div style="height:1px;
                                        background:#e1ebe3;
                                        margin:25px 0;"></div>

                                        <h3 style="font-size:17px;
                                        color:#244c37;">
                                            Hello %s,
                                        </h3>

                                        %s

                                        <div style="height:1px;
                                        background:#e1ebe3;
                                        margin:25px 0;"></div>

                                        <p style="color:#60766a;
                                        font-size:14px;line-height:1.8;">
                                            Regards,<br>
                                            <strong style="color:#174d38;">
                                                Team CarbonDown
                                            </strong>
                                        </p>
                                    </td>
                                </tr>

                                <tr>
                                    <td align="center"
                                    style="background:#174d38;
                                    padding:24px;color:#ffffff;
                                    font-size:12px;line-height:1.9;">

                                        <strong>
                                            CarbonDown |
                                            Personal Climate Tracker
                                        </strong>

                                        <br>

                                        Together towards a sustainable future.

                                        <br>

                                        <span style="color:#a8c9b3;">
                                            This is an automated email.
                                            Please do not reply.
                                        </span>
                                    </td>
                                </tr>

                            </table>

                        </td>
                    </tr>
                </table>

                </body>
                </html>
                """.formatted(
                escape(icon),
                escape(category),
                escape(title),
                escape(subtitle),
                escape(name),
                content
        );
    }
}