CREATE TABLE users (
                       id UUID PRIMARY KEY,
                       github_id BIGINT NOT NULL UNIQUE,
                       github_username VARCHAR(255) NOT NULL UNIQUE,
                       display_name VARCHAR(255) NOT NULL UNIQUE,
                       avatar_url VARCHAR(255) NOT NULL UNIQUE,
                       access_token TEXT NOT NULL UNIQUE,
                       token_spaces VARCHAR(255) NOT NULL UNIQUE,
                       created_at TIMESTAMP WITH TIME ZONE NOT NULL
);