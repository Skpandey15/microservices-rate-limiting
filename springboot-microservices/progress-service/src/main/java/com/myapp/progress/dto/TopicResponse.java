package com.myapp.progress.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicResponse {

    private UUID id;
    private UUID technologyId;
    private String title;
    private String description;
    private boolean completed;
    private Instant completedAt;
    private String resources;
    private String notes;
    private int orderIndex;
    private Instant createdAt;
    private Instant updatedAt;
}
