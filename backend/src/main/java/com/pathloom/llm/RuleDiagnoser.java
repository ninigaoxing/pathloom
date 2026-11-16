package com.pathloom.llm;

import com.pathloom.entity.KnowledgePoint;

import java.util.List;
import java.util.Map;

/**
 * 规则兜底诊断：以「题干关键词命中 > 掌握度最低」的顺序定位知识点，
 * 并按知识点特征生成可读的错因、建议与练习方向。
 */
public final class RuleDiagnoser {

    private RuleDiagnoser() {
    }

    public record Result(Long kpId, String cause, String suggestion, String practice) {
    }

    public static Result diagnose(List<KnowledgePoint> points, Map<Long, Integer> mastery,
                                  String stem, String myAnswer, String correctAnswer) {
        String text = ((stem == null ? "" : stem) + " " + (myAnswer == null ? "" : myAnswer)).toLowerCase();
        KnowledgePoint hit = points.stream()
                .filter(kp -> text.contains(kp.getName().toLowerCase()))
                .findFirst()
                .orElse(null);
        if (hit == null) {
            hit = points.stream()
                    .min((a, b) -> Integer.compare(mastery.getOrDefault(a.getId(), 45),
                            mastery.getOrDefault(b.getId(), 45)))
                    .orElse(null);
        }
        if (hit == null) {
            return new Result(null, "暂时无法定位具体知识点", "建议补全题干中的关键词后重新诊断。",
                    "先用 5 分钟复述本题涉及的章节框架。");
        }
        int level = mastery.getOrDefault(hit.getId(), 45);
        String cause = level < 50
                ? "「" + hit.getName() + "」的基础概念还不稳固，属于典型的底层缺口导致的失分。"
                : "「" + hit.getName() + "」概念基本掌握，但输出环节的边界条件或书写规范出现偏差。";
        String suggestion = "回到「" + hit.getChapter() + "」章节，用 10 分钟整理 " + hit.getName()
                + " 的判定条件与典型例题，再复述一次解题步骤。";
        String practice = "完成 2 道「" + hit.getName() + "」基础题 + 1 道变式题，重点核对与正确答案的差异点。";
        return new Result(hit.getId(), cause, suggestion, practice);
    }
}
