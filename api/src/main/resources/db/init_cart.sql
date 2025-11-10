/* Cart Management Schema */

-- 장바구니 테이블
CREATE TABLE IF NOT EXISTS carts (
    cart_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT REFERENCES members(member_id) ON DELETE CASCADE,
    session_id VARCHAR(100),
    total_price BIGINT NOT NULL DEFAULT 0,
    item_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT carts_total_price_check CHECK (total_price >= 0),
    CONSTRAINT carts_item_count_check CHECK (item_count >= 0)
);

-- 인덱스: member_id로 조회
CREATE INDEX IF NOT EXISTS idx_carts_member_id
ON carts(member_id);

-- 인덱스: session_id로 조회 (비로그인 사용자)
CREATE INDEX IF NOT EXISTS idx_carts_session_id
ON carts(session_id);

-- 장바구니 아이템 테이블
CREATE TABLE IF NOT EXISTS cart_items (
    cart_item_id BIGSERIAL PRIMARY KEY,
    cart_id BIGINT NOT NULL REFERENCES carts(cart_id) ON DELETE CASCADE,
    product_id BIGINT NOT NULL REFERENCES products(product_id),
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT cart_items_quantity_check CHECK (quantity > 0),
    CONSTRAINT cart_items_unit_price_check CHECK (unit_price >= 0),
    CONSTRAINT uq_cart_product UNIQUE (cart_id, product_id)
);

-- 인덱스: cart_id로 조회
CREATE INDEX IF NOT EXISTS idx_cart_items_cart_id
ON cart_items(cart_id);

-- 인덱스: product_id로 조회
CREATE INDEX IF NOT EXISTS idx_cart_items_product_id
ON cart_items(product_id);
