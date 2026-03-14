package com.myapp.task.controller;

import com.myapp.task.dto.TaskRequest;
import com.myapp.task.dto.TaskResponse;
import com.myapp.task.dto.TaskStatusUpdateRequest;
import com.myapp.task.service.TaskService;
import com.myapp.task.util.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Slf4j
public class TaskController {

    private final TaskService taskService;

    @GetMapping("/technology/{technologyId}")
    public ResponseEntity<List<TaskResponse>> getTasksByTechnology(
            @PathVariable UUID technologyId,
            @RequestHeader("Authorization") String authHeader) {
        String userEmail = JwtUtil.extractEmail(authHeader);
        log.debug("GET /api/tasks/technology/{} for userEmail={}", technologyId, userEmail);
        List<TaskResponse> tasks = taskService.getTasksByTechnology(technologyId, userEmail);
        return ResponseEntity.ok(tasks);
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody TaskRequest request,
            @RequestHeader("Authorization") String authHeader) {
        String userEmail = JwtUtil.extractEmail(authHeader);
        log.debug("POST /api/tasks/ for userEmail={}", userEmail);
        TaskResponse response = taskService.createTask(request, userEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable UUID id,
            @Valid @RequestBody TaskRequest request,
            @RequestHeader("Authorization") String authHeader) {
        String userEmail = JwtUtil.extractEmail(authHeader);
        log.debug("PUT /api/tasks/{} for userEmail={}", id, userEmail);
        TaskResponse response = taskService.updateTask(id, request, userEmail);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TaskResponse> updateTaskStatus(
            @PathVariable UUID id,
            @Valid @RequestBody TaskStatusUpdateRequest request,
            @RequestHeader("Authorization") String authHeader) {
        String userEmail = JwtUtil.extractEmail(authHeader);
        log.debug("PATCH /api/tasks/{}/status to {} for userEmail={}", id, request.getStatus(), userEmail);
        TaskResponse response = taskService.updateTaskStatus(id, request.getStatus(), userEmail);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable UUID id,
            @RequestHeader("Authorization") String authHeader) {
        String userEmail = JwtUtil.extractEmail(authHeader);
        log.debug("DELETE /api/tasks/{} for userEmail={}", id, userEmail);
        taskService.deleteTask(id, userEmail);
        return ResponseEntity.noContent().build();
    }
}
