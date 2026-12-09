package com.example.carbon_emission.controller;

import com.example.carbon_emission.dto.ChatbotRequest;
import com.example.carbon_emission.dto.ChatbotResponse;

import com.example.carbon_emission.service.ChatbotService;
import com.example.carbon_emission.service.ChatbotContextService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/chatbot")
public class ChatbotController {

    private static final Logger logger =
            LoggerFactory.getLogger(ChatbotController.class);

    private final ChatbotService chatbotService;
    private final ChatbotContextService contextService;

    public ChatbotController(
            ChatbotService chatbotService,
            ChatbotContextService contextService) {

        this.chatbotService = chatbotService;
        this.contextService = contextService;
    }

    @PostMapping("/ask")
    public ResponseEntity<ChatbotResponse> ask(
            @RequestBody ChatbotRequest request,
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return ResponseEntity.status(401)
                    .body(new ChatbotResponse(
                            "Please sign in to use Cardo."
                    ));
        }

        String question = request.getQuestion();

        if (question == null || question.isBlank()) {

            return ResponseEntity.badRequest()
                    .body(new ChatbotResponse(
                            "Please enter a question."
                    ));
        }

        question = question.trim();

        if (question.length() > 1000) {

            return ResponseEntity.badRequest()
                    .body(new ChatbotResponse(
                            "Please keep your question below 1000 characters."
                    ));
        }

        String history = request.getHistory();

        if (history == null) {
            history = "";
        }

        if (history.length() > 3000) {

            history = history.substring(
                    history.length() - 3000
            );
        }

        try {

            String email = authentication.getName();

            String context =
                    contextService.buildContext(email);

            String answer =
                    chatbotService.generateAnswer(
                            question,
                            context,
                            history
                    );

            return ResponseEntity.ok(
                    new ChatbotResponse(answer)
            );

        } catch (AccessDeniedException e) {

            return ResponseEntity.status(403)
                    .body(new ChatbotResponse(
                            "You do not have permission to access this information."
                    ));

        } catch (Exception e) {

            logger.error("Cardo request failed", e);

            return ResponseEntity.status(500)
                    .body(new ChatbotResponse(
                            "I couldn't retrieve your information right now. Please try again."
                    ));
        }
    }
}