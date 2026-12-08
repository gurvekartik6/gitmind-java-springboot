package com.GitMind.backend.controller;

import com.GitMind.backend.dto.response.CsrfTokenResponse;
import com.GitMind.backend.dto.response.UserProfileResponse;
import com.GitMind.backend.exception.UnauthorizedException;
import com.GitMind.backend.service.UserService;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public ResponseEntity<Void> login() {
        return ResponseEntity
                .status(HttpStatus.FOUND)
                .location(
                        URI.create("/oauth2/authorization/github")
                )
                .build();
    }

    @GetMapping("/me")
    public UserProfileResponse currentUser(
            @AuthenticationPrincipal OAuth2User principal
    ) {
        if (principal == null) {
            throw new UnauthorizedException(
                    "Authentication is required."
            );
        }

        Object rawId = principal.getAttribute("id");

        if (!(rawId instanceof Number githubId)
                || githubId.longValue() <= 0) {

            throw new UnauthorizedException(
                    "Valid GitHub user ID is unavailable."
            );
        }

        return UserProfileResponse.from(
                userService.getByGithubId(githubId.longValue())
        );
    }

    @GetMapping("/csrf")
    public ResponseEntity<CsrfTokenResponse> csrf(
            CsrfToken csrfToken
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new CsrfTokenResponse(
                        csrfToken.getHeaderName(),
                        csrfToken.getToken()
                ));
    }
}