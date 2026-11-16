package com.pathloom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DashboardService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("MM/dd");

    private final UserMapper userMapper;
    private final CourseMapper courseMapper;
    private final KnowledgePointMapper kpMapper;
    private final PlanTaskMapper taskMapper;
    private final MasteryService masteryService;
    private final PlanService planService;

    public DashboardService(UserMapper userMapper, CourseMapper courseMapper,
                            KnowledgePointMapper kpMapper, PlanTaskMapper taskMapper,
                            MasteryService masteryService, PlanService planService) {
        this.userMapper = userMapper;
        this.courseMapper = courseMapper;
        this.kpMapper = kpMapper;
        this.taskMapper = taskMapper;
        this.masteryService = masteryService;
        this.planService = planService;
    }

    public DashboardDtos.DashboardVo build(Long userId, Long courseId) {
        User user = userMapper.selectById(userId);
        PlanDtos.PlanVo plan = planService.active(userId);
        Long effectiveCourse = courseId != null ? courseId
                : (plan != null ? plan.courseId() : firstCourseId());
        Course course = effectiveCourse == null ? null : courseMapper.selectById(effectiveCourse);
        List<KnowledgePoint> points = effectiveCourse == null ? List.of()
                : kpMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getCourseId, effectiveCourse)
                .orderByAsc(KnowledgePoint::getSortOrder));
        Map<Long, Integer> mastery = masteryService.mapOf(userId);

        int sum = 0;
        List<DashboardDtos.WeakItem> weak = new ArrayList<>();
        Map<String, int[]> chapterAgg = new LinkedHashMap<>();
        for (KnowledgePoint kp : points) {
            int value = mastery.getOrDefault(kp.getId(), MasteryService.DEFAULT_MASTERY);
            sum += value;
            int[] agg = chapterAgg.computeIfAbsent(kp.getChapter(), k -> new int[2]);
            agg[0] += value;
            agg[1] += 1;
            if (value < 50) {
                weak.add(new DashboardDtos.WeakItem(kp.getId(), kp.getName(), kp.getChapter(),
                        value, kp.getDifficulty()));
            }
        }
        weak.sort(Comparator.comparingInt(DashboardDtos.WeakItem::mastery));
        List<DashboardDtos.WeakItem> weakTop = weak.size() > 5 ? weak.subList(0, 5) : weak;
        int avg = points.isEmpty() ? 0 : sum / points.size();

        List<DashboardDtos.RadarItem> radar = chapterAgg.entrySet().stream()
                .map(e -> new DashboardDtos.RadarItem(e.getKey(), e.getValue()[0] / e.getValue()[1]))
                .toList();

        List<PlanTask> doneTasks = taskMapper.selectList(new LambdaQueryWrapper<PlanTask>()
                .eq(PlanTask::getUserId, userId)
                .eq(PlanTask::getStatus, "done"));
        int weekMinutes = doneTasks.stream()
                .filter(t -> t.getDoneAt() != null
                        && t.getDoneAt().isAfter(LocalDateTime.now().minusDays(7)))
                .mapToInt(t -> t.getEstMinutes() == null ? 0 : t.getEstMinutes())
                .sum();
        int streak = streakOf(doneTasks);

        List<DashboardDtos.TaskBrief> today = new ArrayList<>();
        if (plan != null) {
            plan.weeks().stream()
                    .flatMap(w -> w.tasks().stream())
                    .filter(t -> !"done".equals(t.status()))
                    .limit(4)
                    .forEach(t -> today.add(new DashboardDtos.TaskBrief(t.id(), t.title(),
                            t.estMinutes(), t.kpId(), false)));
        }

        List<DashboardDtos.DayItem> week = buildWeek(doneTasks);

        String greeting = greetingOf(user == null ? "同学" : user.getNickname());
        List<DashboardDtos.MetricVo> metrics = List.of(
                new DashboardDtos.MetricVo("mastery", "平均掌握度", String.valueOf(avg), "%",
                        avg >= 70 ? "整体稳中有升" : "仍有提升空间"),
                new DashboardDtos.MetricVo("minutes", "近 7 天学习", String.valueOf(weekMinutes), "分钟",
                        weekMinutes >= 120 ? "节奏不错" : "可以再稳一点"),
                new DashboardDtos.MetricVo("streak", "连续打卡", String.valueOf(streak), "天",
                        streak >= 3 ? "保持住" : "今天开个好头"),
                new DashboardDtos.MetricVo("weak", "薄弱知识点", String.valueOf(weak.size()), "个",
                        weak.isEmpty() ? "暂无短板" : "优先补最靠前的"));

        return new DashboardDtos.DashboardVo(greeting, effectiveCourse,
                course == null ? "暂未选择课程" : course.getName(), avg, weekMinutes, streak,
                weak.size(), plan == null ? 0 : plan.progress(), metrics, radar, week,
                weakTop, today, plan != null);
    }

    private List<DashboardDtos.DayItem> buildWeek(List<PlanTask> doneTasks) {
        Map<LocalDate, Integer> minutesByDay = new HashMap<>();
        for (PlanTask task : doneTasks) {
            if (task.getDoneAt() == null) {
                continue;
            }
            LocalDate day = task.getDoneAt().toLocalDate();
            minutesByDay.merge(day, task.getEstMinutes() == null ? 0 : task.getEstMinutes(), Integer::sum);
        }
        List<DashboardDtos.DayItem> week = new ArrayList<>(7);
        LocalDate today = LocalDate.now();
        String[] labels = {"一", "二", "三", "四", "五", "六", "日"};
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            week.add(new DashboardDtos.DayItem(day.format(DAY_FMT),
                    "周" + labels[day.getDayOfWeek().getValue() - 1],
                    minutesByDay.getOrDefault(day, 0), day.equals(today)));
        }
        return week;
    }

    private int streakOf(List<PlanTask> doneTasks) {
        Set<LocalDate> days = new HashSet<>();
        for (PlanTask task : doneTasks) {
            if (task.getDoneAt() != null) {
                days.add(task.getDoneAt().toLocalDate());
            }
        }
        LocalDate cursor = LocalDate.now();
        if (!days.contains(cursor)) {
            cursor = cursor.minusDays(1);
        }
        int streak = 0;
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private String greetingOf(String nickname) {
        int hour = LocalTime.now().getHour();
        String prefix = hour < 6 ? "夜深了" : hour < 11 ? "早上好" : hour < 14 ? "中午好"
                : hour < 18 ? "下午好" : "晚上好";
        return prefix + "，" + nickname;
    }

    private Long firstCourseId() {
        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                .orderByAsc(Course::getSortOrder).last("limit 1"));
        return courses.isEmpty() ? null : courses.get(0).getId();
    }
}
