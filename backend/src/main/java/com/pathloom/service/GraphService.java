package com.pathloom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pathloom.common.BizException;
import com.pathloom.dto.GraphDtos;
import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.entity.KpRelation;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KpRelationMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class GraphService {

    private final CourseMapper courseMapper;
    private final KnowledgePointMapper kpMapper;
    private final KpRelationMapper relationMapper;
    private final MasteryService masteryService;

    public GraphService(CourseMapper courseMapper, KnowledgePointMapper kpMapper,
                        KpRelationMapper relationMapper, MasteryService masteryService) {
        this.courseMapper = courseMapper;
        this.kpMapper = kpMapper;
        this.relationMapper = relationMapper;
        this.masteryService = masteryService;
    }

    public GraphDtos.GraphVo build(Long userId, Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw BizException.notFound("课程不存在");
        }
        List<KnowledgePoint> points = kpMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getCourseId, courseId)
                .orderByAsc(KnowledgePoint::getSortOrder));
        List<KpRelation> relations = relationMapper.selectList(new LambdaQueryWrapper<KpRelation>()
                .eq(KpRelation::getCourseId, courseId));
        Map<Long, Integer> mastery = masteryService.mapOf(userId);

        List<GraphDtos.NodeVo> nodes = new ArrayList<>(points.size());
        int sum = 0;
        int weak = 0;
        int strong = 0;
        for (KnowledgePoint kp : points) {
            int value = mastery.getOrDefault(kp.getId(), MasteryService.DEFAULT_MASTERY);
            sum += value;
            if (value < 50) {
                weak++;
            }
            if (value >= 75) {
                strong++;
            }
            nodes.add(new GraphDtos.NodeVo(kp.getId(), kp.getCode(), kp.getName(), kp.getChapter(),
                    kp.getSummary(), kp.getDifficulty(), kp.getEstMinutes(), value));
        }
        List<GraphDtos.EdgeVo> edges = relations.stream()
                .map(r -> new GraphDtos.EdgeVo(r.getSourceId(), r.getTargetId(), r.getRelationType()))
                .toList();
        int avg = nodes.isEmpty() ? 0 : sum / nodes.size();
        return new GraphDtos.GraphVo(course, nodes, edges,
                new GraphDtos.StatsVo(nodes.size(), avg, weak, strong));
    }
}
