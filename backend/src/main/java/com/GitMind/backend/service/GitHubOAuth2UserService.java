package com.GitMind.backend.service;

import com.GitMind.backend.exception.BadRequestException;

import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

import java.util.Map;

@Service
public class GitHubOAuth2UserService
        implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final DefaultOAuth2UserService delegate =
            new DefaultOAuth2UserService();

    private final UserService userService;

    public GitHubOAuth2UserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest)
            throws OAuth2AuthenticationException {

        String registrationId = userRequest
                .getClientRegistration()
                .getRegistrationId();

        if (!"github".equals(registrationId)) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("unsupported_provider"),
                    "Unsupported authentication provider."
            );
        }

        OAuth2User githubUser = delegate.loadUser(userRequest);

        Map<String, Object> attributes =
                githubUser.getAttributes();

        Object rawId = attributes.get("id");
        Object rawLogin = attributes.get("login");

        if (!(rawId instanceof Number githubId)
                || githubId.longValue() <= 0
                || !(rawLogin instanceof String username)
                || username.isBlank()) {

            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_user_info"),
                    "GitHub returned an invalid user profile."
            );
        }

        Object rawName = attributes.get("name");
        Object rawAvatarUrl = attributes.get("avatar_url");

        String displayName =
                rawName instanceof String name ? name : null;

        String avatarUrl =
                rawAvatarUrl instanceof String url ? url : null;

        try {
            userService.upsertGitHubUser(
                    githubId.longValue(),
                    username,
                    displayName,
                    avatarUrl
            );
        } catch (BadRequestException exception) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_user_info"),
                    "GitHub profile validation failed.",
                    exception
            );
        } catch (DataAccessException
                 | TransactionException
                 | IllegalStateException exception) {

            throw new OAuth2AuthenticationException(
                    new OAuth2Error("profile_persistence_failed"),
                    "Unable to save the user profile.",
                    exception
            );
        }

        return new DefaultOAuth2User(
                githubUser.getAuthorities(),
                attributes,
                "id"
        );
    }
}