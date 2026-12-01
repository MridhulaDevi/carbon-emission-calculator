package com.example.carbon_emission.controller;

import com.example.carbon_emission.entity.SupportTicket;
import com.example.carbon_emission.service.SupportTicketService;

import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class SupportTicketController {

    private final SupportTicketService ticketService;

    public SupportTicketController(
            SupportTicketService ticketService) {

        this.ticketService = ticketService;
    }

    @PostMapping(
            value = "/api/support",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<SupportTicket> createTicket(
            @RequestParam("title") String title,
            @RequestParam("message") String message,
            @RequestParam("category") String category,
            @RequestParam("priority") String priority,
            @RequestParam(
                    value = "attachment",
                    required = false
            ) MultipartFile attachment,
            Authentication authentication) {

        SupportTicket ticket = ticketService.createTicket(
                authentication.getName(),
                title,
                message,
                category,
                priority,
                attachment
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ticket);
    }

    @GetMapping("/api/support")
    public List<SupportTicket> getUserTickets(
            Authentication authentication) {

        return ticketService.getUserTickets(
                authentication.getName()
        );
    }

    @GetMapping("/api/support/{id}")
    public SupportTicket getUserTicket(
            @PathVariable Long id,
            Authentication authentication) {

        return ticketService.getUserTicket(
                id, authentication.getName()
        );
    }

    @GetMapping("/api/support/{id}/attachment")
    public ResponseEntity<byte[]> getUserAttachment(
            @PathVariable Long id,
            Authentication authentication) {

        SupportTicket ticket = ticketService.getUserTicket(
                id, authentication.getName()
        );

        return attachmentResponse(ticket);
    }

    @GetMapping("/api/admin/support")
    public List<SupportTicket> getAllTickets() {

        return ticketService.getAllTickets();
    }

    @GetMapping("/api/admin/support/{id}")
    public SupportTicket getAdminTicket(
            @PathVariable Long id) {

        return ticketService.getTicket(id);
    }

    @PutMapping("/api/admin/support/{id}")
    public SupportTicket updateTicket(
            @PathVariable Long id,
            @RequestBody TicketUpdateRequest request) {

        return ticketService.updateTicket(
                id,
                request.status(),
                request.adminResponse()
        );
    }

    @GetMapping("/api/admin/support/{id}/attachment")
    public ResponseEntity<byte[]> getAdminAttachment(
            @PathVariable Long id) {

        return attachmentResponse(
                ticketService.getTicket(id)
        );
    }

    private ResponseEntity<byte[]> attachmentResponse(
            SupportTicket ticket) {

        if (ticket.attachmentData == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No screenshot attached");
        }

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                ticket.attachmentType
                        )
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\""
                                + ticket.attachmentName + "\""
                )
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(ticket.attachmentData);
    }

    public record TicketUpdateRequest(
            String status,
            String adminResponse
    ) {
    }
}