package com.wipro.lab.openapi;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class OpenApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(OpenApiApplication.class, args);
    }

    @Bean
    public OpenAPI studentOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Student Management REST API")
                .version("1.0.0")
                .description("Wipro TalentNext Day-06 Lab: Springdoc OpenAPI & Swagger UI documentation for Student CRUD APIs.")
                .contact(new Contact().name("Wipro TalentNext Lab").email("support@wipro.edu")));
    }
}
