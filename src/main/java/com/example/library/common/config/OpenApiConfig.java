package com.example.library.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

  @Bean
  OpenAPI libraryOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Library API")
                .version("v1")
                .description("Example REST API managing authors and their books."));
  }
}
