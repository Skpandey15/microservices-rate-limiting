package com.myapp.task.repository;

import com.myapp.task.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByTechnologyIdAndUserEmailOrderByCreatedAtAsc(UUID technologyId, String userEmail);
}
