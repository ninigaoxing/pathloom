package com.pathloom.service;

import com.pathloom.dto.DashboardDtos;
import com.pathloom.dto.PlanDtos;
import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.entity.PlanTask;
import com.pathloom.entity.User;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import com.pathloom.mapper.PlanTaskMapper;
import com.pathloom.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardServiceTest {

    private UserMapper userMapper;
    private CourseMapper courseMapper;
    private PlanService planService;
    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        courseMapper = mock(CourseMapper.class);
        KnowledgePointMapper kpMapper = mock(KnowledgePointMapper.class);
        PlanTaskMapper taskMapper = mock(PlanTaskMapper.class);
        MasteryService masteryService = mock(MasteryService.class);
        planService = mock(PlanService.class);
        dashboardService = new DashboardService(userMapper, courseMapper, kpMapper, taskMapper,
                masteryService, planService);

        User user = new User();
        user.setId(7L);
        user.setNickname("林知远");
        when(userMapper.selectById(7L)).thenReturn(user);

        Course course = new Course();
        course.setId(1L);
        course.setName("数据结构与算法");
        when(courseMapper.selectById(1L)).thenReturn(course);

        when(kpMapper.selectList(any())).thenReturn(List.of(
                point(1L, "数组与线性表", "线性结构", 1),
                point(2L, "图算法", "图结构", 4),
                point(3L, "递归", "线性结构", 2)));
        when(masteryService.mapOf(7L)).thenReturn(Map.of(1L, 80, 2L, 40, 3L, 60));

        PlanTask today = task(1L, 30, LocalDateTime.now());
        PlanTask yesterday = task(2L, 45, LocalDateTime.now().minusDays(1));
        PlanTask old = task(3L, 60, LocalDateTime.now().minusDays(10));
        when(taskMapper.selectList(any())).thenReturn(List.of(today, yesterday, old));
    }

    private KnowledgePoint point(long id, String name, String chapter, int difficulty) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setId(id);
        kp.setCourseId(1L);
        kp.setName(name);
        kp.setChapter(chapter);
        kp.setDifficulty(difficulty);
        return kp;
    }

    private PlanTask task(long id, int minutes, LocalDateTime doneAt) {
        PlanTask task = new PlanTask();
        task.setId(id);
        task.setEstMinutes(minutes);
        task.setDoneAt(doneAt);
        return task;
    }

    @Test
    void aggregatesMasteryStreakAndWeakPoints() {
        when(planService.active(7L)).thenReturn(null);

        DashboardDtos.DashboardVo vo = dashboardService.build(7L, 1L);

        assertEquals(60, vo.avgMastery());
        assertEquals(75, vo.weekMinutes());
        assertEquals(2, vo.streakDays());
        assertEquals(1, vo.weakCount());
        assertEquals(0, vo.planProgress());
        assertFalse(vo.hasPlan());
        assertEquals(4, vo.metrics().size());
        assertEquals(2, vo.radar().size());
        assertEquals(7, vo.week().size());
        assertEquals(2L, vo.weakPoints().get(0).kpId());
        assertTrue(vo.greeting().endsWith("，林知远"));
        assertTrue(vo.todayTasks().isEmpty());
    }

    @Test
    void usesActivePlanForCourseAndTodayTasks() {
        PlanDtos.PlanVo plan = new PlanDtos.PlanVo(20L, 10L, 1L, "数据结构与算法",
                "两周补齐图算法", LocalDate.now().plusDays(14), 6, "RULE", "摘要", 2, 41, false,
                List.of(new PlanDtos.WeekVo(1, "图结构", 45, 0, 1,
                        List.of(new PlanDtos.TaskVo(11L, 1, 2L, "图算法", "复习图算法",
                                "复习图算法并完成 2 道题", 45, "todo")))));
        when(planService.active(7L)).thenReturn(plan);

        DashboardDtos.DashboardVo vo = dashboardService.build(7L, null);

        assertEquals(1L, vo.courseId());
        assertTrue(vo.hasPlan());
        assertEquals(41, vo.planProgress());
        assertEquals(1, vo.todayTasks().size());
        assertEquals("复习图算法", vo.todayTasks().get(0).title());
    }

    @Test
    void fallsBackToFirstCourseWhenNoPlan() {
        when(planService.active(7L)).thenReturn(null);
        when(courseMapper.selectList(any())).thenReturn(List.of(course()));

        DashboardDtos.DashboardVo vo = dashboardService.build(7L, null);

        assertEquals(1L, vo.courseId());
        assertEquals("数据结构与算法", vo.courseName());
    }

    @Test
    void handlesMissingUserWithGenericGreeting() {
        when(userMapper.selectById(7L)).thenReturn(null);
        when(planService.active(7L)).thenReturn(null);

        DashboardDtos.DashboardVo vo = dashboardService.build(7L, 1L);

        assertTrue(vo.greeting().contains("同学"));
    }

    private Course course() {
        Course course = new Course();
        course.setId(1L);
        course.setName("数据结构与算法");
        return course;
    }
}
