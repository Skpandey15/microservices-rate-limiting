package com.myapp.progress.service;

import com.myapp.progress.dto.*;
import com.myapp.progress.entity.*;
import com.myapp.progress.exception.*;
import com.myapp.progress.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProgressService {
    private final TechnologyRepository technologyRepository;
    private final TopicRepository topicRepository;

    @Transactional
    public TechnologyResponse createTechnology(String userEmail, TechnologyRequest request) {
        Technology t = Technology.builder()
                .userEmail(userEmail).name(request.getName()).category(request.getCategory())
                .description(request.getDescription()).totalTopics(request.getTotalTopics())
                .startDate(request.getStartDate()).targetDate(request.getTargetDate())
                .status(TechStatus.NOT_STARTED).build();
        return mapToResponse(technologyRepository.save(t), false);
    }

    @Transactional(readOnly = true)
    public List<TechnologyResponse> getAllTechnologies(String userEmail, Category category, TechStatus status, String nameFilter) {
        List<Technology> list;
        if (nameFilter != null && !nameFilter.isBlank())
            list = technologyRepository.findByUserEmailAndNameContaining(userEmail, nameFilter);
        else if (category != null)
            list = technologyRepository.findByUserEmailAndCategory(userEmail, category);
        else if (status != null)
            list = technologyRepository.findByUserEmailOrderByCreatedAtDesc(userEmail);
        return list.stream().map(t -> mapToResponse(t, false)).toList(); // CB-FIX: CWE-UNKNOWN — use-stream-toList
    }

    @Transactional(readOnly = true)

    @Transactional(readOnly = true)
    public TechnologyResponse getTechnology(String userEmail, UUID id) {
        return mapToResponse(findForUser(userEmail, id), true);
    }

    @Transactional
    public TechnologyResponse updateTechnology(String userEmail, UUID id, TechnologyRequest request) {
        Technology t = findForUser(userEmail, id);
        t.setName(request.getName()); t.setCategory(request.getCategory());
        t.setDescription(request.getDescription()); t.setStartDate(request.getStartDate());
        t.setTargetDate(request.getTargetDate());
        return mapToResponse(technologyRepository.save(t), true);
    }

    @Transactional
    public void deleteTechnology(String userEmail, UUID id) {
        technologyRepository.delete(findForUser(userEmail, id));
    }

    @Transactional
    public TopicResponse addTopic(String userEmail, UUID techId, TopicRequest req) {
        Technology tech = findForUser(userEmail, techId);
        Topic topic = Topic.builder().technology(tech).title(req.getTitle()).description(req.getDescription())
                .resources(req.getResources()).notes(req.getNotes()).orderIndex(req.getOrderIndex()).completed(false).build();
        topic = topicRepository.save(topic);
        tech.getTopics().add(topic);
        updateProgress(tech);
        technologyRepository.save(tech);
        return mapToTopicResponse(topic);
    }

    @Transactional
    public TopicResponse markTopicComplete(String userEmail, UUID techId, UUID topicId) {
        Technology tech = findForUser(userEmail, techId);
        Topic topic = topicRepository.findByIdAndTechnologyId(topicId, techId)
                .orElseThrow(() -> new ResourceNotFoundException("Topic", "id", topicId));
        if (!topic.isCompleted()) {
            topic.setCompleted(true); topic.setCompletedAt(Instant.now());
            topicRepository.save(topic);
            tech.getTopics().replaceAll(t -> t.getId().equals(topicId) ? topic : t);
            updateProgress(tech); technologyRepository.save(tech);
        }
        return mapToTopicResponse(topic);
    }

    @Transactional(readOnly = true)
    public ProgressSummaryResponse getProgressSummary(String userEmail) {
        List<Technology> techs = technologyRepository.findByUserEmail(userEmail);
        int total = techs.size();
        double overall = total > 0 ? Math.round(techs.stream().mapToDouble(Technology::getProgressPercentage).average().orElse(0)*10)/10.0 : 0;
        Map<Category, ProgressSummaryResponse.CategorySummary> catMap = new EnumMap<>(Category.class);
        techs.stream().collect(Collectors.groupingBy(Technology::getCategory)).forEach((cat, lst) -> {
            double avg = Math.round(lst.stream().mapToDouble(Technology::getProgressPercentage).average().orElse(0)*10)/10.0;
            catMap.put(cat, ProgressSummaryResponse.CategorySummary.builder()
                    .total(lst.size())
                    .completed((int)lst.stream().filter(t->t.getStatus()==TechStatus.COMPLETED).count())
                    .inProgress((int)lst.stream().filter(t->t.getStatus()==TechStatus.IN_PROGRESS).count())
                .id(t.getId()).name(t.getName()).category(t.getCategory()).description(t.getDescription())
                .id(t.getId()).name(t.getName()).category(t.getCategory()).description(t.getDescription())
                .totalTopics(t.getTotalTopics()).completedTopics(t.getCompletedTopics())
                .progressPercentage(t.getProgressPercentage()).status(t.getStatus())
                .startDate(t.getStartDate()).targetDate(t.getTargetDate()).completedDate(t.getCompletedDate())
                .createdAt(t.getCreatedAt()).updatedAt(t.getUpdatedAt());
        if (includeTopics) b.topics(topicRepository.findByTechnologyIdOrderByOrderIndexAsc(t.getId())
                .stream().map(this::mapToTopicResponse).toList()); // CB-FIX: CWE-UNKNOWN — use-stream-toList
        return b.build();
    }
    private TopicResponse mapToTopicResponse(Topic tp) {
        Technology t = technologyRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Technology","id",id));
        if (!t.getUserEmail().equals(email)) throw new UnauthorizedException("No permission for technology: "+id);
        return t;
    }
    private void updateProgress(Technology t) {
        List<Topic> topics = t.getTopics();
        if (topics == null || topics.isEmpty()) { topics = topicRepository.findByTechnologyId(t.getId()); t.setTopics(topics); }
        t.recalculateProgress();
    }
    private TechnologyResponse mapToResponse(Technology t, boolean includeTopics) {
        TechnologyResponse.TechnologyResponseBuilder b = TechnologyResponse.builder()
                .id(t.getId()).name(t.getName()).category(t.getCategory()).description(t.getDescription())
                .totalTopics(t.getTotalTopics()).completedTopics(t.getCompletedTopics())
                .progressPercentage(t.getProgressPercentage()).status(t.getStatus())
                .startDate(t.getStartDate()).targetDate(t.getTargetDate()).completedDate(t.getCompletedDate())
                .createdAt(t.getCreatedAt()).updatedAt(t.getUpdatedAt());
        if (includeTopics) b.topics(topicRepository.findByTechnologyIdOrderByOrderIndexAsc(t.getId())
                .stream().map(this::mapToTopicResponse).collect(Collectors.toList()));
        return b.build();
    }
    private TopicResponse mapToTopicResponse(Topic tp) {
        return TopicResponse.builder().id(tp.getId()).technologyId(tp.getTechnology().getId())
                .title(tp.getTitle()).description(tp.getDescription()).completed(tp.isCompleted())
                .completedAt(tp.getCompletedAt()).resources(tp.getResources()).notes(tp.getNotes())
                .orderIndex(tp.getOrderIndex()).createdAt(tp.getCreatedAt()).updatedAt(tp.getUpdatedAt()).build();
    }
}
