package com.GitMind.backend.service;

import com.GitMind.backend.entity.User;
import com.GitMind.backend.exception.BadRequestException;
import com.GitMind.backend.exception.ResourceNotFoundException;
import com.GitMind.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Service
public class UserService {

    private static final int MAX_PROFILE_FIELD_LENGTH = 255;

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User upsertGitHubUser(
            long githubId,
            String username,
            String displayName,
            String avatarUrl
    ) {
        validateGithubId(githubId);

        if (!StringUtils.hasText(username)) {
            throw new BadRequestException(
                    "GitHub username is required."
            );
        }

        String resolvedDisplayName =
                StringUtils.hasText(displayName)
                        ? displayName
                        : username;

        String resolvedAvatarUrl =
                StringUtils.hasText(avatarUrl)
                        ? avatarUrl
                        : null;

        validateLength(username, "GitHub username");
        validateLength(resolvedDisplayName, "Display name");
        validateLength(resolvedAvatarUrl, "Avatar URL");

        userRepository.upsertProfile(
                UUID.randomUUID(),
                githubId,
                username,
                resolvedDisplayName,
                resolvedAvatarUrl
        );

        return userRepository.findByGithubId(githubId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "User profile persistence failed."
                        )
                );
    }

    @Transactional(readOnly = true)
    public User getByGithubId(long githubId) {
        validateGithubId(githubId);

        return userRepository.findByGithubId(githubId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User profile was not found."
                        )
                );
    }

    private void validateGithubId(long githubId) {
        if (githubId <= 0) {
            throw new BadRequestException(
                    "Invalid GitHub user ID."
            );
        }
    }

    private void validateLength(String value, String field) {
        if (value != null
                && value.codePointCount(0, value.length())
                > MAX_PROFILE_FIELD_LENGTH) {

            throw new BadRequestException(
                    field + " exceeds the allowed length."
            );
        }
    }
}