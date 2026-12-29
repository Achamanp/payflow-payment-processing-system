package com.payflow.config;

@org.springframework.context.annotation.Configuration
@io.swagger.v3.oas.annotations.security.SecurityScheme(
    name = "bearer",
    type = io.swagger.v3.oas.annotations.enums.SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT")
@io.swagger.v3.oas.annotations.OpenAPIDefinition(
    info =
        @io.swagger.v3.oas.annotations.info.Info(
            title = "PayFlow · Bank simulation",
            version = "v1"),
    security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearer"))
public class OpenApiConfig {}
