package com.istock.system.swagger;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenApiCustomizer hideLegacyCatalogAndUserPaths() {
        Set<String> legacyResources = Set.of("/manufacturer", "/supplier", "/user");
        return api -> api.getPaths().keySet().removeIf(path -> legacyResources.stream()
                .anyMatch(resource -> path.equals(resource) || path.startsWith(resource + "/")));
    }

    @Bean
    public OpenAPI iStockOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("I-Stock Manager API")
                        .version("v1")
                        .description("REST API for inventory management, authentication, and users.")
                        .contact(new Contact().name("I-Stock Manager")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
