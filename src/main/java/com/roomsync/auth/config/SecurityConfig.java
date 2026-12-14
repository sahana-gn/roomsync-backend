package com.roomsync.auth.config;

import com.roomsync.common.exception.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.util.StringUtils;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public HttpSessionCsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(
            HttpSessionCsrfTokenRepository csrfTokenRepository
    ) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
                new CsrfAuthenticationStrategy(csrfTokenRepository)
        ));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            HttpSessionCsrfTokenRepository csrfTokenRepository,
            JsonMapper jsonMapper
    ) throws Exception {

        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/status",
                                "/api/v1/auth/csrf"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/signup",
                                "/api/v1/auth/login"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .securityContext(context -> context
                        .securityContextRepository(securityContextRepository)
                        .requireExplicitSave(true)
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) ->
                                writeError(
                                        response,
                                        jsonMapper,
                                        401,
                                        "AUTHENTICATION_REQUIRED",
                                        "Please log in to access this resource."
                                )
                        )
                        .accessDeniedHandler((request, response, exception) ->
                                writeAccessDenied(
                                        request,
                                        response,
                                        jsonMapper,
                                        exception
                                )
                        )
                )
                .logout(logout -> logout
                        .logoutUrl("/api/v1/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT)
                        )
                );

        return http.build();
    }

    private static void writeAccessDenied(
            HttpServletRequest request,
            HttpServletResponse response,
            JsonMapper jsonMapper,
            AccessDeniedException exception
    ) throws IOException {
        if (exception instanceof CsrfException) {
            if (!request.isRequestedSessionIdValid()) {
                writeError(response, jsonMapper, 403, "CSRF_SESSION_REQUIRED",
                        "Fetch /api/v1/auth/csrf first and keep its session cookie "
                                + "when sending this request.");
                return;
            }

            CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            boolean tokenSupplied = csrfToken != null
                    && (StringUtils.hasText(request.getHeader(csrfToken.getHeaderName()))
                    || StringUtils.hasText(request.getParameter(csrfToken.getParameterName())));

            if (!tokenSupplied) {
                writeError(response, jsonMapper, 403, "CSRF_TOKEN_REQUIRED",
                        "Send the token returned by /api/v1/auth/csrf "
                                + "in the X-CSRF-TOKEN request header.");
            } else {
                writeError(response, jsonMapper, 403, "CSRF_TOKEN_INVALID",
                        "The CSRF token is stale or does not match this session. "
                                + "Fetch a fresh token using the same session cookie and retry.");
            }
            return;
        }

        writeError(response, jsonMapper, 403, "ACCESS_DENIED",
                "You do not have permission to access this resource.");
    }

    private static void writeError(
            HttpServletResponse response,
            JsonMapper jsonMapper,
            int status,
            String code,
            String message
    ) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiError error = new ApiError(
                Instant.now(),
                status,
                code,
                message,
                Map.of()
        );

        jsonMapper.writeValue(response.getWriter(), error);
    }
}
