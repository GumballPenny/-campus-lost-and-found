package com.example.lostfound.client;

import com.example.lostfound.config.CorrelationFilter;
import org.slf4j.MDC;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(DownstreamProperties.class)
public class DownstreamConfiguration {
    @Bean
    DownstreamClient downstreamClient(RestClient.Builder builder, DownstreamProperties properties) {
        return createClient(builder, properties);
    }
    public static DownstreamClient createClient(RestClient.Builder builder, DownstreamProperties properties) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.timeout());
        factory.setReadTimeout(properties.timeout());
        var client = builder.baseUrl(properties.baseUrl().toString()).requestFactory(factory)
                .requestInterceptor((request, body, execution) -> {
                    String id = MDC.get(CorrelationFilter.MDC_KEY);
                    if (id != null) request.getHeaders().set(CorrelationFilter.HEADER, id);
                    return execution.execute(request, body);
                })
                .build();
        return new DownstreamClient(client);
    }
}
