package com.pathloom.controller;

import com.pathloom.common.Result;
import com.pathloom.common.UserContext;
import com.pathloom.dto.DashboardDtos;
import com.pathloom.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "学习看板")
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(summary = "看板聚合数据")
    @GetMapping
    public Result<DashboardDtos.DashboardVo> dashboard(
            @RequestParam(required = false) Long courseId) {
        return Result.ok(dashboardService.build(UserContext.require(), courseId));
    }
}
