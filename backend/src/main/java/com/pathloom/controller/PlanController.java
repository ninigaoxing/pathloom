package com.pathloom.controller;

import com.pathloom.common.Result;
import com.pathloom.common.UserContext;
import com.pathloom.dto.PlanDtos;
import com.pathloom.service.PlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "学习路径")
@RestController
@RequestMapping("/api/plans")
public class PlanController {

    private final PlanService planService;

    public PlanController(PlanService planService) {
        this.planService = planService;
    }

    @Operation(summary = "生成学习路径")
    @PostMapping("/generate")
    public Result<PlanDtos.PlanVo> generate(@Valid @RequestBody PlanDtos.GenerateReq req) {
        return Result.ok(planService.generate(UserContext.require(), req));
    }

    @Operation(summary = "当前生效的学习路径")
    @GetMapping("/active")
    public Result<PlanDtos.PlanVo> active() {
        return Result.ok(planService.active(UserContext.require()));
    }

    @Operation(summary = "任务打卡/取消打卡")
    @PostMapping("/tasks/{taskId}/toggle")
    public Result<PlanDtos.PlanVo> toggle(@PathVariable Long taskId) {
        return Result.ok(planService.toggleTask(UserContext.require(), taskId));
    }

    @Operation(summary = "调整任务强度")
    @PutMapping("/tasks/{taskId}")
    public Result<PlanDtos.PlanVo> adjust(@PathVariable Long taskId,
                                          @Valid @RequestBody PlanDtos.AdjustReq req) {
        return Result.ok(planService.adjustTask(UserContext.require(), taskId, req));
    }

    @Operation(summary = "调整任务顺序")
    @PostMapping("/tasks/{taskId}/move")
    public Result<PlanDtos.PlanVo> move(@PathVariable Long taskId,
                                        @RequestParam(defaultValue = "up") String direction) {
        return Result.ok(planService.moveTask(UserContext.require(), taskId, direction));
    }
}
