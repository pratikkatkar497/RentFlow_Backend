package com.RentFlow.security.jwt;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    JwtAuthenticationFilter.class);

    private final JwtUtil jwtUtil;

    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(
            JwtUtil jwtUtil,
            UserDetailsService userDetailsService) {

        this.jwtUtil = jwtUtil;
        this.userDetailsService =
                userDetailsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader =
                request.getHeader("Authorization");

        /*
         * No Authorization header.
         *
         * This is allowed because some endpoints are public.
         */
        if (authHeader == null
                || !authHeader.startsWith("Bearer ")) {

            filterChain.doFilter(
                    request,
                    response);

            return;
        }

        String jwt =
                authHeader.substring(7).trim();

        /*
         * Empty Bearer token is invalid.
         */
        if (jwt.isEmpty()) {

            SecurityContextHolder.clearContext();

            filterChain.doFilter(
                    request,
                    response);

            return;
        }

        try {

            String email =
                    jwtUtil.extractUsername(jwt);

            if (email == null
                    || email.trim().isEmpty()) {

                SecurityContextHolder.clearContext();

                filterChain.doFilter(
                        request,
                        response);

                return;
            }

            /*
             * Do not replace an already authenticated
             * SecurityContext.
             */
            if (SecurityContextHolder
                    .getContext()
                    .getAuthentication() == null) {

                /*
                 * IMPORTANT:
                 *
                 * UserDetails is loaded from the current
                 * database state.
                 *
                 * Therefore disabled users and suspended
                 * organizations can be rejected even if the
                 * JWT itself has not expired.
                 */
                UserDetails userDetails =
                        userDetailsService
                                .loadUserByUsername(email);

                if (jwtUtil.isTokenValid(
                        jwt,
                        userDetails)) {

                    UsernamePasswordAuthenticationToken
                            authentication =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails
                                            .getAuthorities());

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request));

                    SecurityContextHolder
                            .getContext()
                            .setAuthentication(
                                    authentication);
                }
            }

        } catch (Exception ex) {

            /*
             * Never expose internal authentication details
             * to the client.
             *
             * The request will continue without an authenticated
             * principal and Spring Security will handle protected
             * endpoints accordingly.
             */
            SecurityContextHolder.clearContext();

            logger.debug(
                    "JWT authentication failed for request {} {}: {}",
                    request.getMethod(),
                    request.getRequestURI(),
                    ex.getMessage());
        }

        filterChain.doFilter(
                request,
                response);
    }
}