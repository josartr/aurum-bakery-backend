package com.tienda.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean("userAuthWebClient")
    public WebClient userAuthWebClient(
            WebClient.Builder builder,
            @Value("${services.user-auth-url}") String baseUrl
    ) {
        return builder.baseUrl(baseUrl).build();
    }

    @Bean("catalogWebClient")
    public WebClient catalogWebClient(
            WebClient.Builder builder,
            @Value("${services.catalog-url}") String baseUrl
    ) {
        return builder.baseUrl(baseUrl).build();
    }

    @Bean("contactWebClient")
    public WebClient contactWebClient(
            WebClient.Builder builder,
            @Value("${services.contact-url}") String baseUrl
    ) {
        return builder.baseUrl(baseUrl).build();
    }
}
