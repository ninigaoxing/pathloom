package com.pathloom.config;

import com.pathloom.entity.Course;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.entity.PlanTask;
import com.pathloom.entity.StudyPlan;
import com.pathloom.entity.User;
import com.pathloom.entity.WrongQuestion;
import com.pathloom.mapper.CourseMapper;
import com.pathloom.mapper.KnowledgePointMapper;
import com.pathloom.mapper.LearningGoalMapper;
import com.pathloom.mapper.PlanTaskMapper;
import com.pathloom.mapper.StudyPlanMapper;
import com.pathloom.mapper.UserMapper;
import com.pathloom.mapper.WrongQuestionMapper;
import com.pathloom.service.MasteryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataInitializerTest {

    private UserMapper userMapper;
    private CourseMapper courseMapper;
    private KnowledgePointMapper kpMapper;
    private LearningGoalMapper goalMapper;
    private StudyPlanMapper planMapper;
    private PlanTaskMapper taskMapper;
    private WrongQuestionMapper wrongMapper;
    private MasteryService masteryService;
    private DataInitializer initializer;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        courseMapper = mock(CourseMapper.class);
        kpMapper = mock(KnowledgePointMapper.class);
        goalMapper = mock(LearningGoalMapper.class);
        planMapper = mock(StudyPlanMapper.class);
        taskMapper = mock(PlanTaskMapper.class);
        wrongMapper = mock(WrongQuestionMapper.class);
        masteryService = mock(MasteryService.class);
        initializer = new DataInitializer(userMapper, courseMapper, kpMapper, goalMapper,
                planMapper, taskMapper, wrongMapper, masteryService);

        Course course = new Course();
        course.setId(1L);
        course.setCode("DS");
        course.setName("数据结构与算法");
        when(courseMapper.selectOne(any())).thenReturn(course);
        when(kpMapper.selectList(any())).thenReturn(List.of(point(1L, "数组与线性表"), point(2L, "图算法")));
        when(masteryService.mapOf(7L)).thenReturn(Map.of(1L, 80, 2L, 40));
        when(planMapper.selectCount(any())).thenReturn(0L);
        when(wrongMapper.selectCount(any())).thenReturn(0L);
    }

    private KnowledgePoint point(long id, String name) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setId(id);
        kp.setCourseId(1L);
        kp.setName(name);
        kp.setChapter("章节");
        kp.setEstMinutes(45);
        kp.setDifficulty(2);
        return kp;
    }

    @Test
    void createsDemoUserAndSeedsPlanAndWrongQuestion() {
        when(userMapper.selectOne(any())).thenReturn(null);
        doAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId(7L);
            return 1;
        }).when(userMapper).insert(any(User.class));
        doAnswer(inv -> {
            inv.getArgument(0, com.pathloom.entity.LearningGoal.class).setId(10L);
            return 1;
        }).when(goalMapper).insert(any(com.pathloom.entity.LearningGoal.class));
        doAnswer(inv -> {
            StudyPlan plan = inv.getArgument(0);
            plan.setId(20L);
            return 1;
        }).when(planMapper).insert(any(StudyPlan.class));
        AtomicLong taskIds = new AtomicLong(100);
        doAnswer(inv -> {
            PlanTask task = inv.getArgument(0);
            task.setId(taskIds.incrementAndGet());
            return 1;
        }).when(taskMapper).insert(any(PlanTask.class));

        initializer.run(null);

        verify(masteryService).seed(7L);
        ArgumentCaptor<User> user = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(user.capture());
        assertEquals("demo", user.getValue().getUsername());
        assertTrue(new BCryptPasswordEncoder().matches("123456", user.getValue().getPassword()));

        ArgumentCaptor<StudyPlan> plan = ArgumentCaptor.forClass(StudyPlan.class);
        verify(planMapper).insert(plan.capture());
        assertEquals("RULE", plan.getValue().getSource());
        assertEquals(10L, plan.getValue().getGoalId());
        assertTrue(plan.getValue().getTotalWeeks() >= 1);

        verify(goalMapper).insert(any(com.pathloom.entity.LearningGoal.class));
        verify(taskMapper, times(2)).insert(any(PlanTask.class));
        verify(taskMapper, times(2)).updateById(any(PlanTask.class));

        ArgumentCaptor<WrongQuestion> question = ArgumentCaptor.forClass(WrongQuestion.class);
        verify(wrongMapper).insert(question.capture());
        assertEquals(1L, question.getValue().getKpId());
        assertEquals(-7, question.getValue().getMasteryDelta());
    }

    @Test
    void skipsSeedingWhenDemoUserAndDataExist() {
        User demo = new User();
        demo.setId(7L);
        demo.setUsername("demo");
        when(userMapper.selectOne(any())).thenReturn(demo);
        when(planMapper.selectCount(any())).thenReturn(1L);
        when(wrongMapper.selectCount(any())).thenReturn(1L);

        initializer.run(null);

        verify(userMapper, never()).insert(any(User.class));
        verify(masteryService, never()).seed(any());
        verify(goalMapper, never()).insert(any(com.pathloom.entity.LearningGoal.class));
        verify(planMapper, never()).insert(any(StudyPlan.class));
        verify(taskMapper, never()).insert(any(PlanTask.class));
        verify(wrongMapper, never()).insert(any(WrongQuestion.class));
    }
}
