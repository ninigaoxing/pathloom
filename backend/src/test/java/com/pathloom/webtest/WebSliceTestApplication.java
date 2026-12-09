package com.pathloom.webtest;

import com.pathloom.common.GlobalExceptionHandler;
import com.pathloom.common.JwtAuthFilter;
import com.pathloom.config.WebConfig;
import com.pathloom.controller.AuthController;
import com.pathloom.controller.CourseController;
import com.pathloom.controller.GraphController;
import com.pathloom.controller.PlanController;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Import;

/**
 * MVC 切片测试专用配置：不加载 @MapperScan / MyBatis，避免控制器测试依赖数据库。
 * 只注册控制器、统一异常处理、JWT 过滤器与 CORS 配置。
 */
@SpringBootConfiguration
@Import({
        AuthController.class,
        CourseController.class,
        GraphController.class,
        PlanController.class,
        GlobalExceptionHandler.class,
        JwtAuthFilter.class,
        WebConfig.class
})
public class WebSliceTestApplication {
}
