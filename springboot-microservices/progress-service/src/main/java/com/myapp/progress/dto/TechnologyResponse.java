package com.myapp.progress.dto;

import com.myapp.progress.entity.Category;
import com.myapp.progress.entity.TechStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TechnologyResponse {

    private UUID id;
    private String name;
    private Category category;
    private String description;
    private int totalTopics;
    private int completedTopics;
    private double progressPercentage;
    private TechStatus status;
    private LocalDate startDate;
    private LocalDate targetDate;
    private LocalDate completedDate;
    private Instant createdAt;
    private Instant updatedAt;
    private List<TopicResponse> topics;
}
