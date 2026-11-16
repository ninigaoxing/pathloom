package com.pathloom.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class PlanDtos {

    private PlanDtos() {
    }

    public record GenerateReq(
            @NotNull(message = "请选择课程") Long courseId,
            @NotBlank(message = "请填写学习目标") @Size(max = 200, message = "目标最长 200 字") String goal,
            LocalDate deadline,
            @Min(value = 1, message = "每周至少 1 小时") @Max(value = 40, message = "每周不超过 40 小时") Integer weeklyHours) {
    }

    public record AdjustReq(@Size(max = 40, message = "标题最长 40 字") String title,
                            @Min(value = 15, message = "最短 15 分钟")
                            @Max(value = 240, message = "最长 240 分钟") Integer estMinutes) {
    }

    public record TaskVo(Long id, Integer weekIndex, Long kpId, String kpName, String title,
                         String detail, Integer estMinutes, String status) {
    }

    public record WeekVo(Integer weekIndex, String theme, Integer minutes,
                         Integer doneCount, Integer totalCount, List<TaskVo> tasks) {
    }

    public record PlanVo(Long id, Long goalId, Long courseId, String courseName, String goal,
                         LocalDate deadline, Integer weeklyHours, String source, String summary,
                         Integer totalWeeks, Integer progress, Boolean usedAi, List<WeekVo> weeks) {
    }
}
