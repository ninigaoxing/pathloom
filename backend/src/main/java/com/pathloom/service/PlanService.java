package com.pathloom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.pathloom.common.BizException;
import com.pathloom.dto.PlanDtos;
import com.pathloom.entity.*;
import com.pathloom.llm.JsonExtractor;
import com.pathloom.llm.LlmClient;
import com.pathloom.llm.LlmException;
import com.pathloom.llm.PromptTemplates;
import com.pathloom.llm.RulePlanner;
import com.pathloom.mapper.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
public class PlanService {

    private final LearningGoalMapper goalMapper;
    private final StudyPlanMapper planMapper;
    private final PlanTaskMapper taskMapper;
    private final CourseMapper courseMapper;
    private final KnowledgePointMapper kpMapper;
    private final AiLogMapper aiLogMapper;
    private final MasteryService masteryService;
    private final LlmClient llmClient;

    public PlanService(LearningGoalMapper goalMapper, StudyPlanMapper planMapper,
                       PlanTaskMapper taskMapper, CourseMapper courseMapper,
                       KnowledgePointMapper kpMapper, AiLogMapper aiLogMapper,
                       MasteryService masteryService, LlmClient llmClient) {
        this.goalMapper = goalMapper;
        this.planMapper = planMapper;
        this.taskMapper = taskMapper;
        this.courseMapper = courseMapper;
        this.kpMapper = kpMapper;
        this.aiLogMapper = aiLogMapper;
        this.masteryService = masteryService;
        this.llmClient = llmClient;
    }

    private record Candidate(String summary, List<RulePlanner.WeekSpec> weeks, boolean usedAi) {
    }

