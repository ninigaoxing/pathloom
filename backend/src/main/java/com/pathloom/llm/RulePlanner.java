package com.pathloom.llm;

import com.pathloom.entity.KnowledgePoint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 规则兜底：按「掌握度低优先 + 难度递进」把知识点切片到每周，
 * 保证模型不可用时依然能生成一份可执行、可解释的计划。
 */
public final class RulePlanner {

    private RulePlanner() {
    }

    public record TaskSpec(Long kpId, String title, String detail, int estMinutes) {
    }

    public record WeekSpec(int weekIndex, String theme, List<TaskSpec> tasks) {
    }

    public static List<WeekSpec> build(List<KnowledgePoint> points, Map<Long, Integer> mastery,
                                       int weeks, int weeklyHours) {
        List<KnowledgePoint> ordered = new ArrayList<>(points);
        ordered.sort(Comparator
                .comparingInt((KnowledgePoint kp) -> mastery.getOrDefault(kp.getId(), 45))
                .thenComparingInt(KnowledgePoint::getDifficulty));

        int perWeekMinutes = Math.max(120, weeklyHours * 60);
        int perWeekTasks = Math.max(2, Math.min(4, perWeekMinutes / 90));
        List<WeekSpec> result = new ArrayList<>();
        int cursor = 0;
        for (int week = 1; week <= weeks; week++) {
            List<TaskSpec> tasks = new ArrayList<>();
            for (int i = 0; i < perWeekTasks && cursor < ordered.size(); i++) {
                KnowledgePoint kp = ordered.get(cursor++);
                int minutes = Math.max(30, Math.min(120, kp.getEstMinutes() == null ? 45 : kp.getEstMinutes()));
                tasks.add(new TaskSpec(kp.getId(),
                        "攻克「" + kp.getName() + "」",
                        "先读 " + kp.getChapter() + " 章节要点，再完成 3 道配套练习并口述一次核心结论。",
                        minutes));
            }
            if (tasks.isEmpty()) {
                break;
            }
            String theme = tasks.get(0).title().replace("攻克「", "").replace("」", "");
            result.add(new WeekSpec(week, "重点：" + theme, tasks));
        }
        return result;
    }
}
