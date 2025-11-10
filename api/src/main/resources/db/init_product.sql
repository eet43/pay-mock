/* Product Management Schema */

-- 상품 테이블
CREATE TABLE IF NOT EXISTS products (
    product_id BIGSERIAL PRIMARY KEY,
    product_name VARCHAR(200) NOT NULL,
    price BIGINT NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    description TEXT,
    image_url VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT products_price_check CHECK (price >= 0),
    CONSTRAINT products_stock_check CHECK (stock >= 0)
);

-- 인덱스: 생성일시 (최신순 정렬용)
CREATE INDEX IF NOT EXISTS idx_products_created_at
ON products(created_at DESC);

-- 인덱스: 가격 (정렬/필터링용)
CREATE INDEX IF NOT EXISTS idx_products_price
ON products(price);

-- 샘플 데이터
INSERT INTO products (product_name, price, stock, description, image_url)
VALUES
    ('노트북', 1500000, 10, '고성능 노트북, 최신 사양', 'https://example.com/notebook.jpg'),
    ('마우스', 30000, 100, '무선 마우스, 편안한 그립감', 'https://example.com/mouse.jpg'),
    ('키보드', 80000, 50, '기계식 키보드, 청축 스위치', 'https://example.com/keyboard.jpg'),
    ('모니터', 300000, 15, '4K UHD 모니터, 27인치', 'https://example.com/monitor.jpg'),
    ('헤드폰', 200000, 25, '무선 헤드폰, 노이즈 캔슬링', 'https://example.com/headphone.jpg');
