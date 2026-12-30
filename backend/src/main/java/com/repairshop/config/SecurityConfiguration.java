package com.repairshop.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.repairshop.staff.api.StaffSessionResponse;
import com.repairshop.staff.domain.StaffRole;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import java.io.IOException;
import java.util.Map;

@Configuration
public class SecurityConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectMapper objectMapper,
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) throws Exception {
        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider(userDetailsService);
        authenticationProvider.setPasswordEncoder(passwordEncoder);

        http
                .authenticationProvider(authenticationProvider)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/api/health",
                                "/api/auth/csrf",
                                "/api/auth/login",
                                "/api/customer-portal/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html")
                        .permitAll()
                        .requestMatchers("/api/notifications/**").hasRole(StaffRole.OWNER.name())
                        .requestMatchers("/api/staff/**").hasRole(StaffRole.OWNER.name())
                        .requestMatchers(HttpMethod.GET, "/api/appointments/**")
                        .hasAnyRole(
                                StaffRole.OWNER.name(),
                                StaffRole.SERVICE_ADVISOR.name(),
                                StaffRole.TECHNICIAN.name())
                        .requestMatchers("/api/appointments/**")
                        .hasAnyRole(StaffRole.OWNER.name(), StaffRole.SERVICE_ADVISOR.name())
                        .requestMatchers(HttpMethod.GET, "/api/customers/**", "/api/vehicles/**")
                        .hasAnyRole(
                                StaffRole.OWNER.name(),
                                StaffRole.SERVICE_ADVISOR.name(),
                                StaffRole.TECHNICIAN.name())
                        .requestMatchers("/api/customers/**", "/api/vehicles/**")
                        .hasAnyRole(StaffRole.OWNER.name(), StaffRole.SERVICE_ADVISOR.name())
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/repair-jobs/*/estimates",
                                "/api/repair-jobs/*/estimates/**")
                        .hasAnyRole(StaffRole.OWNER.name(), StaffRole.SERVICE_ADVISOR.name())
                        .requestMatchers(
                                "/api/repair-jobs/*/estimates",
                                "/api/repair-jobs/*/estimates/**")
                        .hasAnyRole(
                                StaffRole.OWNER.name(),
                                StaffRole.SERVICE_ADVISOR.name(),
                                StaffRole.TECHNICIAN.name())
                        .requestMatchers(HttpMethod.POST, "/api/repair-jobs")
                        .hasAnyRole(StaffRole.OWNER.name(), StaffRole.SERVICE_ADVISOR.name())
                        .requestMatchers("/api/repair-jobs/**")
                        .hasAnyRole(
                                StaffRole.OWNER.name(),
                                StaffRole.SERVICE_ADVISOR.name(),
                                StaffRole.TECHNICIAN.name())
                        .anyRequest()
                        .authenticated())
                .formLogin(form -> form
                        .loginProcessingUrl("/api/auth/login")
                        .successHandler(loginSuccessHandler(objectMapper))
                        .failureHandler(loginFailureHandler(objectMapper))
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(logoutSuccessHandler())
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID"))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint(objectMapper))
                        .accessDeniedHandler(accessDeniedHandler(objectMapper)))
                .sessionManagement(session -> session
                        .sessionFixation(fixation -> fixation.changeSessionId()));

        return http.build();
    }

    private AuthenticationSuccessHandler loginSuccessHandler(ObjectMapper objectMapper) {
        return (request, response, authentication) -> {
            response.setStatus(HttpStatus.OK.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), toSession(authentication));
        };
    }

    private AuthenticationFailureHandler loginFailureHandler(ObjectMapper objectMapper) {
        return (request, response, exception) -> writeError(
                response, objectMapper, HttpStatus.UNAUTHORIZED, "Invalid username or password.");
    }

    private LogoutSuccessHandler logoutSuccessHandler() {
        return (request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value());
    }

    private AuthenticationEntryPoint authenticationEntryPoint(ObjectMapper objectMapper) {
        return (request, response, exception) -> writeError(
                response, objectMapper, HttpStatus.UNAUTHORIZED, "Authentication is required.");
    }

    private AccessDeniedHandler accessDeniedHandler(ObjectMapper objectMapper) {
        return (request, response, exception) -> writeError(
                response, objectMapper, HttpStatus.FORBIDDEN, "You do not have permission to perform this action.");
    }

    private void writeError(
            jakarta.servlet.http.HttpServletResponse response,
            ObjectMapper objectMapper,
            HttpStatus status,
            String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), Map.of("detail", detail));
    }

    private StaffSessionResponse toSession(Authentication authentication) {
        String role = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Authenticated staff user has no role."));
        return new StaffSessionResponse(authentication.getName(), StaffRole.valueOf(role));
    }
}
