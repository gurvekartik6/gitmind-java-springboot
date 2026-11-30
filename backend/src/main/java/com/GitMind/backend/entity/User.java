package com.GitMind.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name="users")
@Entity
@Builder
public class User {

    @Id
    @GeneratedValue(strategy=GenerationType.UUID)
    private UUID id;

    @Column(nullable=false, unique=true, name="github_id")
    private long githubId;

    @Column(nullable=false, unique=true, name="github_username")
    private String githubUsername;

    @Column(nullable=false, name="display_name")
    private String displayName;

    @Column(name="avatar_url")
    private String avatarUrl;

    @Column(name="access_token", columnDefinition = "TEXT")
    private String accessToken;

    @Column(name="token_spaces", length=255)
    private String tokenSpaces;

    @Column(nullable=false, updatable = false, name="created_at")
    private Instant createdAt;

    @PrePersist
    void onCreate(){
        if (createdAt == null){
            createdAt = Instant.now();
        }
    }
}
