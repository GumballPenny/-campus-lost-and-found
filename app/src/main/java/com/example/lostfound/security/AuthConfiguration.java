package com.example.lostfound.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import static java.nio.charset.StandardCharsets.UTF_8;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AuthConfiguration.JwtProperties.class)
public class AuthConfiguration {
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(InMemoryUserDetailsManager users, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    @Profile("dev")
    InMemoryUserDetailsManager devAccounts(PasswordEncoder encoder, @Value("${app.dev.password}") String password) {
        return users(encoder, password, password);
    }

    @Bean
    @Profile("prod")
    InMemoryUserDetailsManager productionAccounts(PasswordEncoder encoder,
            @Value("${CSS_FINDER_PASSWORD}") String finder,
            @Value("${CSS_CUSTODIAN_PASSWORD}") String custodian) {
        if (finder.isBlank() || custodian.isBlank() || finder.equals(custodian)) {
            throw new IllegalArgumentException("Production accounts require distinct passwords");
        }
        return users(encoder, finder, custodian);
    }

    private static InMemoryUserDetailsManager users(PasswordEncoder encoder, String finder, String custodian) {
        return new InMemoryUserDetailsManager(
                User.withUsername("finder").password(encoder.encode(finder)).roles("FINDER").build(),
                User.withUsername("custodian").password(encoder.encode(custodian)).roles("CUSTODIAN").build());
    }

    @Bean
    JwtEncoder jwtEncoder(JwtProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(properties.key()));
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties properties) {
        var decoder = NimbusJwtDecoder.withSecretKey(properties.key()).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        return decoder;
    }

    @ConfigurationProperties("app.jwt")
    public record JwtProperties(String secret, String issuer) {
        public JwtProperties {
            if (secret == null || secret.getBytes(UTF_8).length < 32) {
                throw new IllegalArgumentException("app.jwt.secret must contain at least 32 UTF-8 bytes");
            }
            if (issuer == null || issuer.isBlank()) {
                throw new IllegalArgumentException("JWT issuer is required");
            }
        }

        SecretKeySpec key() {
            return new SecretKeySpec(secret.getBytes(UTF_8), "HmacSHA256");
        }
    }
}
