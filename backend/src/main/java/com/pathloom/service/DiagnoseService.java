package com.pathloom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.pathloom.common.BizException;
import com.pathloom.dto.DiagnoseDtos;
import com.pathloom.entity.AiLog;
import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.entity.WrongQuestion;
import com.pathloom.llm.JsonExtractor;
import com.pathloom.llm.LlmClient;
import com.pathloom.llm.LlmException;
import com.pathloom.llm.PromptTemplates;
import com.pathloom.llm.RuleDiagnoser;
import com.pathloom.mapper.AiLogMapper;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import com.pathloom.mapper.WrongQuestionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class DiagnoseService {

    private static final int WRONG_PENALTY = -7;

    private final WrongQuestionMapper wrongMapper;
    private final CourseMapper courseMapper;
    private final KnowledgePointMapper kpMapper;
    private final AiLogMapper aiLogMapper;
    private final MasteryService masteryService;
    private final LlmClient llmClient;

    public DiagnoseService(WrongQuestionMapper wrongMapper, CourseMapper courseMapper,
                           KnowledgePointMapper kpMapper, AiLogMapper aiLogMapper,
                           MasteryService masteryService, LlmClient llmClient) {
        this.wrongMapper = wrongMapper;
        this.courseMapper = courseMapper;
        this.kpMapper = kpMapper;
        this.aiLogMapper = aiLogMapper;
        this.masteryService = masteryService;
        this.llmClient = llmClient;
    }

    private record Diagnosis(Long kpId, String cause, String suggestion, String practice,
                             boolean usedAi) {
    }

    @Transactional
    public DiagnoseDtos.DiagnoseVo diagnose(Long userId, DiagnoseDtos.DiagnoseReq req) {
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
        Diagnosis diagnosis = build(userId, course, points, mastery, req);

        int before = diagnosis.kpId() == null ? 0 : masteryService.get(userId, diagnosis.kpId());
        int after = before;
        if (diagnosis.kpId() != null) {
            after = masteryService.applyDelta(userId, diagnosis.kpId(), WRONG_PENALTY);
        }
        String kpName = null;
        String chapter = null;
        for (KnowledgePoint kp : points) {
            if (kp.getId().equals(diagnosis.kpId())) {
                kpName = kp.getName();
                chapter = kp.getChapter();
                break;
            }
        }

        WrongQuestion question = new WrongQuestion();
        question.setUserId(userId);
        question.setCourseId(course.getId());
        question.setStem(req.stem().trim());
        question.setMyAnswer(req.myAnswer());
        question.setCorrectAnswer(req.correctAnswer());
        question.setKpId(diagnosis.kpId());
        question.setCause(diagnosis.cause());
        question.setSuggestion(diagnosis.suggestion());
        question.setPractice(diagnosis.practice());
        question.setMasteryDelta(after - before);
        question.setCreatedAt(LocalDateTime.now());
        wrongMapper.insert(question);

        return new DiagnoseDtos.DiagnoseVo(question.getId(), diagnosis.kpId(), kpName, chapter,
                diagnosis.cause(), diagnosis.suggestion(), diagnosis.practice(),
                before, after, after - before, diagnosis.usedAi(), question.getCreatedAt());
    }

    public List<DiagnoseDtos.DiagnoseVo> history(Long userId, Long courseId) {
        List<WrongQuestion> rows = wrongMapper.selectList(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(courseId != null, WrongQuestion::getCourseId, courseId)
                .orderByDesc(WrongQuestion::getId)
                .last("limit 10"));
        Map<Long, KnowledgePoint> index = new HashMap<>();
        kpMapper.selectList(null).forEach(kp -> index.put(kp.getId(), kp));
        return rows.stream().map(row -> {
            KnowledgePoint kp = row.getKpId() == null ? null : index.get(row.getKpId());
            return new DiagnoseDtos.DiagnoseVo(row.getId(), row.getKpId(),
                    kp == null ? null : kp.getName(), kp == null ? null : kp.getChapter(),
                    row.getCause(), row.getSuggestion(), row.getPractice(),
                    null, null, row.getMasteryDelta(), null, row.getCreatedAt());
        }).toList();
    }

    private Diagnosis build(Long userId, Course course, List<KnowledgePoint> points,
                            Map<Long, Integer> mastery, DiagnoseDtos.DiagnoseReq req) {
        if (llmClient.available()) {
            long start = System.currentTimeMillis();
            try {
                String raw = llmClient.chatJson(PromptTemplates.DIAGNOSE_SYSTEM,
                        PromptTemplates.diagnoseUserPrompt(course.getName(), req.stem(),
                                req.myAnswer(), req.correctAnswer(), points));
                JsonNode root = JsonExtractor.extract(raw);
                Long kpId = root == null ? null : validKp(root.path("kpId").asLong(), points);
                if (kpId != null) {
                    writeLog(userId, "diagnose", req.stem(), raw, "success",
                            (int) (System.currentTimeMillis() - start));
                    return new Diagnosis(kpId,
                            JsonExtractor.trim(root.path("cause").asText(""), 200),
                            JsonExtractor.trim(root.path("suggestion").asText(""), 300),
                            JsonExtractor.trim(root.path("practice").asText(""), 300), true);
                }
                writeLog(userId, "diagnose", req.stem(), raw, "fallback",
                        (int) (System.currentTimeMillis() - start));
            } catch (LlmException e) {
                log.warn("大模型诊断失败: {}", e.getMessage());
                writeLog(userId, "diagnose", req.stem(), e.getMessage(), "error",
                        (int) (System.currentTimeMillis() - start));
            }
        }
        RuleDiagnoser.Result result = RuleDiagnoser.diagnose(points, mastery, req.stem(),
                req.myAnswer(), req.correctAnswer());
        return new Diagnosis(result.kpId(), result.cause(), result.suggestion(),
                result.practice(), false);
    }

    private Long validKp(Long kpId, List<KnowledgePoint> points) {
        return points.stream().anyMatch(kp -> kp.getId().equals(kpId)) ? kpId : null;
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
}
