package com.myapp.task.dto;

import com.myapp.task.entity.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskRequest {

    @NotNull(message = "Technology ID is required")
    private UUID technologyId;

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @Builder.Default
    private Priority priority = Priority.MEDIUM;

    private LocalDate dueDate;

    private String notes;

    private String resourceUrl;
}
