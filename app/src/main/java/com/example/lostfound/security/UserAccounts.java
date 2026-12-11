package com.example.lostfound.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
public class UserAccounts {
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
    private static InMemoryUserDetailsManager users(PasswordEncoder encoder, String finder, String custodian) {
        return new InMemoryUserDetailsManager(
                User.withUsername("finder").password(encoder.encode(finder)).roles("FINDER").build(),
                User.withUsername("custodian").password(encoder.encode(custodian)).roles("CUSTODIAN").build());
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
}
