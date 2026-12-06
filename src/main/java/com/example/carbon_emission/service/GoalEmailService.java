package com.example.carbon_emission.service;

import com.example.carbon_emission.entity.Goal;
import com.example.carbon_emission.entity.User;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import jakarta.mail.internet.MimeMessage;

@Service
public class GoalEmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public GoalEmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendGoalCompletionEmail(Goal goal) {

        User user = goal.getUser();

        double target = goal.getTarget();
        double actual = goal.getProgress();
        double remaining = Math.max(0, target - actual);

        String name = HtmlUtils.htmlEscape(user.getName());
        String title = HtmlUtils.htmlEscape(goal.getTitle());

        try {

            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, false, "UTF-8");

            helper.setFrom(senderEmail, "CarbonDown");
            helper.setTo(user.getEmail());

            helper.setSubject(
                    "Congratulations! Your sustainability goal is complete!"
            );

            String html = """
                <html>
                <body style="margin:0;padding:25px;background:#eef5f0;
                font-family:Arial,sans-serif;color:#243b30;">

                <div style="max-width:600px;margin:auto;background:white;
                border-radius:18px;overflow:hidden;">

                    <div style="background:#174d38;padding:30px;
                    text-align:center;color:white;">

                        <h1 style="margin:0;">CarbonDown</h1>
                        <p>Small steps. A greener tomorrow.</p>

                    </div>

                    <div style="padding:30px;">

                        <div style="text-align:center;background:#e8f5ec;
                        padding:25px;border-radius:14px;">

                            <div style="font-size:48px;">🏆</div>

                            <h2 style="color:#24734d;">
                                Goal Accomplished!
                            </h2>

                            <p>You made a difference.</p>

                        </div>

                        <h3>Dear %s,</h3>

                        <p>Congratulations on successfully completing
                        your sustainability goal and staying within
                        your carbon emission budget!</p>

                        <div style="background:#f4f8f5;padding:20px;
                        border-radius:12px;line-height:1.8;">

                            <h3 style="color:#24734d;">Your Achievement</h3>

                            <p><b>Goal:</b> %s</p>

                            <p><b>Emission Budget:</b>
                            %.2f kg CO₂e</p>

                            <p><b>Actual Emissions:</b>
                            %.2f kg CO₂e</p>

                            <p><b>Unused Budget:</b>
                            %.2f kg CO₂e</p>

                            <p><b>Start Date:</b> %s</p>

                            <p><b>End Date:</b> %s</p>

                            <p style="color:#24734d;">
                            <b>Status: Successfully Completed ✓</b></p>

                        </div>

                        <p>Your commitment to sustainability is worth
                        celebrating. Keep tracking your activities,
                        setting meaningful goals and making
                        environmentally conscious choices.</p>

                        <p>Keep growing. Keep inspiring. Keep going green!</p>

                        <p>Best regards,<br>
                        <b>Team CarbonDown</b></p>

                    </div>

                    <div style="background:#174d38;color:white;
                    padding:20px;text-align:center;font-size:12px;">

                        CarbonDown | Personal Climate Tracker<br>
                        Together towards a sustainable future.

                    </div>

                </div>
                </body>
                </html>
                """.formatted(
                    name,
                    title,
                    target,
                    actual,
                    remaining,
                    goal.getStartDate(),
                    goal.getEndDate()
            );

            helper.setText(html, true);

            mailSender.send(message);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Unable to send goal completion email", e
            );
        }
    }
}