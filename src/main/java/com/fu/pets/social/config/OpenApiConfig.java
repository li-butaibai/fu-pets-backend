package com.fu.pets.social.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("fu-pets-backend API")
                .version("0.0.1")
                .description("宠物社交平台后端 API（layer-first 分层架构）"));
    }
}
