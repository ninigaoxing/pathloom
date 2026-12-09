package com.pathloom.webtest;

import com.pathloom.common.JwtUtil;
import com.pathloom.common.LoginRateLimiter;
import com.pathloom.dto.AuthDtos;
import com.pathloom.dto.GraphDtos;
import com.pathloom.dto.PlanDtos;
import com.pathloom.entity.Course;
import com.pathloom.service.AuthService;
import com.pathloom.service.CourseService;
import com.pathloom.service.GraphService;
import com.pathloom.service.PlanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 控制器层契约：统一响应体、参数校验、JWT 过滤器、异常映射。
 * 不启动数据库：Service 用 mock，MVC 切片只注册控制器与过滤器。
 */
@WebMvcTest
@ContextConfiguration(classes = WebSliceTestApplication.class)
class ApiControllerTest {

    private static final String TOKEN = "valid-token";
    private static final String BEARER = "Bearer " + TOKEN;

    @Autowired
    private MockMvc mvc;

    @MockBean
    private AuthService authService;
    @MockBean
    private CourseService courseService;
    @MockBean
    private GraphService graphService;
    @MockBean
    private PlanService planService;
    @MockBean
    private JwtUtil jwtUtil;
    @MockBean
    private LoginRateLimiter loginRateLimiter;

    private MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", BEARER);
    }

    private void authenticate() {
        when(jwtUtil.parseUserId(TOKEN)).thenReturn(7L);
    }

    @Test
    void loginReturnsToken() throws Exception {
        when(authService.login(any())).thenReturn(new AuthDtos.LoginResp("jwt-token",
                new AuthDtos.UserVo(7L, "demo", "林知远", "软件工程", "数据结构与算法", 6, "图示优先", true)));

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.user.nickname").value("林知远"));
    }

    @Test
    void loginRejectsBlankUsernameWith422() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(422));
    }

    @Test
    void loginReturns429WhenRateLimited() throws Exception {
        doThrow(new com.pathloom.common.BizException(429, "登录尝试过于频繁，请 5 分钟后再试"))
                .when(loginRateLimiter).check("demo");

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(429));
    }

    @Test
    void corsPreflightAllowsLocalFrontend() throws Exception {
        mvc.perform(options("/api/courses")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void protectedApiRejectsMissingTokenWith401() throws Exception {
        mvc.perform(get("/api/courses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("请先登录"));
    }

    @Test
    void protectedApiRejectsInvalidTokenWith401() throws Exception {
        when(jwtUtil.parseUserId("bad-token")).thenReturn(null);

        mvc.perform(get("/api/courses").header("Authorization", "Bearer bad-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("登录已过期，请重新登录"));
    }

    @Test
    void coursesReturnListWithValidToken() throws Exception {
        authenticate();
        Course course = new Course();
        course.setId(1L);
        course.setCode("DS");
        course.setName("数据结构与算法");
        when(courseService.list()).thenReturn(List.of(course));

        mvc.perform(withToken(get("/api/courses")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].code").value("DS"))
                .andExpect(jsonPath("$.data[0].name").value("数据结构与算法"));
    }

    @Test
    void graphReturnsNodesAndStats() throws Exception {
        authenticate();
        Course course = new Course();
        course.setId(1L);
        course.setName("数据结构与算法");
        GraphDtos.NodeVo node = new GraphDtos.NodeVo(1L, "DS01", "数组与线性表", "线性结构",
                "摘要", 1, 40, 80);
        when(graphService.build(7L, 1L)).thenReturn(new GraphDtos.GraphVo(course,
                List.of(node), List.of(), new GraphDtos.StatsVo(1, 80, 0, 1)));

        mvc.perform(withToken(get("/api/graph").param("courseId", "1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.nodes[0].mastery").value(80))
                .andExpect(jsonPath("$.data.stats.total").value(1));
    }

    @Test
    void generatePlanReturnsPlanWithSource() throws Exception {
        authenticate();
        PlanDtos.PlanVo plan = new PlanDtos.PlanVo(20L, 10L, 1L, "数据结构与算法",
                "learn graphs", LocalDate.now().plusDays(14), 6, "RULE",
                "按掌握度生成", 2, 0, false, List.of());
        when(planService.generate(eq(7L), any())).thenReturn(plan);

        mvc.perform(withToken(post("/api/plans/generate"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":1,\"goal\":\"learn graphs\",\"deadline\":\""
                                + LocalDate.now().plusDays(14) + "\",\"weeklyHours\":6}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.source").value("RULE"))
                .andExpect(jsonPath("$.data.totalWeeks").value(2));
    }

    @Test
    void generatePlanRejectsBlankGoalWith422() throws Exception {
        authenticate();

        mvc.perform(withToken(post("/api/plans/generate"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":1,\"goal\":\"  \",\"weeklyHours\":6}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(422));
    }
}
