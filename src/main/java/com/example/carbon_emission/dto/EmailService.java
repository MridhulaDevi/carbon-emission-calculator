package com.example.carbon_emission.dto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtp(String email, String name, String otp) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(email);

        message.setSubject(
                "CarbonDown - Password Reset Verification"
        );

        message.setText(
                "Hello " + name + ",\n\n"

                + "We received a request to reset your "
                + "CarbonDown account password.\n\n"

                + "Your verification code is: " + otp + "\n\n"

                + "This code is valid for 5 minutes.\n\n"

                + "Please do not share this code with anyone.\n\n"

                + "If you did not request a password reset, "
                + "you can safely ignore this email.\n\n"

                + "Small steps today. A greener tomorrow.\n\n"

                + "Regards,\n"
                + "Team CarbonDown"
        );

        mailSender.send(message);
    }

    public void sendTicketConfirmation(
            String email,
            String name,
            String ticketNumber,
            String title,
            String priority) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(email);

        message.setSubject(
                "CarbonDown - Support Ticket Received #" 
                + ticketNumber
        );

        message.setText(
                "Hello " + name + ",\n\n"

                + "Your support request has been received successfully.\n\n"

                + "Ticket ID: " + ticketNumber + "\n"
                + "Issue: " + title + "\n"
                + "Priority: " + priority + "\n"
                + "Status: OPEN\n\n"

                + "Our support team will review your issue.\n"

                + "You can track your ticket status from the "
                + "Support Center in CarbonDown.\n\n"

                + "Thank you for your patience.\n\n"

                + "Regards,\n"
                + "Team CarbonDown"
        );

        mailSender.send(message);
    }

    public void sendTicketResolved(
            String email,
            String name,
            String ticketNumber,
            String title,
            String resolution) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(email);

        message.setSubject(
                "CarbonDown - Support Ticket Resolved #"
                + ticketNumber
        );

        message.setText(
                "Hello " + name + ",\n\n"

                + "We are happy to inform you that your "
                + "support ticket has been resolved.\n\n"

                + "Ticket ID: " + ticketNumber + "\n"
                + "Issue: " + title + "\n"
                + "Status: RESOLVED\n\n"

                + "Resolution:\n"
                + resolution + "\n\n"

                + "You can view the complete details in "
                + "your Support Center.\n\n"

                + "Thank you for helping us improve CarbonDown.\n\n"

                + "Regards,\n"
                + "Team CarbonDown"
        );

        mailSender.send(message);
    }
}