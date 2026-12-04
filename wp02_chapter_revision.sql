-- Run once on the same schema used by the Persian Learning server.
ALTER TABLE chapters
    ADD COLUMN chapter_revision BIGINT NOT NULL DEFAULT 1;
