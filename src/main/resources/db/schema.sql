
-- ==========================================
-- SEEKR DATABASE SCHEMA
-- ==========================================

-- 1. DOCUMENTS
CREATE TABLE IF NOT EXISTS documents (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    url TEXT NOT NULL UNIQUE,
    title TEXT NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_documents_created_at
ON documents (created_at);


-- 2. TERMS
CREATE TABLE IF NOT EXISTS terms (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    term VARCHAR(255) NOT NULL UNIQUE
);


-- 3. POSTINGS
CREATE TABLE IF NOT EXISTS postings (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    document_id BIGINT NOT NULL,
    term_id BIGINT NOT NULL,

    term_frequency INTEGER NOT NULL CHECK (term_frequency > 0),

    FOREIGN KEY (document_id)
        REFERENCES documents(id)
        ON DELETE CASCADE,

    FOREIGN KEY (term_id)
        REFERENCES terms(id)
        ON DELETE CASCADE,

    UNIQUE (document_id, term_id)
);

CREATE INDEX IF NOT EXISTS idx_postings_term_id
ON postings (term_id);

CREATE INDEX IF NOT EXISTS idx_postings_document_id
ON postings (document_id);


-- 4. CRAWL HISTORY
CREATE TABLE IF NOT EXISTS crawl_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    url TEXT NOT NULL,

    status VARCHAR(50) NOT NULL,

    http_status_code INTEGER,

    error_message TEXT,

    crawled_at TIMESTAMP WITH TIME ZONE
        DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_crawl_history_url
ON crawl_history (url);

CREATE INDEX IF NOT EXISTS idx_crawl_history_crawled_at
ON crawl_history (crawled_at);
