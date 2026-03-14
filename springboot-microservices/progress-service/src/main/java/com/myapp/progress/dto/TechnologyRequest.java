package com.myapp.progress.dto;

import com.myapp.progress.entity.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TechnologyRequest {

    @NotBlank(message = "Technology name is required")
    @Size(min = 1, max = 100, message = "Name must be between 1 and 100 characters")
    private String name;

    @NotNull(message = "Category is required")
    private Category category;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private int totalTopics;

    private LocalDate startDate;

    private LocalDate targetDate;
}
