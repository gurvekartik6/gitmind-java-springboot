package com.GitMind.backend.dto.response;

public record CsrfTokenResponse(
        String headerName,
        String token
) {
}