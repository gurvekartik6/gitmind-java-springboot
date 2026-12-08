package com.GitMind.backend.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GitHubExceptionHandler {

    @ExceptionHandler(GitHubApiException.class)
    public ResponseEntity<ProblemDetail> handleGitHubException(
            GitHubApiException exception
    ) {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        exception.getStatus(),
                        exception.getMessage()
                );

        problem.setTitle("GitHub Integration Error");

        return ResponseEntity
                .status(exception.getStatus())
                .cacheControl(CacheControl.noStore())
                .body(problem);
    }
}