ALTER TABLE links ADD COLUMN IF NOT EXISTS author_id UUID NULL;
CREATE INDEX idx_links_user_id_created_at ON links(author_id, created_at DESC)