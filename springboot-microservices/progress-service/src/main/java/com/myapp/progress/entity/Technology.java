package com.myapp.progress.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "technologies",
        indexes = {
                @Index(name = "idx_technology_user_email", columnList = "user_email"),
                @Index(name = "idx_technology_status", columnList = "status"),
                @Index(name = "idx_technology_category", columnList = "category")
        })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Technology {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_email", nullable = false, length = 255)
    private String userEmail;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private Category category;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "total_topics", nullable = false)
    @Builder.Default
    private int totalTopics = 0;

    @Column(name = "completed_topics", nullable = false)
    @Builder.Default
    private int completedTopics = 0;

    @Column(name = "progress_percentage", nullable = false)
    @Builder.Default
    private double progressPercentage = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private TechStatus status = TechStatus.NOT_STARTED;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(name = "completed_date")
    private LocalDate completedDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @OneToMany(mappedBy = "technology", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<Topic> topics = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void recalculateProgress() {
        long count = topics.stream().filter(Topic::isCompleted).count();
        this.completedTopics = (int) count;
        this.totalTopics = topics.size();

        if (totalTopics > 0) {
            this.progressPercentage = Math.round(((double) completedTopics / totalTopics) * 100.0 * 10.0) / 10.0;
        } else {
            this.progressPercentage = 0.0;
        }

        if (progressPercentage >= 100.0) {
            this.status = TechStatus.COMPLETED;
            if (this.completedDate == null) {
                this.completedDate = LocalDate.now();
            }
        } else if (completedTopics > 0) {
            this.status = TechStatus.IN_PROGRESS;
        } else {
            this.status = TechStatus.NOT_STARTED;
        }
    }
}
