package com.pathloom.controller;

import com.pathloom.common.Result;
import com.pathloom.common.UserContext;
import com.pathloom.dto.GraphDtos;
import com.pathloom.service.GraphService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "知识图谱")
@RestController
@RequestMapping("/api/graph")
public class GraphController {

    private final GraphService graphService;

    public GraphController(GraphService graphService) {
        this.graphService = graphService;
    }

    @Operation(summary = "课程知识图谱（节点含掌握度）")
    @GetMapping
    public Result<GraphDtos.GraphVo> graph(@RequestParam Long courseId) {
        return Result.ok(graphService.build(UserContext.require(), courseId));
    }
}
