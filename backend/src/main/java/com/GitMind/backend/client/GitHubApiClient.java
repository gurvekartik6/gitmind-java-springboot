package com.GitMind.backend.client;

import com.GitMind.backend.dto.response.GitHubProfileResponse;
import com.GitMind.backend.exception.GitHubApiException;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class GitHubApiClient {

    private final RestClient restClient;

    public GitHubApiClient(
            @Qualifier("githubRestClient")
            RestClient restClient
    ) {
        this.restClient = restClient;
    }

    public GitHubProfileResponse getAuthenticatedUser(
            String accessToken
    ) {

        try {

            GitHubProfileResponse response =
                    restClient.get()
                            .uri("/user")
                            .headers(headers ->
                                    headers.setBearerAuth(
                                            accessToken
                                    )
                            )
                            .retrieve()
                            .body(GitHubProfileResponse.class);

            if (response == null
                    || response.id() == null
                    || response.login() == null) {

                throw new GitHubApiException(
                        HttpStatus.BAD_GATEWAY,
                        "GitHub returned an invalid profile."
                );
            }

            return response;

        } catch (RestClientResponseException exception) {

            throw mapGitHubException(exception);

        } catch (ResourceAccessException exception) {

            throw new GitHubApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to connect to GitHub. "
                            + "Please try again later."
            );

        } catch (RestClientException exception) {

            throw new GitHubApiException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to process the GitHub response."
            );
        }
    }

    private GitHubApiException mapGitHubException(
            RestClientResponseException exception
    ) {

        int status = exception.getStatusCode().value();

        boolean rateLimitExceeded =
                exception.getResponseHeaders() != null
                        && "0".equals(
                        exception.getResponseHeaders()
                                .getFirst(
                                        "X-RateLimit-Remaining"
                                )
                );

        if (status == 429
                || (status == 403 && rateLimitExceeded)) {

            return new GitHubApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "GitHub API rate limit exceeded. "
                            + "Please try again later."
            );
        }

        return switch (status) {

            case 401 -> new GitHubApiException(
                    HttpStatus.UNAUTHORIZED,
                    "GitHub authorization is invalid. "
                            + "Please sign in again."
            );

            case 403 -> new GitHubApiException(
                    HttpStatus.FORBIDDEN,
                    "GitHub denied access to this resource."
            );

            case 404 -> new GitHubApiException(
                    HttpStatus.NOT_FOUND,
                    "GitHub resource was not found."
            );

            default -> new GitHubApiException(
                    HttpStatus.BAD_GATEWAY,
                    "GitHub API request failed."
            );
        };
    }
}