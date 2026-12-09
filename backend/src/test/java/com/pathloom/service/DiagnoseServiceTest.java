package com.pathloom.service;

import com.pathloom.common.BizException;
import com.pathloom.dto.DiagnoseDtos;
import com.pathloom.entity.AiLog;
import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.entity.WrongQuestion;
import com.pathloom.llm.LlmClient;
import com.pathloom.llm.LlmException;
import com.pathloom.mapper.AiLogMapper;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import com.pathloom.mapper.WrongQuestionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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
import static org.mockito.Mockito.when;

class DiagnoseServiceTest {

    private WrongQuestionMapper wrongMapper;
    private CourseMapper courseMapper;
    private KnowledgePointMapper kpMapper;
    private AiLogMapper aiLogMapper;
    private MasteryService masteryService;
    private LlmClient llmClient;
    private DiagnoseService diagnoseService;

    @BeforeEach
    void setUp() {
        wrongMapper = mock(WrongQuestionMapper.class);
        courseMapper = mock(CourseMapper.class);
        kpMapper = mock(KnowledgePointMapper.class);
        aiLogMapper = mock(AiLogMapper.class);
        masteryService = mock(MasteryService.class);
        llmClient = mock(LlmClient.class);
        diagnoseService = new DiagnoseService(wrongMapper, courseMapper, kpMapper,
                aiLogMapper, masteryService, llmClient);

        Course course = new Course();
        course.setId(1L);
        course.setName("数据结构与算法");
        when(courseMapper.selectById(1L)).thenReturn(course);
        when(kpMapper.selectList(any())).thenReturn(List.of(
                point(1L, "数组与线性表", "线性结构"),
                point(2L, "图算法", "图结构")));
        when(masteryService.mapOf(7L)).thenReturn(Map.of(1L, 60, 2L, 40));
        when(masteryService.get(7L, 2L)).thenReturn(40);
        when(masteryService.applyDelta(7L, 2L, -7)).thenReturn(33);
        doAnswer(inv -> {
            WrongQuestion question = inv.getArgument(0);
            question.setId(99L);
            return 1;
        }).when(wrongMapper).insert(any(WrongQuestion.class));
    }

    private KnowledgePoint point(long id, String name, String chapter) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setId(id);
        kp.setCourseId(1L);
        kp.setName(name);
        kp.setChapter(chapter);
        return kp;
    }

    private DiagnoseDtos.DiagnoseReq request() {
        return new DiagnoseDtos.DiagnoseReq(1L, "图算法最短路为什么不能处理负权边？",
                "应该有负权也可以吧", "Dijkstra 基于贪心，负权会破坏已确定的距离");
    }

    @Test
    void usesAiWhenModelReturnsValidKpId() {
        when(llmClient.available()).thenReturn(true);
        when(llmClient.chatJson(anyString(), anyString())).thenReturn("""
                {"kpId":2,"cause":"贪心前提被破坏","suggestion":"重看松弛条件","practice":"做 2 道负权题"}
                """);

        DiagnoseDtos.DiagnoseVo vo = diagnoseService.diagnose(7L, request());

        assertEquals(2L, vo.kpId());
        assertEquals("图算法", vo.kpName());
        assertTrue(vo.usedAi());
        assertEquals(40, vo.masteryBefore());
        assertEquals(33, vo.masteryAfter());
        assertEquals(-7, vo.delta());

        ArgumentCaptor<AiLog> log = ArgumentCaptor.forClass(AiLog.class);
        verify(aiLogMapper).insert(log.capture());
        assertEquals("diagnose", log.getValue().getScene());
        assertEquals("success", log.getValue().getStatus());

        ArgumentCaptor<WrongQuestion> question = ArgumentCaptor.forClass(WrongQuestion.class);
        verify(wrongMapper).insert(question.capture());
        assertEquals(2L, question.getValue().getKpId());
        assertEquals(-7, question.getValue().getMasteryDelta());
        assertEquals(99L, vo.id());
    }

    @Test
    void fallsBackToRuleWhenKpIdOutOfRange() {
        when(llmClient.available()).thenReturn(true);
        when(llmClient.chatJson(anyString(), anyString())).thenReturn("""
                {"kpId":999,"cause":"x","suggestion":"y","practice":"z"}
                """);

        DiagnoseDtos.DiagnoseVo vo = diagnoseService.diagnose(7L, request());

        assertFalse(vo.usedAi());
        assertEquals(2L, vo.kpId());
        ArgumentCaptor<AiLog> log = ArgumentCaptor.forClass(AiLog.class);
        verify(aiLogMapper).insert(log.capture());
        assertEquals("fallback", log.getValue().getStatus());
    }

    @Test
    void fallsBackToRuleWhenModelThrows() {
        when(llmClient.available()).thenReturn(true);
        when(llmClient.chatJson(anyString(), anyString())).thenThrow(new LlmException("模拟超时"));

        DiagnoseDtos.DiagnoseVo vo = diagnoseService.diagnose(7L, request());

        assertFalse(vo.usedAi());
        assertEquals(2L, vo.kpId());
        ArgumentCaptor<AiLog> log = ArgumentCaptor.forClass(AiLog.class);
        verify(aiLogMapper).insert(log.capture());
        assertEquals("error", log.getValue().getStatus());
    }

    @Test
    void rejectsUnknownCourseWith404() {
        when(courseMapper.selectById(anyLong())).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> diagnoseService.diagnose(7L, request()));

        assertEquals(404, ex.getCode());
    }

    @Test
    void historyResolvesKnowledgePointNames() {
        WrongQuestion row = new WrongQuestion();
        row.setId(5L);
        row.setKpId(2L);
        row.setCause("c");
        row.setSuggestion("s");
        row.setPractice("p");
        row.setMasteryDelta(-7);
        row.setCreatedAt(LocalDateTime.now());
        when(wrongMapper.selectList(any())).thenReturn(List.of(row));

        List<DiagnoseDtos.DiagnoseVo> history = diagnoseService.history(7L, 1L);

        assertEquals(1, history.size());
        assertEquals("图算法", history.get(0).kpName());
        assertEquals(-7, history.get(0).delta());
    }
}
