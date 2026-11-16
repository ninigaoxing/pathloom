package com.pathloom.controller;

import com.pathloom.common.Result;
import com.pathloom.common.UserContext;
import com.pathloom.dto.DiagnoseDtos;
import com.pathloom.service.DiagnoseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "错题诊断")
@RestController
@RequestMapping("/api/diagnose")
public class DiagnoseController {

    private final DiagnoseService diagnoseService;

    public DiagnoseController(DiagnoseService diagnoseService) {
        this.diagnoseService = diagnoseService;
    }

    @Operation(summary = "提交错题并诊断")
    @PostMapping
    public Result<DiagnoseDtos.DiagnoseVo> diagnose(
            @Valid @RequestBody DiagnoseDtos.DiagnoseReq req) {
        return Result.ok(diagnoseService.diagnose(UserContext.require(), req));
    }

    @Operation(summary = "诊断历史")
    @GetMapping("/history")
    public Result<List<DiagnoseDtos.DiagnoseVo>> history(
            @RequestParam(required = false) Long courseId) {
        return Result.ok(diagnoseService.history(UserContext.require(), courseId));
    }
}
