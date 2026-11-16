package com.pathloom.llm;

import com.pathloom.entity.KnowledgePoint;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class PromptTemplates {

    private PromptTemplates() {
    }

    public static final String PLAN_SYSTEM = """
            你是「知径 Pathloom」的学习规划师，服务对象是中国高校本科生。
            你必须只输出 JSON，不要任何解释文字、不要 Markdown 代码块。
            输出结构：
            {"summary":"80 字以内的路径说明","weeks":[{"weekIndex":1,"theme":"本周主题","tasks":[
            {"kpId":12,"title":"任务标题(<=20字)","detail":"具体做什么(<=60字)","estMinutes":45}]}]}
            约束：weekIndex 从 1 连续递增；每周任务 2-4 个；estMinutes 取 30-120；
            任务必须围绕给定知识点，kpId 只能从给定列表中选择，不得编造；先补基础，再上难度。
            """;

    public static final String DIAGNOSE_SYSTEM = """
            你是「知径 Pathloom」的错题诊断老师。
            你必须只输出 JSON，不要任何解释文字、不要 Markdown 代码块。
            输出结构：{"kpId":12,"cause":"错因分析(<=60字)","suggestion":"改进建议(<=80字)","practice":"推荐练习(<=80字)"}
            约束：kpId 必须从给定知识点列表中选择最贴近的一个，不得编造。
            """;

    public static String planUserPrompt(String courseName, String goal, int weeks, int weeklyHours,
                                        List<KnowledgePoint> points, Map<Long, Integer> mastery) {
        String kpLines = points.stream()
                .limit(60)
                .map(kp -> "- kpId=%d 名称=%s 章节=%s 难度=%d 当前掌握度=%d"
                        .formatted(kp.getId(), kp.getName(), kp.getChapter(),
                                kp.getDifficulty(), mastery.getOrDefault(kp.getId(), 45)))
                .collect(Collectors.joining("\n"));
        return """
                课程：%s
                学习目标：%s
                可用周期：%d 周，每周可投入 %d 小时
                知识点清单（含用户当前掌握度，0-100）：
                %s
                请把目标拆成每周可执行的任务，优先安排掌握度低且被依赖的基础知识点。
                """.formatted(courseName, JsonExtractor.trim(goal, 200), weeks, weeklyHours, kpLines);
    }

    public static String diagnoseUserPrompt(String courseName, String stem, String myAnswer,
                                            String correctAnswer, List<KnowledgePoint> points) {
        String kpLines = points.stream()
                .limit(60)
                .map(kp -> "- kpId=%d 名称=%s 章节=%s".formatted(kp.getId(), kp.getName(), kp.getChapter()))
                .collect(Collectors.joining("\n"));
        return """
                课程：%s
                题目：%s
                我的答案：%s
                正确答案：%s
                可选知识点：
                %s
                请判断这道题主要考查哪个知识点，并给出错因、建议与练习题方向。
                """.formatted(courseName,
                JsonExtractor.trim(stem, 800),
                JsonExtractor.trim(myAnswer, 300),
                JsonExtractor.trim(correctAnswer, 300),
                kpLines);
    }
}