    @Transactional
    public PlanDtos.PlanVo generate(Long userId, PlanDtos.GenerateReq req) {
        Course course = courseMapper.selectById(req.courseId());
        if (course == null) {
            throw BizException.notFound("课程不存在");
        }
        List<KnowledgePoint> points = kpMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getCourseId, course.getId())
                .orderByAsc(KnowledgePoint::getSortOrder));
        if (points.isEmpty()) {
            throw new BizException("该课程还没有知识点数据");
        }
        Map<Long, Integer> mastery = masteryService.mapOf(userId);
        int weeklyHours = req.weeklyHours() == null ? 8 : Math.max(1, Math.min(40, req.weeklyHours()));
        int weeks = resolveWeeks(req.deadline(), weeklyHours, points, mastery);

        archiveActive(userId);

        LearningGoal goal = new LearningGoal();
        goal.setUserId(userId);
        goal.setCourseId(course.getId());
        goal.setGoalText(req.goal().trim());
        goal.setDeadline(req.deadline());
        goal.setWeeklyHours(weeklyHours);
        goal.setStatus("active");
        goal.setCreatedAt(LocalDateTime.now());
        goalMapper.insert(goal);

        Candidate candidate = buildCandidate(userId, course, req, weeks, weeklyHours, points, mastery);

        StudyPlan plan = new StudyPlan();
        plan.setGoalId(goal.getId());
        plan.setUserId(userId);
        plan.setSource(candidate.usedAi() ? "AI" : "RULE");
        plan.setSummary(candidate.summary());
        plan.setTotalWeeks(candidate.weeks().size());
        plan.setCreatedAt(LocalDateTime.now());
        planMapper.insert(plan);

        for (RulePlanner.WeekSpec week : candidate.weeks()) {
            int index = 0;
            for (RulePlanner.TaskSpec spec : week.tasks()) {
                PlanTask task = new PlanTask();
                task.setPlanId(plan.getId());
                task.setUserId(userId);
                task.setWeekIndex(week.weekIndex());
                task.setKpId(spec.kpId());
                task.setTitle(spec.title());
                task.setDetail(spec.detail());
                task.setEstMinutes(spec.estMinutes());
                task.setSortOrder(index++);
                task.setStatus("todo");
                taskMapper.insert(task);
            }
        }
        return toVo(plan, goal, course);
    }

    public PlanDtos.PlanVo active(Long userId) {
        StudyPlan plan = activePlan(userId);
        if (plan == null) {
            return null;
        }
        LearningGoal goal = goalMapper.selectById(plan.getGoalId());
        Course course = courseMapper.selectById(goal.getCourseId());
        return toVo(plan, goal, course);
    }

    public StudyPlan activePlan(Long userId) {
        LearningGoal goal = goalMapper.selectOne(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .eq(LearningGoal::getStatus, "active")
                .orderByDesc(LearningGoal::getId)
                .last("limit 1"));
        if (goal == null) {
            return null;
        }
        return planMapper.selectOne(new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getGoalId, goal.getId())
                .orderByDesc(StudyPlan::getId)
                .last("limit 1"));
    }

    @Transactional
    public PlanDtos.PlanVo toggleTask(Long userId, Long taskId) {
        PlanTask task = requireTask(userId, taskId);
        boolean done = "done".equals(task.getStatus());
        task.setStatus(done ? "todo" : "done");
        task.setDoneAt(done ? null : LocalDateTime.now());
        taskMapper.updateById(task);
        if (task.getKpId() != null) {
            masteryService.applyDelta(userId, task.getKpId(), done ? -4 : 4);
        }
        return toVoById(userId, task.getPlanId());
    }

    @Transactional
    public PlanDtos.PlanVo adjustTask(Long userId, Long taskId, PlanDtos.AdjustReq req) {
        PlanTask task = requireTask(userId, taskId);
        if (req.title() != null && !req.title().isBlank()) {
            task.setTitle(req.title().trim());
        }
        if (req.estMinutes() != null) {
            task.setEstMinutes(Math.max(15, Math.min(240, req.estMinutes())));
        }
        taskMapper.updateById(task);
        return toVoById(userId, task.getPlanId());
    }

    @Transactional
    public PlanDtos.PlanVo moveTask(Long userId, Long taskId, String direction) {
        PlanTask task = requireTask(userId, taskId);
        List<PlanTask> siblings = taskMapper.selectList(new LambdaQueryWrapper<PlanTask>()
                .eq(PlanTask::getPlanId, task.getPlanId())
                .eq(PlanTask::getWeekIndex, task.getWeekIndex())
                .orderByAsc(PlanTask::getSortOrder));
        int index = -1;
        for (int i = 0; i < siblings.size(); i++) {
            if (siblings.get(i).getId().equals(taskId)) {
                index = i;
                break;
            }
        }
        int target = "up".equalsIgnoreCase(direction) ? index - 1 : index + 1;
        if (index < 0 || target < 0 || target >= siblings.size()) {
            return toVoById(userId, task.getPlanId());
        }
        PlanTask other = siblings.get(target);
        int temp = task.getSortOrder() == null ? 0 : task.getSortOrder();
        task.setSortOrder(other.getSortOrder() == null ? 0 : other.getSortOrder());
        other.setSortOrder(temp);
        taskMapper.updateById(task);
        taskMapper.updateById(other);
        return toVoById(userId, task.getPlanId());
    }

    private PlanTask requireTask(Long userId, Long taskId) {
        PlanTask task = taskMapper.selectById(taskId);
        if (task == null || !userId.equals(task.getUserId())) {
            throw BizException.notFound("任务不存在");
        }
        return task;
    }

    private void archiveActive(Long userId) {
        List<LearningGoal> goals = goalMapper.selectList(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .eq(LearningGoal::getStatus, "active"));
        for (LearningGoal goal : goals) {
            goal.setStatus("archived");
            goalMapper.updateById(goal);
        }
    }

    private int resolveWeeks(LocalDate deadline, int weeklyHours, List<KnowledgePoint> points,
                             Map<Long, Integer> mastery) {
        if (deadline != null) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), deadline);
            if (days < 0) {
                throw new BizException("截止日期不能早于今天");
            }
            int weeks = (int) Math.ceil(days / 7.0);
            return Math.max(1, Math.min(12, weeks == 0 ? 1 : weeks));
        }
        int totalMinutes = points.stream()
                .mapToInt(kp -> kp.getEstMinutes() == null ? 45 : kp.getEstMinutes())
                .sum();
        int weakLift = (int) points.stream()
                .filter(kp -> mastery.getOrDefault(kp.getId(), 45) < 50).count();
        int need = totalMinutes + weakLift * 20;
        int capacity = Math.max(60, weeklyHours * 60);
        return Math.max(1, Math.min(8, (int) Math.ceil(need / (double) capacity)));
    }

    private Candidate buildCandidate(Long userId, Course course, PlanDtos.GenerateReq req, int weeks,
                                     int weeklyHours, List<KnowledgePoint> points,
                                     Map<Long, Integer> mastery) {
        if (llmClient.available()) {
            long start = System.currentTimeMillis();
            try {
                String raw = llmClient.chatJson(PromptTemplates.PLAN_SYSTEM,
                        PromptTemplates.planUserPrompt(course.getName(), req.goal(), weeks,
                                weeklyHours, points, mastery));
                JsonNode root = JsonExtractor.extract(raw);
                Candidate parsed = parse(root, points, weeks);
                int cost = (int) (System.currentTimeMillis() - start);
                if (parsed != null) {
                    writeLog(userId, "plan", req.goal(), raw, "success", cost);
                    return parsed;
                }
                log.warn("大模型计划输出无法解析，切换到规则兜底");
                writeLog(userId, "plan", req.goal(), raw, "fallback", cost);
            } catch (LlmException e) {
                log.warn("大模型生成计划失败: {}", e.getMessage());
                writeLog(userId, "plan", req.goal(), e.getMessage(), "error",
                        (int) (System.currentTimeMillis() - start));
            }
        }
        return new Candidate("按掌握度与难度排序，先补基础再上难点的可执行路径。",
                RulePlanner.build(points, mastery, weeks, weeklyHours), false);
    }

    private Candidate parse(JsonNode root, List<KnowledgePoint> points, int weeks) {
        if (root == null || !root.has("weeks")) {
            return null;
        }
        Map<Long, KnowledgePoint> index = new HashMap<>();
        points.forEach(kp -> index.put(kp.getId(), kp));
        List<RulePlanner.WeekSpec> result = new ArrayList<>();
        int weekNo = 1;
        for (JsonNode week : root.path("weeks")) {
            List<RulePlanner.TaskSpec> tasks = new ArrayList<>();
            for (JsonNode task : week.path("tasks")) {
                KnowledgePoint kp = index.get(task.path("kpId").asLong());
                if (kp == null) {
                    continue;
                }
                String title = task.path("title").asText("").isBlank()
                        ? "攻克「" + kp.getName() + "」" : task.path("title").asText().trim();
                String detail = task.path("detail").asText(
                        "阅读 " + kp.getChapter() + " 相关章节并完成配套练习。").trim();
                int minutes = task.path("estMinutes").asInt(45);
                tasks.add(new RulePlanner.TaskSpec(kp.getId(), JsonExtractor.trim(title, 40),
                        JsonExtractor.trim(detail, 90), Math.max(20, Math.min(180, minutes))));
                if (tasks.size() >= 8) {
                    break;
                }
            }
            if (tasks.isEmpty()) {
                continue;
            }
            String theme = week.path("theme").asText("").trim();
            result.add(new RulePlanner.WeekSpec(weekNo++, theme.isBlank() ? "本周重点" : theme, tasks));
            if (result.size() >= 12) {
                break;
            }
        }
        if (result.isEmpty()) {
            return null;
        }
        String summary = JsonExtractor.trim(root.path("summary").asText(""), 200);
        return new Candidate(summary.isBlank() ? "模型已按你的目标拆解为 " + result.size() + " 周计划。"
                : summary, result, true);
    }

    private void writeLog(Long userId, String scene, String request, String response,
                          String status, int latency) {
        try {
            AiLog aiLog = new AiLog();
            aiLog.setUserId(userId);
            aiLog.setScene(scene);
            aiLog.setRequest(JsonExtractor.trim(request, 1000));
            aiLog.setResponse(JsonExtractor.trim(response, 1500));
            aiLog.setStatus(status);
            aiLog.setLatencyMs(latency);
            aiLog.setCreatedAt(LocalDateTime.now());
            aiLogMapper.insert(aiLog);
        } catch (Exception e) {
            log.debug("写 AI 日志失败: {}", e.getMessage());
        }
    }

    private PlanDtos.PlanVo toVoById(Long userId, Long planId) {
        StudyPlan plan = planMapper.selectById(planId);
        if (plan == null || !userId.equals(plan.getUserId())) {
            throw BizException.notFound("计划不存在");
        }
        LearningGoal goal = goalMapper.selectById(plan.getGoalId());
        return toVo(plan, goal, courseMapper.selectById(goal.getCourseId()));
    }

    private PlanDtos.PlanVo toVo(StudyPlan plan, LearningGoal goal, Course course) {
        List<PlanTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<PlanTask>()
                .eq(PlanTask::getPlanId, plan.getId())
                .orderByAsc(PlanTask::getWeekIndex)
                .orderByAsc(PlanTask::getSortOrder));
        Map<Long, String> kpNames = new HashMap<>();
        kpMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                        .eq(KnowledgePoint::getCourseId, goal.getCourseId()))
                .forEach(kp -> kpNames.put(kp.getId(), kp.getName()));

        Map<Integer, List<PlanTask>> grouped = new TreeMap<>();
        tasks.forEach(t -> grouped.computeIfAbsent(t.getWeekIndex(), k -> new ArrayList<>()).add(t));

        List<PlanDtos.WeekVo> weeks = new ArrayList<>();
        int done = 0;
        for (Map.Entry<Integer, List<PlanTask>> entry : grouped.entrySet()) {
            List<PlanDtos.TaskVo> taskVos = new ArrayList<>();
            int minutes = 0;
            int weekDone = 0;
            for (PlanTask task : entry.getValue()) {
                boolean isDone = "done".equals(task.getStatus());
                if (isDone) {
                    done++;
                    weekDone++;
                }
                minutes += task.getEstMinutes() == null ? 0 : task.getEstMinutes();
                taskVos.add(new PlanDtos.TaskVo(task.getId(), task.getWeekIndex(), task.getKpId(),
                        kpNames.get(task.getKpId()), task.getTitle(), task.getDetail(),
                        task.getEstMinutes(), task.getStatus()));
            }
            String theme = entry.getValue().get(0).getTitle();
            weeks.add(new PlanDtos.WeekVo(entry.getKey(), theme, minutes, weekDone,
                    entry.getValue().size(), taskVos));
        }
        int progress = tasks.isEmpty() ? 0 : done * 100 / tasks.size();
        return new PlanDtos.PlanVo(plan.getId(), goal.getId(), goal.getCourseId(),
                course == null ? "" : course.getName(), goal.getGoalText(), goal.getDeadline(),
                goal.getWeeklyHours(), plan.getSource(), plan.getSummary(), plan.getTotalWeeks(),
                progress, "AI".equals(plan.getSource()), weeks);
    }
}
