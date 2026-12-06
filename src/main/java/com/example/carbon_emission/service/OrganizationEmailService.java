package com.example.carbon_emission.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class OrganizationEmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public OrganizationEmailService(
            JavaMailSender mailSender) {

        this.mailSender = mailSender;
    }

    public void sendEmployeeInvitation(
            String email,
            String employeeName,
            String organizationName,
            String temporaryPassword) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(email);

        message.setSubject(
                "Welcome to CarbonDown - " + organizationName
        );

        message.setText(
                "Dear " + employeeName + ",\n\n" +

                "Welcome to CarbonDown!\n\n" +

                "You have been registered as an employee of "
                + organizationName + ".\n\n" +

                "Your login credentials are:\n\n" +

                "Email: " + email + "\n" +

                "Temporary Password: "
                + temporaryPassword + "\n\n" +

                "Please select Individual on the CarbonDown "
                + "sign-in page and log in using these credentials.\n\n" +

                "You must change your temporary password "
                + "before accessing your dashboard.\n\n" +

                "Your temporary password expires in 24 hours.\n\n" +

                "Please do not share your credentials with anyone.\n\n" +

                "Together, let's build a greener future.\n\n" +

                "Regards,\n" +
                "CarbonDown Sustainability Team"
        );

        mailSender.send(message);
    }
}