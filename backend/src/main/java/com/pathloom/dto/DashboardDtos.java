package com.pathloom.dto;

import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record MetricVo(String key, String label, String value, String unit, String hint) {
    }

    public record RadarItem(String name, Integer mastery) {
    }

    public record DayItem(String date, String label, Integer minutes, boolean today) {
    }

    public record WeakItem(Long kpId, String name, String chapter, Integer mastery, Integer difficulty) {
    }

    public record TaskBrief(Long id, String title, Integer estMinutes, Long kpId, boolean done) {
    }

    public record DashboardVo(String greeting, Long courseId, String courseName,
                              Integer avgMastery, Integer weekMinutes, Integer streakDays,
                              Integer weakCount, Integer planProgress,
                              List<MetricVo> metrics, List<RadarItem> radar,
                              List<DayItem> week, List<WeakItem> weakPoints,
                              List<TaskBrief> todayTasks, boolean hasPlan) {
    }
}
