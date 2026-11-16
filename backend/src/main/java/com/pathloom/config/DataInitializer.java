package com.pathloom.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pathloom.entity.*;
import com.pathloom.llm.RulePlanner;
import com.pathloom.mapper.*;
import com.pathloom.service.MasteryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 首次启动的演示数据：demo / 123456，附带 3 周计划、若干已完成任务与错题，
 * 让登录后的看板、图谱、诊断都不是空壳。
 */
@Slf4j
@Component
public class DataInitializer implements ApplicationRunner {

    private static final String DEMO_USERNAME = "demo";
    private static final String DEMO_PASSWORD = "123456";

    private final UserMapper userMapper;
    private final CourseMapper courseMapper;
    private final KnowledgePointMapper kpMapper;
    private final LearningGoalMapper goalMapper;
    private final StudyPlanMapper planMapper;
    private final PlanTaskMapper taskMapper;
    private final WrongQuestionMapper wrongMapper;
    private final MasteryService masteryService;

    public DataInitializer(UserMapper userMapper, CourseMapper courseMapper,
                           KnowledgePointMapper kpMapper, LearningGoalMapper goalMapper,
                           StudyPlanMapper planMapper, PlanTaskMapper taskMapper,
                           WrongQuestionMapper wrongMapper, MasteryService masteryService) {
        this.userMapper = userMapper;
        this.courseMapper = courseMapper;
        this.kpMapper = kpMapper;
        this.goalMapper = goalMapper;
        this.planMapper = planMapper;
        this.taskMapper = taskMapper;
        this.wrongMapper = wrongMapper;
        this.masteryService = masteryService;
    }

    @Override
    public void run(ApplicationArguments args) {
        User demo = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, DEMO_USERNAME).last("limit 1"));
        if (demo == null) {
            demo = createDemoUser();
            log.info("已创建演示账号 {} / {}", DEMO_USERNAME, DEMO_PASSWORD);
        }
        if (planMapper.selectCount(new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getUserId, demo.getId())) == 0) {
            seedPlan(demo.getId());
        }
        if (wrongMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, demo.getId())) == 0) {
            seedWrongQuestion(demo.getId());
        }
    }

    private User createDemoUser() {
        User user = new User();
        user.setUsername(DEMO_USERNAME);
        user.setPassword(new BCryptPasswordEncoder().encode(DEMO_PASSWORD));
        user.setNickname("林知远");
        user.setMajor("软件工程");
        user.setTargetCourse("数据结构与算法");
        user.setWeeklyHours(6);
        user.setPreference("图示优先");
        user.setOnboarded(1);
        user.setCreatedAt(LocalDateTime.now());
        userMapper.insert(user);
        masteryService.seed(user.getId());
        return user;
    }

    private void seedPlan(Long userId) {
        Course course = courseMapper.selectOne(new LambdaQueryWrapper<Course>()
                .eq(Course::getCode, "DS").last("limit 1"));
        if (course == null) {
            return;
        }
        List<KnowledgePoint> points = kpMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getCourseId, course.getId())
                .orderByAsc(KnowledgePoint::getSortOrder));
        Map<Long, Integer> mastery = masteryService.mapOf(userId);

        LearningGoal goal = new LearningGoal();
        goal.setUserId(userId);
        goal.setCourseId(course.getId());
        goal.setGoalText("期末前拿下图算法与动态规划，能独立完成中等难度综合题");
        goal.setDeadline(LocalDate.now().plusWeeks(3));
        goal.setWeeklyHours(6);
        goal.setStatus("active");
        goal.setCreatedAt(LocalDateTime.now());
        goalMapper.insert(goal);

        List<RulePlanner.WeekSpec> weeks = RulePlanner.build(points, mastery, 3, 6);
        StudyPlan plan = new StudyPlan();
        plan.setGoalId(goal.getId());
        plan.setUserId(userId);
        plan.setSource("RULE");
        plan.setSummary("先补线性结构与树的遍历，再进入图算法与动态规划，每周 3 个任务、约 6 小时。");
        plan.setTotalWeeks(weeks.size());
        plan.setCreatedAt(LocalDateTime.now());
        planMapper.insert(plan);

        List<PlanTask> created = new ArrayList<>();
        for (RulePlanner.WeekSpec week : weeks) {
            int order = 0;
            for (RulePlanner.TaskSpec spec : week.tasks()) {
                PlanTask task = new PlanTask();
                task.setPlanId(plan.getId());
                task.setUserId(userId);
                task.setWeekIndex(week.weekIndex());
                task.setKpId(spec.kpId());
                task.setTitle(spec.title());
                task.setDetail(spec.detail());
                task.setEstMinutes(spec.estMinutes());
                task.setSortOrder(order++);
                task.setStatus("todo");
                taskMapper.insert(task);
                created.add(task);
            }
        }
        for (int i = 0; i < Math.min(5, created.size()); i++) {
            PlanTask task = created.get(i);
            task.setStatus("done");
            task.setDoneAt(LocalDateTime.now().minusDays(i));
            taskMapper.updateById(task);
        }
    }

    private void seedWrongQuestion(Long userId) {
        Course course = courseMapper.selectOne(new LambdaQueryWrapper<Course>()
                .eq(Course::getCode, "DS").last("limit 1"));
        if (course == null) {
            return;
        }
        List<KnowledgePoint> points = kpMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getCourseId, course.getId())
                .like(KnowledgePoint::getName, "动态规划")
                .last("limit 1"));
        WrongQuestion question = new WrongQuestion();
        question.setUserId(userId);
        question.setCourseId(course.getId());
        question.setStem("0-1 背包问题中，将二维状态压缩为一维时，内层循环为什么要倒序遍历容量？");
        question.setMyAnswer("因为正序遍历会让同一个物品被重复放入，得到的是完全背包的答案。");
        question.setCorrectAnswer("倒序保证每件物品只被使用一次，使用的是上一轮的状态。");
        question.setKpId(points.isEmpty() ? null : points.get(0).getId());
        question.setCause("概念方向对了，但没有把「状态来源」说清楚，属于推导环节不完整。");
        question.setSuggestion("用一张 dp 表格手推容量 0-5 的两轮更新，对比正序与倒序的结果差异。");
        question.setPractice("完成 2 道 0-1 背包变形题，并写出每一维的含义。");
        question.setMasteryDelta(-7);
        question.setCreatedAt(LocalDateTime.now().minusDays(1));
        wrongMapper.insert(question);
    }
}
