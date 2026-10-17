package com.RentFlow.config;

import java.time.LocalDateTime;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.RentFlow.response.ErrorResponse;
import com.RentFlow.security.jwt.JwtAuthenticationFilter;
import com.RentFlow.service.Impl.CustomUserDetailsService;
import com.fasterxml.jackson.databind.ObjectMapper;

@SuppressWarnings("deprecation")
@Configuration
@EnableWebSecurity
public class SecurityConfig
        extends WebSecurityConfigurerAdapter {

    private final CustomUserDetailsService userDetailsService;

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    private final ObjectMapper objectMapper;

    public SecurityConfig(
            CustomUserDetailsService userDetailsService,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            ObjectMapper objectMapper) {

        this.userDetailsService =
                userDetailsService;

        this.jwtAuthenticationFilter =
                jwtAuthenticationFilter;

        this.objectMapper =
                objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    @Override
    protected void configure(
            AuthenticationManagerBuilder auth)
            throws Exception {

        auth
                .userDetailsService(
                        userDetailsService)
                .passwordEncoder(
                        passwordEncoder());
    }

    @Override
    protected void configure(
            HttpSecurity http)
            throws Exception {

        http
                .cors()
                .and()
                .csrf()
                .disable()

                .sessionManagement()
                .sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS)

                .and()

                .exceptionHandling()
                .authenticationEntryPoint(
                        authenticationEntryPoint())
                .accessDeniedHandler(
                        accessDeniedHandler())

                .and()

                .authorizeRequests()

                // =============================================
                // PUBLIC AUTHENTICATION
                // =============================================

                .antMatchers(
                        "/api/auth/login",
                        "/api/auth/register")
                .permitAll()

                // =============================================
                // AUTHENTICATED USER
                // =============================================

                .antMatchers(
                        "/api/auth/change-password",
                        "/api/profile/**")
                .authenticated()

                // =============================================
                // SUPER ADMIN
                // =============================================

                .antMatchers("/api/admin/**")
                .hasRole("SUPER_ADMIN")
                
                // Unit-claim review is a platform-level operation.
                .antMatchers("/api/unit-claims/admin/**")
                .hasRole("SUPER_ADMIN")

                // =============================================
                // ORGANIZATION USER MANAGEMENT
                // =============================================

                .antMatchers(
                        "/api/organization/users/**")
                .hasRole("OWNER")

                // =============================================
                // DASHBOARD
                // =============================================

                .antMatchers(
                        "/api/dashboard/owner")
                .hasAnyRole(
                        "OWNER",
                        "MANAGER")

                .antMatchers(
                        "/api/dashboard/tenant")
                .hasRole("TENANT")

                // =============================================
                // PROPERTY
                // =============================================

                .antMatchers(
                        "/api/properties/**")
                .hasAnyRole(
                        "OWNER",
                        "MANAGER")

                // =============================================
                // TENANT
                // =============================================

                .antMatchers(
                        "/api/tenants/me/**")
                .hasRole("TENANT")

                .antMatchers(
                        "/api/tenants/**")
                .hasAnyRole(
                        "OWNER",
                        "MANAGER")

                // =============================================
                // LEASE
                // =============================================

                .antMatchers(
                        "/api/leases/my/**")
                .hasRole("TENANT")

                .antMatchers(
                        "/api/leases/**")
                .hasAnyRole(
                        "OWNER",
                        "MANAGER")

                // =============================================
                // PAYMENT
                // =============================================

                .antMatchers(
                        "/api/payments/my/**")
                .hasRole("TENANT")

                .antMatchers(
                        "/api/payments/**")
                .hasAnyRole(
                        "OWNER",
                        "MANAGER")

                // =============================================
                // MAINTENANCE
                // =============================================

                .antMatchers(
                        "/api/maintenance/**")
                .hasAnyRole(
                        "OWNER",
                        "MANAGER",
                        "TENANT")

                // =============================================
                // NOTIFICATIONS
                // =============================================

                .antMatchers(
                        "/api/notifications/**")
                .hasAnyRole(
                        "OWNER",
                        "MANAGER",
                        "TENANT")

                // =============================================
                // EVERYTHING ELSE
                // =============================================

                .anyRequest()
                .authenticated()

                .and()

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class);
    }

    // =========================================================
    // 401 - AUTHENTICATION REQUIRED
    // =========================================================

    @Bean
    public AuthenticationEntryPoint
            authenticationEntryPoint() {

        return (request, response, authException) -> {

            ErrorResponse error =
                    new ErrorResponse(
                            false,
                            "Authentication required",
                            401,
                            LocalDateTime.now());

            response.setStatus(401);
            response.setContentType(
                    MediaType.APPLICATION_JSON_VALUE);

            objectMapper.writeValue(
                    response.getWriter(),
                    error);
        };
    }

    // =========================================================
    // 403 - ACCESS DENIED
    // =========================================================

    @Bean
    public AccessDeniedHandler
            accessDeniedHandler() {

        return (request, response, accessDeniedException) -> {

            ErrorResponse error =
                    new ErrorResponse(
                            false,
                            "Access denied",
                            403,
                            LocalDateTime.now());

            response.setStatus(403);
            response.setContentType(
                    MediaType.APPLICATION_JSON_VALUE);

            objectMapper.writeValue(
                    response.getWriter(),
                    error);
        };
    }

    // =========================================================
    // AUTHENTICATION MANAGER
    // =========================================================

    @Bean
    @Override
    public AuthenticationManager
            authenticationManagerBean()
            throws Exception {

        return super.authenticationManagerBean();
    }
}