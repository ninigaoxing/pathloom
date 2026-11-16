package com.pathloom.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI pathloomOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("知径 Pathloom API")
                .version("1.0.0")
                .description("课程知识图谱 / AI 学习路径 / 错题诊断 接口文档"));
    }
}
