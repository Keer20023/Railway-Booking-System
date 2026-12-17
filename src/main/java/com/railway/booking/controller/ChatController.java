package com.railway.booking.controller;

import com.railway.booking.dto.ChatRequest;
import com.railway.booking.dto.ChatResponse;
import com.railway.booking.service.ChatService;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = "*")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return chatService.chat(request);
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of(
                "geminiConfigured", chatService.isGeminiConfigured(),
                "model", chatService.getGeminiModel()
        );
    }
}
