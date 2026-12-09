package com.example.carbon_emission.service;

import com.example.carbon_emission.dto.EmailService;
import com.example.carbon_emission.entity.SupportTicket;
import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.SupportTicketRepository;
import com.example.carbon_emission.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.io.IOException;

@Service
public class SupportTicketService {

    private static final Logger logger =
            LoggerFactory.getLogger(SupportTicketService.class);

    private final SupportTicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final NotificationEventService notificationEventService;
    private final EmailAfterCommitService emailAfterCommitService;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private static final Set<String> PRIORITIES =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    private static final Set<String> STATUSES =
            Set.of("OPEN", "IN_PROGRESS", "RESOLVED", "REJECTED");

    private static final Set<String> CATEGORIES =
            Set.of("TECHNICAL", "ACCOUNT", "EMISSION",
                    "FEATURE_REQUEST", "OTHER");

    public SupportTicketService(
            SupportTicketRepository ticketRepository,
            UserRepository userRepository,
            EmailService emailService,
            NotificationEventService notificationEventService,
            EmailAfterCommitService emailAfterCommitService) {

        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.notificationEventService = notificationEventService;
        this.emailAfterCommitService = emailAfterCommitService;
    }

    @Transactional
    public SupportTicket createTicket(
            String email,
            String title,
            String message,
            String category,
            String priority,
            MultipartFile attachment) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (title == null || title.isBlank()
                || title.length() > 200) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a valid issue title (maximum 200 characters)");
        }

        if (message == null || message.isBlank()
                || message.length() > 5000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a valid description (maximum 5000 characters)");
        }

        if (category == null || priority == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category and priority are required");
        }

        category = category.trim().toUpperCase(Locale.ROOT);
        priority = priority.trim().toUpperCase(Locale.ROOT);

        if (!CATEGORIES.contains(category)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid category");
        }

        if (!PRIORITIES.contains(priority)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid priority");
        }

        SupportTicket ticket = new SupportTicket();

        ticket.user = user;
        ticket.title = title.trim();
        ticket.message = message.trim();
        ticket.category = category;
        ticket.priority = priority;
        ticket.status = "OPEN";

        if (attachment != null && !attachment.isEmpty()) {
            saveAttachment(ticket, attachment);
        }

        SupportTicket savedTicket = ticketRepository.save(ticket);

        notificationEventService.supportTicketCreated(savedTicket);

        String recipient = user.getEmail();
        String name = user.getName();
        String number = savedTicket.getTicketNumber();
        String ticketTitle = savedTicket.title;
        String ticketPriority = savedTicket.priority;

        emailAfterCommitService.send(() -> {
            try {
                emailService.sendTicketConfirmation(
                        recipient,
                        name,
                        number,
                        ticketTitle,
                        ticketPriority
                );
            } catch (Exception e) {
                logger.warn(
                        "Confirmation email failed for ticket {}",
                        savedTicket.id, e
                );
            }
        });

        return savedTicket;
    }

    private void saveAttachment(
            SupportTicket ticket,
            MultipartFile attachment) {

        if (attachment.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Screenshot must be below 5 MB");
        }

        try {

            byte[] data = attachment.getBytes();

            boolean png = data.length >= 8
                    && (data[0] & 0xFF) == 0x89
                    && data[1] == 0x50
                    && data[2] == 0x4E
                    && data[3] == 0x47
                    && data[4] == 0x0D
                    && data[5] == 0x0A
                    && data[6] == 0x1A
                    && data[7] == 0x0A;

            boolean jpeg = data.length >= 3
                    && (data[0] & 0xFF) == 0xFF
                    && (data[1] & 0xFF) == 0xD8
                    && (data[2] & 0xFF) == 0xFF;

            if (!png && !jpeg) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Only PNG and JPEG screenshots are allowed");
            }

            ticket.attachmentName =
                    png ? "screenshot.png" : "screenshot.jpg";

            ticket.attachmentType =
                    png ? "image/png" : "image/jpeg";

            ticket.attachmentData = data;

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read screenshot");
        }
    }

    public List<SupportTicket> getUserTickets(String email) {

        return ticketRepository
                .findByUserEmailOrderByCreatedAtDesc(email);
    }

    public List<SupportTicket> getAllTickets() {

        return ticketRepository.findAllByOrderByCreatedAtDesc();
    }

    public SupportTicket getUserTicket(Long id, String email) {

        return ticketRepository.findByIdAndUserEmail(id, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ticket not found"));
    }

    public SupportTicket getTicket(Long id) {

        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ticket not found"));
    }

    @Transactional
    public synchronized SupportTicket updateTicket(
            Long id,
            String status,
            String adminResponse) {

        SupportTicket ticket = getTicket(id);

        if (status == null || status.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Status is required");
        }

        status = status.trim().toUpperCase(Locale.ROOT);

        if (!STATUSES.contains(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid status");
        }

        if (adminResponse != null && adminResponse.length() > 5000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Admin response cannot exceed 5000 characters");
        }

        if ("RESOLVED".equals(status)
                && (adminResponse == null || adminResponse.isBlank())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a resolution message before resolving");
        }

        String previousStatus = ticket.status;

        boolean newlyResolved =
                "RESOLVED".equals(status)
                && !"RESOLVED".equals(previousStatus);

        ticket.status = status;
        ticket.adminResponse = adminResponse;

        if (newlyResolved) {

            ticket.resolvedAt = LocalDateTime.now();

        } else if (!"RESOLVED".equals(status)) {

            ticket.resolvedAt = null;
        }

        ticket.updatedAt = LocalDateTime.now();

        SupportTicket updated = ticketRepository.save(ticket);

        notificationEventService.supportTicketUpdated(
                updated,
                previousStatus
        );

        if (newlyResolved) {

            String recipient = updated.user.getEmail();
            String name = updated.user.getName();
            String number = updated.getTicketNumber();
            String title = updated.title;
            String response = updated.adminResponse;

            emailAfterCommitService.send(() -> {
                try {

                    emailService.sendTicketResolved(
                            recipient,
                            name,
                            number,
                            title,
                            response
                    );

                } catch (Exception e) {

                    logger.warn(
                            "Resolution email failed for ticket {}",
                            updated.id, e
                    );
                }
            });
        }

        return updated;
    }
}