package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.recommendation.CreateRecommendationRequest;
import com.example.demo.dto.recommendation.RecommendationResponse;
import com.example.demo.entity.*;
import com.example.demo.enums.ProjectRole;
import com.example.demo.event.ProjectEvent;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendationService {

    private static final int DEFAULT_REQUIRED_LEVEL = 3;
    private static final int TOP_N = 3;

    private final RecommendationRepository recommendationRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository memberRepository;
    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final UserRepository userRepository;
    private final TaskHistoryService historyService;
    private final ApplicationEventPublisher events;

    private record Candidate(User user, int tier, int strong, int matched,
                             long openTasks, long openEstimate, double avgLevel, String reason) {
    }

    @EventListener
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onProjectEvent(ProjectEvent event) {
        if (!"TASK_CREATED".equals(event.type())) {
            return;
        }
        try {
            taskRepository.findById(event.entityId())
                    .filter(t -> t.getAssignee() == null)
                    .ifPresent(this::buildRecommendations);
        } catch (RuntimeException ex) {
            log.warn("Не удалось подобрать исполнителя для задачи {}", event.entityId(), ex);
        }
    }

    @Transactional
    public List<RecommendationResponse> generate(Long taskId) {
        return buildRecommendations(loadTask(taskId)).stream().map(Mapper::recommendation).toList();
    }

    @Transactional
    public RecommendationResponse createRecommendation(Long taskId, CreateRecommendationRequest request) {
        Task task = loadTask(taskId);
        Long projectId = task.getProject().getId();
        if (!memberRepository.existsByProject_IdAndUser_Id(projectId, request.suggestedUserId())) {
            throw Errors.badRequest("Пользователь не участвует в проекте");
        }
        Recommendation rec = new Recommendation();
        rec.setTask(task);
        rec.setSuggestedUser(userRepository.getReferenceById(request.suggestedUserId()));
        rec.setReason(request.reason());
        recommendationRepository.save(rec);
        events.publishEvent(new ProjectEvent(projectId, "RECOMMENDATIONS_READY", taskId));
        return Mapper.recommendation(rec);
    }

    @Transactional(readOnly = true)
    public List<RecommendationResponse> getRecommendationsByTaskId(Long taskId) {
        loadTask(taskId);
        return recommendationRepository.findAllByTask_IdOrderByLevelAscIdAsc(taskId).stream()
                .map(Mapper::recommendation).toList();
    }

    @Transactional(readOnly = true)
    public List<RecommendationResponse> getMyRecommendations(Long taskId, User user) {
        loadTask(taskId);
        return recommendationRepository.findAllByTask_IdAndSuggestedUser_Id(taskId, user.getId()).stream()
                .map(Mapper::recommendation).toList();
    }

    @Transactional(readOnly = true)
    public RecommendationResponse getRecommendationById(Long taskId, Long recommendationId) {
        return Mapper.recommendation(loadRecommendation(taskId, recommendationId));
    }

    /** Принять: назначает исполнителя, остальные нерешённые рекомендации по задаче отклоняются. */
    @Transactional
    public RecommendationResponse acceptRecommendation(Long taskId, Long recommendationId, User actor) {
        Recommendation rec = loadRecommendation(taskId, recommendationId);
        ensurePending(rec);
        Task task = rec.getTask();
        Long projectId = task.getProject().getId();
        Long userId = rec.getSuggestedUser().getId();
        if (!memberRepository.existsByProject_IdAndUser_Id(projectId, userId)) {
            throw Errors.conflict("Предложенный пользователь больше не участвует в проекте");
        }
        User oldAssignee = task.getAssignee();
        task.setAssignee(rec.getSuggestedUser());
        historyService.record(task, actor, "assignee",
                oldAssignee == null ? null : oldAssignee.getUsername(),
                rec.getSuggestedUser().getUsername());

        rec.setAccepted(true);
        for (Recommendation other : recommendationRepository.findAllByTask_IdAndAcceptedIsNull(taskId)) {
            if (!other.getId().equals(rec.getId())) {
                other.setAccepted(false);
            }
        }
        events.publishEvent(new ProjectEvent(projectId, "TASK_UPDATED", taskId));
        events.publishEvent(new ProjectEvent(projectId, "RECOMMENDATIONS_READY", taskId));
        return Mapper.recommendation(rec);
    }

    @Transactional
    public RecommendationResponse rejectRecommendation(Long taskId, Long recommendationId) {
        Recommendation rec = loadRecommendation(taskId, recommendationId);
        ensurePending(rec);
        rec.setAccepted(false);
        events.publishEvent(new ProjectEvent(rec.getTask().getProject().getId(), "RECOMMENDATIONS_READY", taskId));
        return Mapper.recommendation(rec);
    }

    private List<Recommendation> buildRecommendations(Task task) {
        Long projectId = task.getProject().getId();
        String text = String.join(" ", nz(task.getName()), nz(task.getDescription()), nz(task.getRequirement()))
                .toLowerCase();
        String requirement = nz(task.getRequirement()).toLowerCase();

        Map<Long, Integer> requiredLevels = new LinkedHashMap<>();
        Map<Long, String> skillNames = new HashMap<>();
        for (Skill skill : skillRepository.findAll()) {
            String name = skill.getName().toLowerCase();
            Pattern word = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(name) + "(?![\\p{L}\\p{N}])");
            if (word.matcher(text).find()) {
                Matcher level = Pattern.compile(Pattern.quote(name) + "\\s*[:=]\\s*([1-5])").matcher(requirement);
                requiredLevels.put(skill.getId(), level.find() ? Integer.parseInt(level.group(1)) : DEFAULT_REQUIRED_LEVEL);
                skillNames.put(skill.getId(), skill.getName());
            }
        }

        Map<Long, long[]> load = new HashMap<>();
        for (Object[] row : taskRepository.workloadByAssignee(projectId)) {
            load.put(((Number) row[0]).longValue(),
                    new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
        }

        List<Candidate> candidates = new ArrayList<>();
        for (ProjectMember member : memberRepository.findAllByProject_Id(projectId)) {
            if (member.getRole() == ProjectRole.PROJECT_MANAGER) {
                continue;
            }
            User user = member.getUser();
            Map<Long, Integer> levels = new HashMap<>();
            for (UserSkill us : userSkillRepository.findAllByUser_Id(user.getId())) {
                levels.put(us.getId().getSkillId(), us.getLevel() == null ? 0 : us.getLevel());
            }
            long[] userLoad = load.getOrDefault(user.getId(), new long[]{0, 0});
            candidates.add(evaluate(user, requiredLevels, skillNames, levels, userLoad));
        }

        candidates.sort((a, b) -> {
            int c = Integer.compare(a.tier(), b.tier());
            if (c != 0) return c;
            c = Integer.compare(b.strong(), a.strong());
            if (c != 0) return c;
            c = Long.compare(a.openTasks(), b.openTasks());
            if (c != 0) return c;
            c = Long.compare(a.openEstimate(), b.openEstimate());
            if (c != 0) return c;
            c = Double.compare(b.avgLevel(), a.avgLevel());
            if (c != 0) return c;
            return Long.compare(a.user().getId(), b.user().getId());
        });

        // 4. сохраняем топ-N
        recommendationRepository.deleteAllByTask_IdAndAcceptedIsNull(task.getId());
        List<Recommendation> saved = new ArrayList<>();
        for (Candidate c : candidates.stream().limit(TOP_N).toList()) {
            Recommendation rec = new Recommendation();
            rec.setTask(task);
            rec.setSuggestedUser(c.user());
            rec.setLevel(c.tier());
            rec.setReason(c.reason());
            saved.add(recommendationRepository.save(rec));
        }
        events.publishEvent(new ProjectEvent(projectId, "RECOMMENDATIONS_READY", task.getId()));
        return saved;
    }

    private Candidate evaluate(User user, Map<Long, Integer> required, Map<Long, String> names,
                               Map<Long, Integer> levels, long[] load) {
        int strong = 0;
        int matched = 0;
        double sum = 0;
        List<String> parts = new ArrayList<>();
        for (Map.Entry<Long, Integer> need : required.entrySet()) {
            Integer has = levels.get(need.getKey());
            String name = names.get(need.getKey());
            if (has == null) {
                parts.add(name + " — нет (нужен " + need.getValue() + ")");
                continue;
            }
            matched++;
            sum += has;
            if (has >= need.getValue()) {
                strong++;
            }
            parts.add(name + " " + has + "/" + need.getValue());
        }
        int tier;
        if (required.isEmpty()) {
            tier = 3;
        } else if (strong == required.size()) {
            tier = 1;
        } else if (matched > 0) {
            tier = 2;
        } else {
            tier = 3;
        }
        String workload = "В работе: " + load[0] + " задач, сумма оценок " + load[1] + ".";
        String reason = switch (tier) {
            case 1 -> "Уровень 1 (профильный): навыки соответствуют требованиям — "
                    + String.join(", ", parts) + ". " + workload;
            case 2 -> "Уровень 2 (частичное совпадение): " + String.join(", ", parts) + ". " + workload;
            default -> required.isEmpty()
                    ? "Уровень 3 (резерв): в тексте задачи не найдено навыков из каталога, выбор по загрузке. " + workload
                    : "Уровень 3 (резерв): нужных навыков нет, выбор по загрузке. " + workload;
        };
        return new Candidate(user, tier, strong, matched, load[0], load[1],
                matched == 0 ? 0 : sum / matched, reason);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private Task loadTask(Long taskId) {
        return taskRepository.findById(taskId).orElseThrow(() -> Errors.notFound("Задача не найдена"));
    }

    private Recommendation loadRecommendation(Long taskId, Long recommendationId) {
        return recommendationRepository.findById(recommendationId)
                .filter(r -> r.getTask().getId().equals(taskId))
                .orElseThrow(() -> Errors.notFound("Рекомендация не найдена"));
    }

    private static void ensurePending(Recommendation rec) {
        if (rec.getAccepted() != null) {
            throw Errors.conflict("Рекомендация уже обработана");
        }
    }
}