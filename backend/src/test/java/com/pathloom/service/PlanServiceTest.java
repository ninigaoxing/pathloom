package com.pathloom.service;

import com.pathloom.common.BizException;
import com.pathloom.dto.PlanDtos;
import com.pathloom.entity.AiLog;
import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.entity.LearningGoal;
import com.pathloom.entity.PlanTask;
import com.pathloom.entity.StudyPlan;
import com.pathloom.llm.LlmClient;
import com.pathloom.llm.LlmException;
import com.pathloom.mapper.AiLogMapper;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import com.pathloom.mapper.LearningGoalMapper;
import com.pathloom.mapper.PlanTaskMapper;
import com.pathloom.mapper.StudyPlanMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 学习路径生成是 LLM 降级策略的主战场，这里用 mock 把三条分支都固定下来：
 * 1) 模型返回合法 JSON → 用 AI 计划并写 success 日志；
 * 2) 模型抛 LlmException（超时/额度不足等）→ 规则引擎兜底并写 error 日志；
 * 3) 模型返回的 kpId 都不在本课程 → 视为不可用，规则兜底并写 fallback 日志。
 * 整个测试不连 MySQL、不启 Spring，任何机器都能稳定运行。
 */
class PlanServiceTest {

    private static final Long USER_ID = 7L;
    private static final Long COURSE_ID = 1L;

    private LearningGoalMapper goalMapper;
    private StudyPlanMapper planMapper;
    private PlanTaskMapper taskMapper;
    private CourseMapper courseMapper;
    private KnowledgePointMapper kpMapper;
    private AiLogMapper aiLogMapper;
    private MasteryService masteryService;
    private LlmClient llmClient;
    private PlanService planService;

    private Course course;
    private List<KnowledgePoint> points;
    private List<PlanTask> insertedTasks;
    private LearningGoal insertedGoal;
    private StudyPlan insertedPlan;

    @BeforeEach
    void setUp() {
        goalMapper = mock(LearningGoalMapper.class);
        planMapper = mock(StudyPlanMapper.class);
        taskMapper = mock(PlanTaskMapper.class);
        courseMapper = mock(CourseMapper.class);
        kpMapper = mock(KnowledgePointMapper.class);
        aiLogMapper = mock(AiLogMapper.class);
        masteryService = mock(MasteryService.class);
        llmClient = mock(LlmClient.class);
        planService = new PlanService(goalMapper, planMapper, taskMapper, courseMapper,
                kpMapper, aiLogMapper, masteryService, llmClient);

        course = new Course();
        course.setId(COURSE_ID);
        course.setCode("DS");
        course.setName("数据结构与算法");

        points = List.of(
                point(1L, "数组与链表", 1),
                point(2L, "栈与队列", 2),
                point(3L, "图算法", 4));
        insertedTasks = new ArrayList<>();
        insertedGoal = null;
        insertedPlan = null;
        AtomicLong taskIds = new AtomicLong(100);

        when(courseMapper.selectById(anyLong())).thenReturn(course);
        when(kpMapper.selectList(any())).thenReturn(points);
        when(masteryService.mapOf(USER_ID)).thenReturn(Map.of(1L, 80, 2L, 40, 3L, 60));
        when(goalMapper.selectList(any())).thenReturn(List.of());
        doAnswer(inv -> {
            insertedGoal = inv.getArgument(0);
            insertedGoal.setId(10L);
            return 1;
        }).when(goalMapper).insert(any(LearningGoal.class));
        when(goalMapper.selectById(anyLong())).thenAnswer(inv -> insertedGoal);
        doAnswer(inv -> {
            insertedPlan = inv.getArgument(0);
            insertedPlan.setId(20L);
            return 1;
        }).when(planMapper).insert(any(StudyPlan.class));
        when(planMapper.selectById(anyLong())).thenAnswer(inv -> insertedPlan);
        doAnswer(inv -> {
            PlanTask task = inv.getArgument(0);
            task.setId(taskIds.incrementAndGet());
            insertedTasks.add(task);
            return 1;
        }).when(taskMapper).insert(any(PlanTask.class));
        when(taskMapper.selectList(any())).thenAnswer(inv -> new ArrayList<>(insertedTasks));
    }

