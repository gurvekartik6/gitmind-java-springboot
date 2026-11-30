package com.GitMind.backend.service;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;

@Service
public class GitHubOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
    private final UserService userService;

    public GitHubOAuth2UserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User githubUser = delegate.loadUser(userRequest);
        Map<String, Object> attributes = githubUser.getAttributes();
        Object rawId = attributes.get("id");
        Object rawLogin = attributes.get("login");

        if (!(rawId instanceof Number githubId) || !(rawLogin instanceof String username) || username.isBlank()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_user_info"),
                    "GitHub did not provide a valid user ID and username."
            );
        }

        Object rawName = attributes.get("name");
        Object rawAvatarUrl = attributes.get("avatar_url");
        String displayName = rawName instanceof String name ? name : null;
        String avatarUrl = rawAvatarUrl instanceof String url ? url : null;
        userService.upsertGitHubUser(githubId.longValue(), username, displayName, avatarUrl);

        Collection<? extends GrantedAuthority> authorities = githubUser.getAuthorities();
        return new org.springframework.security.oauth2.core.user.DefaultOAuth2User(
                authorities,
                attributes,
                "login"
        );
    }
}
