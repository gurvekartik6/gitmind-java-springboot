package com.GitMind.backend.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class SecurityProblemHandler implements
        AuthenticationEntryPoint,
        AccessDeniedHandler,
        AuthenticationFailureHandler {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        writeProblem(
                response,
                HttpStatus.UNAUTHORIZED,
                "Unauthorized",
                "Authentication is required."
        );
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException {

        writeProblem(
                response,
                HttpStatus.FORBIDDEN,
                "Forbidden",
                "Access denied or invalid CSRF token."
        );
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        writeProblem(
                response,
                HttpStatus.UNAUTHORIZED,
                "Authentication Failed",
                "GitHub authentication failed. Please try again."
        );
    }

    private void writeProblem(
            HttpServletResponse response,
            HttpStatus status,
            String title,
            String detail
    ) throws IOException {

        if (response.isCommitted()) {
            return;
        }

        response.setStatus(status.value());

        response.setContentType(
                MediaType.APPLICATION_PROBLEM_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.setHeader(
                "Cache-Control",
                "no-store"
        );

        String body = """
                {
                    "type": "about:blank",
                    "title": "%s",
                    "status": %d,
                    "detail": "%s"
                }
                """.formatted(
                title,
                status.value(),
                detail
        );

        response.getWriter().write(body);
    }
}