package com.myapp.progress.repository;

import com.myapp.progress.entity.Category;
import com.myapp.progress.entity.TechStatus;
import com.myapp.progress.entity.Technology;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TechnologyRepository extends JpaRepository<Technology, UUID> {

    List<Technology> findByUserEmail(String userEmail);

    List<Technology> findByUserEmailAndCategory(String userEmail, Category category);

    List<Technology> findByUserEmailAndStatus(String userEmail, TechStatus status);

    @Query("SELECT t FROM Technology t WHERE t.userEmail = :userEmail AND LOWER(t.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Technology> findByUserEmailAndNameContaining(
            @Param("userEmail") String userEmail,
            @Param("name") String name);

    Optional<Technology> findByIdAndUserEmail(UUID id, String userEmail);

    boolean existsByIdAndUserEmail(UUID id, String userEmail);

    @Query("SELECT t FROM Technology t WHERE t.userEmail = :userEmail ORDER BY t.createdAt DESC")
    List<Technology> findByUserEmailOrderByCreatedAtDesc(@Param("userEmail") String userEmail);
}
