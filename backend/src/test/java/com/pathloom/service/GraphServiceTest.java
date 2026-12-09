package com.pathloom.service;

import com.pathloom.dto.GraphDtos;
import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.entity.KpRelation;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import com.pathloom.mapper.KpRelationMapper;
import com.pathloom.common.BizException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 图谱接口的核心：节点/边数量、平均掌握度、薄弱与优势计数都由掌握度表驱动。
 */
class GraphServiceTest {

    private CourseMapper courseMapper;
    private KnowledgePointMapper kpMapper;
    private KpRelationMapper relationMapper;
    private MasteryService masteryService;
    private GraphService graphService;

    @BeforeEach
    void setUp() {
        courseMapper = mock(CourseMapper.class);
        kpMapper = mock(KnowledgePointMapper.class);
        relationMapper = mock(KpRelationMapper.class);
        masteryService = mock(MasteryService.class);
        graphService = new GraphService(courseMapper, kpMapper, relationMapper, masteryService);
    }

    private KnowledgePoint point(long id, String name, int difficulty) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setId(id);
        kp.setCourseId(1L);
        kp.setCode("KP" + id);
        kp.setName(name);
        kp.setChapter("第" + id + "章");
        kp.setSummary(name + "摘要");
        kp.setDifficulty(difficulty);
        kp.setEstMinutes(45);
        kp.setSortOrder((int) id);
        return kp;
    }

    @Test
    void buildAggregatesNodesEdgesAndMasteryStats() {
        Course course = new Course();
        course.setId(1L);
        course.setCode("DS");
        course.setName("数据结构与算法");
        when(courseMapper.selectById(1L)).thenReturn(course);
        when(kpMapper.selectList(any())).thenReturn(List.of(
                point(1L, "数组与链表", 1), point(2L, "图算法", 4)));
        KpRelation relation = new KpRelation();
        relation.setCourseId(1L);
        relation.setSourceId(1L);
        relation.setTargetId(2L);
        relation.setRelationType("prerequisite");
        when(relationMapper.selectList(any())).thenReturn(List.of(relation));
        when(masteryService.mapOf(7L)).thenReturn(Map.of(1L, 80, 2L, 40));

        GraphDtos.GraphVo vo = graphService.build(7L, 1L);

        assertEquals(2, vo.nodes().size());
        assertEquals(1, vo.edges().size());
        assertEquals("prerequisite", vo.edges().get(0).type());
        assertEquals(2, vo.stats().total());
        assertEquals(60, vo.stats().avgMastery());
        assertEquals(1, vo.stats().weakCount());
        assertEquals(1, vo.stats().strongCount());
        assertEquals(80, vo.nodes().get(0).mastery());
        assertEquals(40, vo.nodes().get(1).mastery());
    }

    @Test
    void buildRejectsUnknownCourseWith404() {
        when(courseMapper.selectById(anyLong())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> graphService.build(7L, 99L));

        assertEquals(404, ex.getCode());
    }
}
