package com.GitMind.backend.service;

import com.GitMind.backend.exception.GitHubApiException;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class GitHubAuthorizationService {

    private final OAuth2AuthorizedClientRepository
            authorizedClientRepository;

    public GitHubAuthorizationService(
            OAuth2AuthorizedClientRepository
                    authorizedClientRepository
    ) {
        this.authorizedClientRepository =
                authorizedClientRepository;
    }

    public String getAccessToken(
            OAuth2AuthenticationToken authentication,
            HttpServletRequest request
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !"github".equals(
                authentication
                        .getAuthorizedClientRegistrationId()
        )) {

            throw new GitHubApiException(
                    HttpStatus.UNAUTHORIZED,
                    "GitHub authentication is required."
            );
        }

        OAuth2AuthorizedClient authorizedClient =
                authorizedClientRepository
                        .loadAuthorizedClient(
                                "github",
                                authentication,
                                request
                        );

        if (authorizedClient == null
                || !authentication.getName().equals(
                authorizedClient.getPrincipalName()
        )) {

            throw new GitHubApiException(
                    HttpStatus.UNAUTHORIZED,
                    "GitHub authorization is unavailable. "
                            + "Please sign in again."
            );
        }

        OAuth2AccessToken accessToken =
                authorizedClient.getAccessToken();

        if (accessToken == null
                || accessToken.getTokenValue().isBlank()) {

            throw new GitHubApiException(
                    HttpStatus.UNAUTHORIZED,
                    "GitHub access token is unavailable."
            );
        }

        Instant expiresAt = accessToken.getExpiresAt();

        if (expiresAt != null
                && !expiresAt.isAfter(Instant.now())) {

            throw new GitHubApiException(
                    HttpStatus.UNAUTHORIZED,
                    "GitHub authorization has expired. "
                            + "Please sign in again."
            );
        }

        return accessToken.getTokenValue();
    }
}