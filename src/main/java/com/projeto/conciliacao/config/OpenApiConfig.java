package com.projeto.conciliacao.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI conciliacaoOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("API de Conciliação Financeira")
                .description("Recebe transações, audita regras de negócio via Stored Procedure e registra inconsistências.")
                .version("1.0.0"));
    }
}