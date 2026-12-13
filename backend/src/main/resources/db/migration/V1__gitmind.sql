CREATE EXTENSION IF NOT EXISTS vector;
CREATE TABLE IF NOT EXISTS users (
    id uuid PRIMARY KEY, github_id bigint NOT NULL UNIQUE,
    github_username varchar(255) NOT NULL, display_name varchar(255) NOT NULL,
    avatar_url varchar(255), created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE connected_repositories (
    id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    github_id bigint NOT NULL, full_name text NOT NULL, name text NOT NULL,
    description text, language text, default_branch text NOT NULL,
    private_repository boolean NOT NULL, connected_at timestamptz NOT NULL DEFAULT now(),
    indexed_at timestamptz, index_commit text, UNIQUE(user_id,github_id)
);
CREATE INDEX connected_user_idx ON connected_repositories(user_id);
CREATE TABLE code_chunks (
    id uuid PRIMARY KEY, repository_id uuid NOT NULL REFERENCES connected_repositories(id) ON DELETE CASCADE,
    path text NOT NULL, start_line integer NOT NULL, end_line integer NOT NULL,
    content text NOT NULL, embedding vector(768) NOT NULL
);
CREATE INDEX code_chunks_repository_idx ON code_chunks(repository_id);
CREATE TABLE conversations (
    id uuid PRIMARY KEY, repository_id uuid NOT NULL REFERENCES connected_repositories(id) ON DELETE CASCADE,
    question text NOT NULL, answer text NOT NULL, citations jsonb NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX conversations_repo_idx ON conversations(repository_id,created_at DESC);
CREATE TABLE approvals (
    id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    repository_id uuid NOT NULL REFERENCES connected_repositories(id) ON DELETE CASCADE,
    operation text NOT NULL CHECK(operation IN ('CREATE_ISSUE','CREATE_BRANCH','CREATE_PULL_REQUEST')),
    payload jsonb NOT NULL, status text NOT NULL CHECK(status IN ('PENDING','EXECUTING','APPROVED','REJECTED','FAILED')),
    result jsonb, created_at timestamptz NOT NULL DEFAULT now(), resolved_at timestamptz
);
CREATE INDEX approvals_user_idx ON approvals(user_id,created_at DESC);
CREATE TABLE audit_events (
    id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    action text NOT NULL, detail text NOT NULL, created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX audit_user_idx ON audit_events(user_id,created_at DESC);
