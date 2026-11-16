package com.pathloom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourseService {

    private final CourseMapper courseMapper;
    private final KnowledgePointMapper kpMapper;

    public CourseService(CourseMapper courseMapper, KnowledgePointMapper kpMapper) {
        this.courseMapper = courseMapper;
        this.kpMapper = kpMapper;
    }

    public List<Course> list() {
        return courseMapper.selectList(new LambdaQueryWrapper<Course>()
                .orderByAsc(Course::getSortOrder));
    }

    public List<KnowledgePoint> points(Long courseId) {
        return kpMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getCourseId, courseId)
                .orderByAsc(KnowledgePoint::getSortOrder));
    }
}
