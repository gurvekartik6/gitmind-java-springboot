package com.GitMind.backend.controller;

import com.GitMind.backend.client.GitHubApiClient;
import com.GitMind.backend.dto.response.GitHubProfileResponse;
import com.GitMind.backend.exception.GitHubApiException;
import com.GitMind.backend.service.GitHubAuthorizationService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/github")
public class GitHubController {

    private final GitHubApiClient githubApiClient;

    private final GitHubAuthorizationService
            authorizationService;

    public GitHubController(
            GitHubApiClient githubApiClient,
            GitHubAuthorizationService authorizationService
    ) {
        this.githubApiClient = githubApiClient;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/profile")
    public ResponseEntity<GitHubProfileResponse> getProfile(
            OAuth2AuthenticationToken authentication,
            HttpServletRequest request
    ) {

        String accessToken =
                authorizationService.getAccessToken(
                        authentication,
                        request
                );

        GitHubProfileResponse profile =
                githubApiClient.getAuthenticatedUser(
                        accessToken
                );

        Object githubId = authentication
                .getPrincipal()
                .getAttribute("id");

        if (!(githubId instanceof Number id)
                || id.longValue() != profile.id()) {

            throw new GitHubApiException(
                    HttpStatus.FORBIDDEN,
                    "GitHub account verification failed."
            );
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(profile);
    }
}