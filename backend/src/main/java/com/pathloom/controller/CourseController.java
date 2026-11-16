package com.pathloom.controller;

import com.pathloom.common.Result;
import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "课程与知识点")
@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @Operation(summary = "课程列表")
    @GetMapping
    public Result<List<Course>> list() {
        return Result.ok(courseService.list());
    }

    @Operation(summary = "课程知识点")
    @GetMapping("/{courseId}/knowledge-points")
    public Result<List<KnowledgePoint>> points(@PathVariable Long courseId) {
        return Result.ok(courseService.points(courseId));
    }
}
