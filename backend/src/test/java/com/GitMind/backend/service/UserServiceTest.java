package com.GitMind.backend.service;

import com.GitMind.backend.entity.User;
import com.GitMind.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void upsertsGitHubProfileAndDoesNotPersistAccessTokens() {
        when(userRepository.findByGithubId(42L)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = userService.upsertGitHubUser(42L, "octocat", null, "https://example.com/avatar.png");

        assertEquals(42L, user.getGithubId());
        assertEquals("octocat", user.getGithubUsername());
        assertEquals("octocat", user.getDisplayName());
        assertEquals("https://example.com/avatar.png", user.getAvatarUrl());
        assertNull(user.getAccessToken());
        assertNull(user.getTokenSpaces());
        verify(userRepository).save(user);
    }
}
