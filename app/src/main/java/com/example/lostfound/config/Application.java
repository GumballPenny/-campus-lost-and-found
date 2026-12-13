package com.example.lostfound.config;

import com.example.lostfound.client.DownstreamProperties;
import com.example.lostfound.domain.LostItem.CompositeLostItemRule;
import com.example.lostfound.domain.LostItem.LostItemRule;
import com.example.lostfound.domain.LostItem.ReturnedItemIsFinalRule;
import com.example.lostfound.domain.LostItem.TransitionRule;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@SpringBootApplication(scanBasePackages = "com.example.lostfound")
@EntityScan("com.example.lostfound.persistence")
@EnableConfigurationProperties(DownstreamProperties.class)
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Bean
    LostItemRule lostItemRules() {
        return new CompositeLostItemRule(List.of(
                new ReturnedItemIsFinalRule(),
                new TransitionRule()
        ));
    }

    @Bean
    OpenAPI campusApi() {
        var bearer = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT");
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearer", bearer))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }

}
