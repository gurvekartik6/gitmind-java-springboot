package com.GitMind.backend.service;

import com.GitMind.backend.entity.User;
import com.GitMind.backend.exception.ResourceNotFoundException;
import com.GitMind.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User upsertGitHubUser(long githubId, String username, String displayName, String avatarUrl) {
        User user = userRepository.findByGithubId(githubId).orElseGet(User::new);
        user.setGithubId(githubId);
        user.setGithubUsername(username);
        user.setDisplayName(StringUtils.hasText(displayName) ? displayName : username);
        user.setAvatarUrl(avatarUrl);
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User getByGithubId(long githubId) {
        return userRepository.findByGithubId(githubId)
                .orElseThrow(() -> new ResourceNotFoundException("User profile was not found."));
    }
}
