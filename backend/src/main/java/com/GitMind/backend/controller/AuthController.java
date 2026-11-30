package com.GitMind.backend.controller;

import com.GitMind.backend.dto.UserProfileResponse;
import com.GitMind.backend.exception.UnauthorizedException;
import com.GitMind.backend.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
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
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create("/oauth2/authorization/github"))
                .build();
    }

    @GetMapping("/me")
    public UserProfileResponse currentUser(@AuthenticationPrincipal OAuth2User principal) {
        Object githubId = principal.getAttribute("id");
        if (!(githubId instanceof Number id)) {
            throw new UnauthorizedException("GitHub user ID is unavailable.");
        }
        return UserProfileResponse.from(userService.getByGithubId(id.longValue()));
    }
}
