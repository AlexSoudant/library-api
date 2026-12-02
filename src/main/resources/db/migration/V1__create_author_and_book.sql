CREATE TABLE author
(
    id         UUID         PRIMARY KEY,
    version    BIGINT       NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    birth_date DATE,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL
);

CREATE TABLE book
(
    id               UUID         PRIMARY KEY,
    version          BIGINT       NOT NULL,
    title            VARCHAR(255) NOT NULL,
    isbn             VARCHAR(13)  NOT NULL,
    publication_year INTEGER,
    -- Pas de ON DELETE CASCADE : supprimer un auteur qui a encore des livres est interdit.
    author_id        UUID         NOT NULL REFERENCES author (id),
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_book_isbn UNIQUE (isbn)
);

CREATE INDEX idx_book_author_id ON book (author_id);
