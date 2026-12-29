
package com.RentFlow.config;

import java.time.LocalDateTime;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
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
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    public SecurityConfig(
            CustomUserDetailsService userDetailsService,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            ObjectMapper objectMapper) {

        this.userDetailsService = userDetailsService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    protected void configure(AuthenticationManagerBuilder auth)
            throws Exception {

        auth.userDetailsService(userDetailsService)
                .passwordEncoder(passwordEncoder());
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {

        http
            .cors()
            .and()
            .csrf()
            .disable()

            .sessionManagement()
            .sessionCreationPolicy(SessionCreationPolicy.STATELESS)

            .and()

            .exceptionHandling()
            .authenticationEntryPoint(authenticationEntryPoint())
            .accessDeniedHandler(accessDeniedHandler())

            .and()

            .authorizeRequests()

            // -------------------------------------------------
            // Public authentication endpoints
            // -------------------------------------------------
            .antMatchers(
                    "/api/auth/login",
                    "/api/auth/register")
            .permitAll()

            // -------------------------------------------------
            // Authenticated profile endpoints
            // -------------------------------------------------
            .antMatchers(
                    "/api/auth/change-password",
                    "/api/profile/**")
            .authenticated()

            // -------------------------------------------------
            // Property access requests
            // Specific rules must precede general rules.
            // -------------------------------------------------

            // Super Admin: view all incoming pending requests
            .antMatchers(
                    HttpMethod.GET,
                    "/api/property-access-requests/incoming")
            .hasRole("SUPER_ADMIN")

            // Owner: view their organization's outgoing requests
            .antMatchers(
                    HttpMethod.GET,
                    "/api/property-access-requests/outgoing")
            .hasRole("OWNER")

            // Super Admin: view pending requests for a property
            .antMatchers(
                    HttpMethod.GET,
                    "/api/property-access-requests/properties/*/pending")
            .hasRole("SUPER_ADMIN")

            // Owner: request access to a property
            .antMatchers(
                    HttpMethod.POST,
                    "/api/property-access-requests/properties/*")
            .hasRole("OWNER")

            // Super Admin: approve a request
            .antMatchers(
                    HttpMethod.POST,
                    "/api/property-access-requests/*/approve")
            .hasRole("SUPER_ADMIN")

            // Super Admin: reject a request
            .antMatchers(
                    HttpMethod.POST,
                    "/api/property-access-requests/*/reject")
            .hasRole("SUPER_ADMIN")

            // Owner: cancel a request
            .antMatchers(
                    HttpMethod.DELETE,
                    "/api/property-access-requests/*")
            .hasRole("OWNER")

            // -------------------------------------------------
            // Admin endpoints
            // -------------------------------------------------
            .antMatchers(
                    "/api/admin/dashboard",
                    "/api/admin/reports")
            .hasAnyRole("SUPER_ADMIN", "ADMIN")

            .antMatchers("/api/admin/**")
            .hasRole("SUPER_ADMIN")

            .antMatchers("/api/unit-claims/admin/**")
            .hasRole("SUPER_ADMIN")

            // -------------------------------------------------
            // Owner reports
            // -------------------------------------------------
            .antMatchers(
                    "/api/owner/reports",
                    "/api/owner/reports/**")
            .hasRole("OWNER")

            // -------------------------------------------------
            // Organization user management
            // -------------------------------------------------
            .antMatchers("/api/organization/users/**")
            .hasRole("OWNER")

            // -------------------------------------------------
            // Owner subscription management
            // -------------------------------------------------
            .antMatchers("/api/organization/subscription/**")
            .hasRole("OWNER")

            // Active subscription plans
            .antMatchers("/api/subscription-plans/active")
            .hasAnyRole("OWNER", "MANAGER")

            // Organization details
            .antMatchers("/api/organization/me")
            .hasRole("OWNER")

            // -------------------------------------------------
            // Dashboards
            // -------------------------------------------------
            .antMatchers("/api/dashboard/owner")
            .hasAnyRole("OWNER", "MANAGER")

            .antMatchers("/api/dashboard/tenant")
            .hasRole("TENANT")

            // -------------------------------------------------
            // Properties
            // -------------------------------------------------
            .antMatchers("/api/properties/**")
            .hasAnyRole("OWNER", "MANAGER")

            // -------------------------------------------------
            // Tenant access
            // -------------------------------------------------
            .antMatchers("/api/tenants/me/**")
            .hasRole("TENANT")

            .antMatchers("/api/tenants/**")
            .hasAnyRole("OWNER", "MANAGER")

            // -------------------------------------------------
            // Lease access
            // -------------------------------------------------
            .antMatchers("/api/leases/my/**")
            .hasRole("TENANT")

            .antMatchers("/api/leases/**")
            .hasAnyRole("OWNER", "MANAGER")

         // Owner UPI settings
            .antMatchers("/api/owner/payment-settings/upi/**")
            .hasRole("OWNER")
            
            // -------------------------------------------------
            // Payment access
            // -------------------------------------------------
            .antMatchers("/api/payments/my/**")
            .hasRole("TENANT")

            .antMatchers("/api/payments/**")
            .hasAnyRole("OWNER", "MANAGER")

            // -------------------------------------------------
            // Maintenance
            // -------------------------------------------------
            .antMatchers("/api/maintenance/**")
            .hasAnyRole("OWNER", "MANAGER", "TENANT")

            // -------------------------------------------------
            // Notifications
            // NotificationServiceImpl must enforce record ownership.
            // -------------------------------------------------
            .antMatchers("/api/notifications/**")
            .hasAnyRole(
                    "OWNER",
                    "MANAGER",
                    "TENANT",
                    "SUPER_ADMIN")

            // -------------------------------------------------
            // All remaining routes require authentication
            // -------------------------------------------------
            .anyRequest()
            .authenticated()

            .and()

            .addFilterBefore(
                    jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class);
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {

        return (request, response, authException) -> {

            ErrorResponse error = new ErrorResponse(
                    false,
                    "Authentication required",
                    401,
                    LocalDateTime.now());

            response.setStatus(401);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);

            objectMapper.writeValue(
                    response.getWriter(),
                    error);
        };
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {

        return (request, response, accessDeniedException) -> {

            ErrorResponse error = new ErrorResponse(
                    false,
                    "Access denied",
                    403,
                    LocalDateTime.now());

            response.setStatus(403);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);

            objectMapper.writeValue(
                    response.getWriter(),
                    error);
        };
    }

    @Bean
    @Override
    public AuthenticationManager authenticationManagerBean()
            throws Exception {

        return super.authenticationManagerBean();
    }
}
