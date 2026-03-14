package com.myapp.progress.repository;

import com.myapp.progress.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TopicRepository extends JpaRepository<Topic, UUID> {

    List<Topic> findByTechnologyIdOrderByOrderIndexAsc(UUID technologyId);

    List<Topic> findByTechnologyIdAndCompleted(UUID technologyId, boolean completed);

    long countByTechnologyId(UUID technologyId);

    long countByTechnologyIdAndCompleted(UUID technologyId, boolean completed);

    Optional<Topic> findByIdAndTechnologyId(UUID id, UUID technologyId);

    @Query("SELECT t FROM Topic t WHERE t.technology.id = :techId ORDER BY t.orderIndex ASC")
    List<Topic> findByTechnologyId(@Param("techId") UUID technologyId);

    void deleteByTechnologyId(UUID technologyId);
}
