package com.GitMind.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GitHubProfileResponse(

        Long id,

        String login,

        String name,

        @JsonProperty("avatar_url")
        String avatarUrl,

        @JsonProperty("html_url")
        String profileUrl,

        @JsonProperty("public_repos")
        Integer publicRepositories

) {
}