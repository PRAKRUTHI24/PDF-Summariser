package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity // Ensures Spring Security is enabled
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // 1. Disable CSRF protection, which is often required for POST requests
            //    without session-based forms (common in stateless APIs).
            .csrf(csrf -> csrf.disable()) 
            
            // 2. Configure authorization rules
            .authorizeHttpRequests(auth -> auth
                // CRITICAL FIX: Allow all requests to your API paths (no authentication required by Spring Security)
                .requestMatchers("/documents/**").permitAll() 
                
                // Secure all other paths if they exist
                .anyRequest().authenticated() 
            );
            
        return http.build();
    }
}