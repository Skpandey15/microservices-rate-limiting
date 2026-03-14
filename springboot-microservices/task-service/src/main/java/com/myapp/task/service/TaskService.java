package com.myapp.task.service;

import com.myapp.task.dto.TaskRequest;
import com.myapp.task.dto.TaskResponse;
import com.myapp.task.entity.Task;
import com.myapp.task.entity.TaskStatus;
import com.myapp.task.exception.ResourceNotFoundException;
import com.myapp.task.exception.ServiceUnavailableException;
import com.myapp.task.repository.TaskRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    private static final String CIRCUIT_BREAKER_NAME = "taskService";

    private final TaskRepository taskRepository;

    @CircuitBreaker(name = CIRCUIT_BREAKER_NAME, fallbackMethod = "getTasksByTechnologyFallback")
    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByTechnology(UUID technologyId, String userEmail) {
        log.debug("Fetching tasks for technologyId={} userEmail={}", technologyId, userEmail);
        return taskRepository
                .findByTechnologyIdAndUserEmailOrderByCreatedAtAsc(technologyId, userEmail)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @CircuitBreaker(name = CIRCUIT_BREAKER_NAME, fallbackMethod = "createTaskFallback")
    @Transactional
    public TaskResponse createTask(TaskRequest req, String userEmail) {
        log.debug("Creating task for userEmail={} technologyId={}", userEmail, req.getTechnologyId());
        Task task = Task.builder()
                .technologyId(req.getTechnologyId())
                .userEmail(userEmail)
                .title(req.getTitle())
                .description(req.getDescription())
                .priority(req.getPriority() != null ? req.getPriority() : com.myapp.task.entity.Priority.MEDIUM)
                .dueDate(req.getDueDate())
                .notes(req.getNotes())
                .resourceUrl(req.getResourceUrl())
                .build();
        Task saved = taskRepository.save(task);
        log.info("Created task id={} for userEmail={}", saved.getId(), userEmail);
        return toResponse(saved);
    }

    @CircuitBreaker(name = CIRCUIT_BREAKER_NAME, fallbackMethod = "updateTaskFallback")
    @Transactional
    public TaskResponse updateTask(UUID id, TaskRequest req, String userEmail) {
        log.debug("Updating task id={} for userEmail={}", id, userEmail);
        Task task = findTaskForUser(id, userEmail);
        task.setTechnologyId(req.getTechnologyId());
        task.setTitle(req.getTitle());
        task.setDescription(req.getDescription());
        if (req.getPriority() != null) {
            task.setPriority(req.getPriority());
        }
        task.setDueDate(req.getDueDate());
        task.setNotes(req.getNotes());
        task.setResourceUrl(req.getResourceUrl());
        Task saved = taskRepository.save(task);
        log.info("Updated task id={} for userEmail={}", id, userEmail);
        return toResponse(saved);
    }

    @CircuitBreaker(name = CIRCUIT_BREAKER_NAME, fallbackMethod = "updateTaskStatusFallback")
    @Transactional
    public TaskResponse updateTaskStatus(UUID id, TaskStatus status, String userEmail) {
        log.debug("Updating status of task id={} to {} for userEmail={}", id, status, userEmail);
        Task task = findTaskForUser(id, userEmail);
        task.setStatus(status);
        if (status == TaskStatus.IN_PROGRESS && task.getStartedAt() == null) {
            task.setStartedAt(LocalDateTime.now());
        }
        if (status == TaskStatus.DONE) {
            task.setCompletedAt(LocalDateTime.now());
        }
        Task saved = taskRepository.save(task);
        log.info("Updated status of task id={} to {} for userEmail={}", id, status, userEmail);
        return toResponse(saved);
    }

    @CircuitBreaker(name = CIRCUIT_BREAKER_NAME, fallbackMethod = "deleteTaskFallback")
    @Transactional
    public void deleteTask(UUID id, String userEmail) {
        log.debug("Deleting task id={} for userEmail={}", id, userEmail);
        Task task = findTaskForUser(id, userEmail);
        taskRepository.delete(task);
        log.info("Deleted task id={} for userEmail={}", id, userEmail);
    }

    // -------------------------------------------------------------------------
    // Fallback methods
    // -------------------------------------------------------------------------

    public List<TaskResponse> getTasksByTechnologyFallback(UUID technologyId, String userEmail, Throwable t) {
        log.warn("Circuit breaker fallback for getTasksByTechnology technologyId={} userEmail={}: {}",
                technologyId, userEmail, t.getMessage());
        return Collections.emptyList();
    }

    public TaskResponse createTaskFallback(TaskRequest req, String userEmail, Throwable t) {
        log.warn("Circuit breaker fallback for createTask userEmail={}: {}", userEmail, t.getMessage());
        throw new ServiceUnavailableException("Task service is temporarily unavailable. Please try again later.");
    }

    public TaskResponse updateTaskFallback(UUID id, TaskRequest req, String userEmail, Throwable t) {
        log.warn("Circuit breaker fallback for updateTask id={} userEmail={}: {}", id, userEmail, t.getMessage());
        throw new ServiceUnavailableException("Task service is temporarily unavailable. Please try again later.");
    }

    public TaskResponse updateTaskStatusFallback(UUID id, TaskStatus status, String userEmail, Throwable t) {
        log.warn("Circuit breaker fallback for updateTaskStatus id={} userEmail={}: {}", id, userEmail, t.getMessage());
        throw new ServiceUnavailableException("Task service is temporarily unavailable. Please try again later.");
    }

    public void deleteTaskFallback(UUID id, String userEmail, Throwable t) {
        log.warn("Circuit breaker fallback for deleteTask id={} userEmail={}: {}", id, userEmail, t.getMessage());
        throw new ServiceUnavailableException("Task service is temporarily unavailable. Please try again later.");
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private Task findTaskForUser(UUID id, String userEmail) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
        if (!task.getUserEmail().equals(userEmail)) {
            throw new ResourceNotFoundException("Task not found with id: " + id);
        }
        return task;
    }

    private TaskResponse toResponse(Task task) {
        return TaskResponse.builder()
                .id(task.getId())
                .technologyId(task.getTechnologyId())
                .userEmail(task.getUserEmail())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .priority(task.getPriority())
                .dueDate(task.getDueDate())
                .notes(task.getNotes())
                .resourceUrl(task.getResourceUrl())
                .startedAt(task.getStartedAt())
                .completedAt(task.getCompletedAt())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }
}
