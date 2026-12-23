package com.e_commerce.rest.security;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtUtilFilter jwtUtilFilter;
    private final CustomUserDetailService customUserDetailService;

    public SecurityConfig(JwtUtilFilter jwtUtilFilter, CustomUserDetailService customUserDetailService) {
        this.jwtUtilFilter = jwtUtilFilter;
        this.customUserDetailService = customUserDetailService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception{
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(
                        auth -> auth.requestMatchers("/api/auth/**"
                                , "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error", "/actuator/health").permitAll()
                                        .requestMatchers(HttpMethod.POST, "/api/product/**").hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.PUT, "/api/product/**").hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.DELETE, "/api/product/**").hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.POST, "/api/categories/**").hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.PUT, "/api/categories/**").hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.DELETE, "/api/categories/**").hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.PUT, "/api/orders/**").hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.GET, "/api/orders").hasRole("ADMIN")
                                .anyRequest().authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(jwtUtilFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

}
