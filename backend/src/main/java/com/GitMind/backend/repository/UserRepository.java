package com.GitMind.backend.repository;

import com.GitMind.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByGithubId(long githubId);

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query(value = """
            INSERT INTO users (
                id,
                github_id,
                github_username,
                display_name,
                avatar_url,
                created_at
            )
            VALUES (
                :newId,
                :githubId,
                :username,
                :displayName,
                :avatarUrl,
                CURRENT_TIMESTAMP
            )
            ON CONFLICT (github_id)
            DO UPDATE SET
                github_username = EXCLUDED.github_username,
                display_name = EXCLUDED.display_name,
                avatar_url = EXCLUDED.avatar_url
            """, nativeQuery = true)
    void upsertProfile(
            @Param("newId") UUID newId,
            @Param("githubId") long githubId,
            @Param("username") String username,
            @Param("displayName") String displayName,
            @Param("avatarUrl") String avatarUrl
    );
}