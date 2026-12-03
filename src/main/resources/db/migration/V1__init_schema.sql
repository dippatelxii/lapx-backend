-- ===== Users =====
CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ===== Laptops (one row per offer = one product on one site) =====
CREATE TABLE laptops (
    id                BIGSERIAL PRIMARY KEY,
    lapx_id           VARCHAR(32)  NOT NULL UNIQUE,
    source_site       VARCHAR(64)  NOT NULL,
    source_domain     VARCHAR(128),
    source_product_id VARCHAR(128),
    title             TEXT         NOT NULL,
    brand             VARCHAR(64),
    series            VARCHAR(128),
    model             VARCHAR(255),
    condition         VARCHAR(32),
    segment           VARCHAR(64),
    form_factor       VARCHAR(64),
    price_cad         NUMERIC(10, 2),
    shipping_cad      NUMERIC(10, 2),
    total_price_cad   NUMERIC(10, 2),
    cpu_brand         VARCHAR(32),
    cpu_family        VARCHAR(64),
    cpu_model         VARCHAR(128),
    cpu_tier          INTEGER,
    gpu_model         VARCHAR(128),
    gpu_type          VARCHAR(32),
    ram_gb            INTEGER,
    storage_gb        INTEGER,
    storage_type      VARCHAR(32),
    screen_in         NUMERIC(4, 1),
    resolution        VARCHAR(32),
    panel_type        VARCHAR(32),
    touchscreen       BOOLEAN,
    os                VARCHAR(64),
    release_year      INTEGER,
    product_url       TEXT,
    scraped_date      DATE,
    match_key         VARCHAR(255),
    group_id          VARCHAR(32),     -- same laptop across different sites share a group_id
    search_text       TEXT
);
CREATE INDEX idx_laptops_group_id ON laptops (group_id);
CREATE INDEX idx_laptops_brand    ON laptops (brand);
CREATE INDEX idx_laptops_price    ON laptops (price_cad);
CREATE INDEX idx_laptops_ram      ON laptops (ram_gb);
CREATE INDEX idx_laptops_storage  ON laptops (storage_gb);

-- ===== Wishlist =====
CREATE TABLE wishlist_items (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    laptop_id  BIGINT    NOT NULL REFERENCES laptops (id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, laptop_id)
);

-- ===== Per-user search history =====
CREATE TABLE search_history (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    query       VARCHAR(255) NOT NULL,
    searched_at TIMESTAMP    NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_search_history_user ON search_history (user_id, searched_at DESC);

-- ===== Global search frequency (how many times each term was searched) =====
CREATE TABLE search_frequency (
    term          VARCHAR(255) PRIMARY KEY,
    search_count  BIGINT       NOT NULL DEFAULT 0,
    last_searched TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ===== Recently viewed =====
CREATE TABLE recently_viewed (
    id        BIGSERIAL PRIMARY KEY,
    user_id   BIGINT    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    laptop_id BIGINT    NOT NULL REFERENCES laptops (id) ON DELETE CASCADE,
    viewed_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, laptop_id)
);
