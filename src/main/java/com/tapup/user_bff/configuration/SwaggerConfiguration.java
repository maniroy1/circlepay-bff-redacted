package com.tapup.user_bff.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static io.swagger.v3.oas.models.security.SecurityScheme.Type.HTTP;

@Configuration
public class SwaggerConfiguration {

    @Value("${swagger.app-name}")
    private String appName;

    @Value("${swagger.app-description}")
    private String appDescription;

    @Value("${swagger.app-version}")
    private String appVersion;

    @Value("${swagger.app-license}")
    private String appLicense;

    @Value("${swagger.app-license-url}")
    private String appLicenseUrl;

    @Value("${swagger.contact-name}")
    private String contactName;

    @Value("${swagger.contact-url}")
    private String contactUrl;

    @Value("${swagger.contact-mail}")
    private String contactMail;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title(appName)
                        .version(appVersion)
                        .description(appDescription)
                        .contact(new Contact()
                                .name(contactName)
                                .url(contactUrl)
                                .email(contactMail))
                        .license(new License()
                                .name(appLicense)
                                .url(appLicenseUrl)))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .type(HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}