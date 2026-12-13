ALTER TABLE connected_repositories ADD COLUMN embedding_model text;
CREATE TABLE index_jobs (
 id uuid PRIMARY KEY, repository_id uuid NOT NULL REFERENCES connected_repositories(id) ON DELETE CASCADE,
 status text NOT NULL CHECK(status IN ('QUEUED','RUNNING','COMPLETED','FAILED')),
 message text NOT NULL, files_processed integer NOT NULL DEFAULT 0, chunks_processed integer NOT NULL DEFAULT 0,
 created_at timestamptz NOT NULL DEFAULT now(), finished_at timestamptz
);
CREATE UNIQUE INDEX one_active_index ON index_jobs(repository_id) WHERE status IN ('QUEUED','RUNNING');
CREATE INDEX index_jobs_repo_idx ON index_jobs(repository_id,created_at DESC);
