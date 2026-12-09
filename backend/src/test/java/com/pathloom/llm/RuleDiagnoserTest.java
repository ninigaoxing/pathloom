package com.pathloom.llm;

import com.pathloom.entity.KnowledgePoint;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleDiagnoserTest {

    private KnowledgePoint point(long id, String name) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setId(id);
        kp.setName(name);
        kp.setChapter("图结构");
        return kp;
    }

    private final List<KnowledgePoint> points = List.of(point(1L, "数组"), point(2L, "图算法"));

    @Test
    void matchesKeywordBeforeMastery() {
        RuleDiagnoser.Result result = RuleDiagnoser.diagnose(points,
                Map.of(1L, 80, 2L, 90), "图算法的最短路", "", "");

        assertEquals(2L, result.kpId());
        assertTrue(result.cause().contains("边界条件"));
    }

    @Test
    void fallsBackToLowestMastery() {
        RuleDiagnoser.Result result = RuleDiagnoser.diagnose(points,
                Map.of(1L, 80, 2L, 40), "没有命中关键词", "", "");

        assertEquals(2L, result.kpId());
        assertTrue(result.cause().contains("基础概念"));
    }

    @Test
    void handlesEmptyPoints() {
        RuleDiagnoser.Result result = RuleDiagnoser.diagnose(List.of(), Map.of(), "题干", "", "");

        assertNull(result.kpId());
        assertTrue(result.cause().contains("无法定位"));
    }
}
