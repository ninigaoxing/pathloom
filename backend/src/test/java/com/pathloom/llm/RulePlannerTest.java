package com.pathloom.llm;

import com.pathloom.entity.KnowledgePoint;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RulePlannerTest {

    private KnowledgePoint point(long id, String name, int difficulty, int minutes) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setId(id);
        kp.setName(name);
        kp.setChapter("章节");
        kp.setDifficulty(difficulty);
        kp.setEstMinutes(minutes);
        return kp;
    }

    @Test
    void ordersByMasteryThenDifficultyAndStopsWhenPointsRunOut() {
        List<KnowledgePoint> points = List.of(
                point(1L, "A", 1, 45),
                point(2L, "B", 4, 60),
                point(3L, "C", 2, 50));
        Map<Long, Integer> mastery = Map.of(1L, 90, 2L, 30, 3L, 50);

        List<RulePlanner.WeekSpec> weeks = RulePlanner.build(points, mastery, 2, 6);

        assertEquals(1, weeks.size());
        assertEquals(3, weeks.get(0).tasks().size());
        assertEquals(2L, weeks.get(0).tasks().get(0).kpId());
        assertEquals("攻克「B」", weeks.get(0).tasks().get(0).title());
        assertEquals("重点：B", weeks.get(0).theme());
    }

    @Test
    void spreadsTasksAcrossWeeks() {
        List<KnowledgePoint> points = List.of(
                point(1L, "A", 1, 45), point(2L, "B", 1, 45),
                point(3L, "C", 1, 45), point(4L, "D", 1, 45),
                point(5L, "E", 1, 45), point(6L, "F", 1, 45),
                point(7L, "G", 1, 45), point(8L, "H", 1, 45));

        List<RulePlanner.WeekSpec> weeks = RulePlanner.build(points, Map.of(), 2, 6);

        assertEquals(2, weeks.size());
        assertEquals(4, weeks.get(0).tasks().size());
        assertEquals(4, weeks.get(1).tasks().size());
    }

    @Test
    void returnsEmptyWhenNoPoints() {
        assertTrue(RulePlanner.build(List.of(), Map.of(), 3, 6).isEmpty());
    }
}
