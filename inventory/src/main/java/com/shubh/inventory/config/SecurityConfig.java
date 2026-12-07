package com.shubh.inventory.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   SecurityErrorHandler errorHandler) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // only ADMIN changes the catalogue and manages users
                .requestMatchers(HttpMethod.POST, "/products").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/products/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/products/*").hasRole("ADMIN")
                .requestMatchers("/users", "/users/**").hasRole("ADMIN")
                // ADMIN and STAFF move stock
                .requestMatchers(HttpMethod.POST, "/products/*/stock-in", "/products/*/stock-out")
                        .hasAnyRole("ADMIN", "STAFF")
                // any logged-in user may read products
                .requestMatchers(HttpMethod.GET, "/products", "/products/**").authenticated()
                // anything not listed above still needs a login
                .anyRequest().authenticated())
            .httpBasic(basic -> basic.authenticationEntryPoint(errorHandler))
            .exceptionHandling(ex -> ex
                    .authenticationEntryPoint(errorHandler)
                    .accessDeniedHandler(errorHandler));

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}