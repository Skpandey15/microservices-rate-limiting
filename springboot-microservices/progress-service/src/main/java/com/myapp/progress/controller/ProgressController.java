package com.myapp.progress.controller;

import com.myapp.progress.dto.*;
import com.myapp.progress.entity.Category;
import com.myapp.progress.entity.TechStatus;
import com.myapp.progress.service.ProgressService;
import com.myapp.progress.util.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/progress")
@RequiredArgsConstructor
@Slf4j
public class ProgressController {

    private final ProgressService progressService;

    private String extractEmail(String authHeader) {
        return JwtUtil.extractEmail(authHeader);
    }

    @GetMapping("/technologies")
    public ResponseEntity<List<TechnologyResponse>> getAllTechnologies(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(value = "category", required = false) Category category,
            @RequestParam(value = "status", required = false) TechStatus status,
            @RequestParam(value = "name", required = false) String name) {
        String userEmail = extractEmail(authHeader);
        List<TechnologyResponse> technologies = progressService.getAllTechnologies(userEmail, category, status, name);
        return ResponseEntity.ok(technologies);
    }

    @PostMapping("/technologies")
    public ResponseEntity<TechnologyResponse> createTechnology(
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody TechnologyRequest request) {
        String userEmail = extractEmail(authHeader);
        TechnologyResponse response = progressService.createTechnology(userEmail, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/technologies/{id}")
    public ResponseEntity<TechnologyResponse> getTechnology(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable UUID id) {
        String userEmail = extractEmail(authHeader);
        TechnologyResponse response = progressService.getTechnology(userEmail, id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/technologies/{id}")
    public ResponseEntity<TechnologyResponse> updateTechnology(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable UUID id,
            @Valid @RequestBody TechnologyRequest request) {
        String userEmail = extractEmail(authHeader);
        TechnologyResponse response = progressService.updateTechnology(userEmail, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/technologies/{id}")
    public ResponseEntity<Void> deleteTechnology(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable UUID id) {
        String userEmail = extractEmail(authHeader);
        progressService.deleteTechnology(userEmail, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/technologies/{techId}/topics")
    public ResponseEntity<TopicResponse> addTopic(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable UUID techId,
            @Valid @RequestBody TopicRequest request) {
        String userEmail = extractEmail(authHeader);
        TopicResponse response = progressService.addTopic(userEmail, techId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/technologies/{techId}/topics/{topicId}/complete")
    public ResponseEntity<TopicResponse> markTopicComplete(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable UUID techId,
            @PathVariable UUID topicId) {
        String userEmail = extractEmail(authHeader);
        TopicResponse response = progressService.markTopicComplete(userEmail, techId, topicId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/summary")
    public ResponseEntity<ProgressSummaryResponse> getProgressSummary(
            @RequestHeader("Authorization") String authHeader) {
        String userEmail = extractEmail(authHeader);
        ProgressSummaryResponse summary = progressService.getProgressSummary(userEmail);
        return ResponseEntity.ok(summary);
    }
}
