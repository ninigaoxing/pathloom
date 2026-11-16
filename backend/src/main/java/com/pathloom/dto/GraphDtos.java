package com.pathloom.dto;

import com.pathloom.entity.Course;

import java.util.List;

public final class GraphDtos {

    private GraphDtos() {
    }

    public record NodeVo(Long id, String code, String name, String chapter, String summary,
                         Integer difficulty, Integer estMinutes, Integer mastery) {
    }

    public record EdgeVo(Long source, Long target, String type) {
    }

    public record StatsVo(int total, int avgMastery, int weakCount, int strongCount) {
    }

    public record GraphVo(Course course, List<NodeVo> nodes, List<EdgeVo> edges, StatsVo stats) {
    }
}