    private KnowledgePoint point(long id, String name, int difficulty) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setId(id);
        kp.setCourseId(COURSE_ID);
        kp.setCode("KP" + id);
        kp.setName(name);
        kp.setChapter("第" + id + "章");
        kp.setSummary(name + "摘要");
        kp.setDifficulty(difficulty);
        kp.setEstMinutes(45);
        kp.setSortOrder((int) id);
        return kp;
    }

    private PlanDtos.GenerateReq request() {
        return new PlanDtos.GenerateReq(COURSE_ID, "两周内补齐图算法", LocalDate.now().plusDays(14), 6);
    }

    @Test
    void generateUsesLlmPlanWhenModelReturnsValidJson() {
        when(llmClient.available()).thenReturn(true);
        when(llmClient.chatJson(anyString(), anyString())).thenReturn("""
                {"summary":"模型计划","weeks":[{"weekIndex":1,"theme":"图论","tasks":[
                  {"kpId":3,"title":"图算法专项","detail":"刷 3 道题","estMinutes":60}]}]}
                """);

        PlanDtos.PlanVo vo = planService.generate(USER_ID, request());

        assertEquals("AI", vo.source());
        assertTrue(vo.usedAi());
        assertEquals("模型计划", vo.summary());
        assertEquals(1, vo.totalWeeks());
        assertEquals(1, vo.weeks().size());
        // toVo 用每周第一个任务标题作为周主题
        assertEquals("图算法专项", vo.weeks().get(0).theme());
        assertEquals("图算法", vo.weeks().get(0).tasks().get(0).kpName());
        assertEquals(60, vo.weeks().get(0).minutes());
        assertEquals(20L, vo.id());

        ArgumentCaptor<AiLog> captor = ArgumentCaptor.forClass(AiLog.class);
        verify(aiLogMapper).insert(captor.capture());
        AiLog log = captor.getValue();
        assertEquals("plan", log.getScene());
        assertEquals("success", log.getStatus());
        assertEquals("两周内补齐图算法", log.getRequest());
        assertTrue(log.getLatencyMs() >= 0);
    }

    @Test
    void generateFallsBackToRuleEngineWhenLlmThrows() {
        when(llmClient.available()).thenReturn(true);
        when(llmClient.chatJson(anyString(), anyString())).thenThrow(new LlmException("模拟超时"));

        PlanDtos.PlanVo vo = planService.generate(USER_ID, request());

        assertEquals("RULE", vo.source());
        assertFalse(vo.usedAi());
        assertFalse(vo.weeks().isEmpty());

        ArgumentCaptor<AiLog> captor = ArgumentCaptor.forClass(AiLog.class);
        verify(aiLogMapper).insert(captor.capture());
        assertEquals("error", captor.getValue().getStatus());
        assertTrue(captor.getValue().getResponse().contains("模拟超时"));
    }

    @Test
    void generateFallsBackWhenModelKpIdsAreOutOfCourseRange() {
        when(llmClient.available()).thenReturn(true);
        when(llmClient.chatJson(anyString(), anyString())).thenReturn("""
                {"weeks":[{"weekIndex":1,"tasks":[{"kpId":9999,"title":"越界任务"}]}]}
                """);

        PlanDtos.PlanVo vo = planService.generate(USER_ID, request());

        assertEquals("RULE", vo.source());
        assertFalse(vo.weeks().isEmpty());
        assertTrue(vo.weeks().stream()
                .flatMap(week -> week.tasks().stream())
                .allMatch(task -> task.kpId() != null && task.kpId() <= 3),
                "越界的 kpId 不应被写进路径");

        ArgumentCaptor<AiLog> captor = ArgumentCaptor.forClass(AiLog.class);
        verify(aiLogMapper).insert(captor.capture());
        assertEquals("fallback", captor.getValue().getStatus());
    }

    @Test
    void generateRejectsUnknownCourseWith404() {
        when(courseMapper.selectById(anyLong())).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> planService.generate(USER_ID, request()));

        assertEquals(404, ex.getCode());
        verifyNoInteractions(llmClient);
    }
}
