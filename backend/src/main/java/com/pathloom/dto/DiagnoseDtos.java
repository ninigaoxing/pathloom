package com.pathloom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class DiagnoseDtos {

    private DiagnoseDtos() {
    }

    public record DiagnoseReq(
            @NotNull(message = "请选择课程") Long courseId,
            @NotBlank(message = "请填写题干") @Size(max = 1000, message = "题干最长 1000 字") String stem,
            @Size(max = 500, message = "答案最长 500 字") String myAnswer,
            @Size(max = 500, message = "答案最长 500 字") String correctAnswer) {
    }

    public record DiagnoseVo(Long id, Long kpId, String kpName, String chapter, String cause,
                             String suggestion, String practice, Integer masteryBefore,
                             Integer masteryAfter, Integer delta, Boolean usedAi,
                             LocalDateTime createdAt) {
    }
}
