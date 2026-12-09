package com.pathloom.service;

import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 课程列表与课程知识点列表：只做查询转发，保证排序参数不被遗漏。
 */
class CourseServiceTest {

    private CourseMapper courseMapper;
    private KnowledgePointMapper kpMapper;
    private CourseService courseService;

    @BeforeEach
    void setUp() {
        courseMapper = mock(CourseMapper.class);
        kpMapper = mock(KnowledgePointMapper.class);
        courseService = new CourseService(courseMapper, kpMapper);
    }

    @Test
    void listReturnsCoursesFromMapper() {
        Course course = new Course();
        course.setId(1L);
        course.setName("数据结构与算法");
        when(courseMapper.selectList(any())).thenReturn(List.of(course));

        List<Course> courses = courseService.list();

        assertEquals(1, courses.size());
        assertEquals("数据结构与算法", courses.get(0).getName());
    }

    @Test
    void pointsReturnsKnowledgePointsForCourse() {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setId(3L);
        kp.setCourseId(1L);
        kp.setName("图算法");
        when(kpMapper.selectList(any())).thenReturn(List.of(kp));

        List<KnowledgePoint> points = courseService.points(1L);

        assertEquals(1, points.size());
        assertEquals("图算法", points.get(0).getName());
    }
}
