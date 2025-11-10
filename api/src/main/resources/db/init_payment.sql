-- ============================================
-- 결제 관리 (Payment Management) 초기 스크립트
-- ============================================

-- ============================================
-- 1. PAYMENTS 테이블 (결제 데이터)
-- ============================================
CREATE TABLE IF NOT EXISTS payments (
    payment_id VARCHAR(50) NOT NULL,
    payment_method VARCHAR(50) NOT NULL CHECK (payment_method IN ('CARD', 'POINT')),
    order_id BIGINT,
    member_id BIGINT NOT NULL REFERENCES members(member_id) ON DELETE CASCADE,
    pg_company VARCHAR(50) NOT NULL CHECK (pg_company IN ('INICIS', 'TOSS_PAY', 'POINT')),
    amount BIGINT NOT NULL CHECK (amount > 0),
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (payment_status IN ('PENDING', 'APPROVED', 'CANCELLED', 'FAILED')),
    pg_payment_id VARCHAR(100),
    merchant_id VARCHAR(100),
    transaction_id VARCHAR(100),
    receipt_url VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (payment_id, payment_method),
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
);

-- 인덱스 생성
CREATE INDEX idx_payments_member_id ON payments(member_id);
CREATE INDEX idx_payments_order_id ON payments(order_id);
CREATE INDEX idx_payments_status ON payments(payment_status);
CREATE INDEX idx_payments_created_at ON payments(created_at DESC);
CREATE INDEX idx_payments_pg_company ON payments(pg_company);

-- ============================================
-- 2. PAYMENT_PG_CONFIG 테이블 (PG사 설정)
-- ============================================
CREATE TABLE IF NOT EXISTS payment_pg_config (
    config_id BIGSERIAL PRIMARY KEY,
    pg_company VARCHAR(50) NOT NULL UNIQUE CHECK (pg_company IN ('INICIS', 'TOSS_PAY')),
    weight INT NOT NULL DEFAULT 50 CHECK (weight > 0),
    enabled BOOLEAN DEFAULT TRUE,
    client_key VARCHAR(200),
    secret_key VARCHAR(200),
    sign_key VARCHAR(200),
    api_key VARCHAR(200),
    hash_key VARCHAR(200),
    api_endpoint VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 초기 PG 설정 데이터 (이니시스, 토스페이)
-- ✅ 가중치: INICIS 50, TOSS_PAY 50 (5:5 비율)
-- ✅ 토스페이 활성화됨
INSERT INTO payment_pg_config (pg_company, weight, enabled, client_key, secret_key, sign_key, api_key, hash_key, api_endpoint)
VALUES
    (
        'INICIS',
        50,
        TRUE,
        'INIpayTest',
        NULL,
        'SU5JTElURV9UUklQTEVERVNfS0VZU1RS',
        'ItEQKi3rY7uvDS8l',
        '3CB8183A4BE283555ACC8363C0360223',
        'https://stdpay.inicis.com'
    ),
    (
        'TOSS_PAY',
        50,
        TRUE,
        'test_gck_docs_Ovk5rk1EwkEbP0W43n07xlzm',
        'test_sk_docs_Y2oN7vdL1qLpDw8nB5kL2m0P3rQ4tU5v',
        NULL,
        NULL,
        NULL,
        'https://api.tosspayments.com'
    ) ON CONFLICT (pg_company) DO NOTHING;

-- 인덱스
CREATE INDEX idx_payment_pg_config_enabled ON payment_pg_config(enabled);

-- ============================================
-- 3. PAYMENT_REFUND_HISTORY 테이블 (환불 이력)
-- ============================================
CREATE TABLE IF NOT EXISTS payment_refund_history (
    refund_id BIGSERIAL PRIMARY KEY,
    payment_id VARCHAR(50) NOT NULL,
    payment_method VARCHAR(50) NOT NULL,
    order_id BIGINT,
    refund_amount BIGINT NOT NULL CHECK (refund_amount > 0),
    refund_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (refund_status IN ('PENDING', 'APPROVED', 'FAILED')),
    refund_reason VARCHAR(255),
    pg_refund_id VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (payment_id, payment_method) REFERENCES payments(payment_id, payment_method) ON DELETE CASCADE,
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
);

-- 인덱스
CREATE INDEX idx_payment_refund_history_payment_id ON payment_refund_history(payment_id);
CREATE INDEX idx_payment_refund_history_order_id ON payment_refund_history(order_id);
CREATE INDEX idx_payment_refund_history_status ON payment_refund_history(refund_status);
CREATE INDEX idx_payment_refund_history_created_at ON payment_refund_history(created_at DESC);

-- ============================================
-- 4. PAYMENT_AUTH_TOKEN_CACHE 테이블 (인증 토큰 임시 저장)
-- ============================================
CREATE TABLE IF NOT EXISTS payment_auth_token_cache (
    cache_id BIGSERIAL PRIMARY KEY,
    payment_id VARCHAR(50) NOT NULL UNIQUE,
    auth_token VARCHAR(500) NOT NULL,
    auth_url VARCHAR(500) NOT NULL,
    net_cancel_url VARCHAR(500),
    idc_name VARCHAR(10),
    merchant_data VARCHAR(2000),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL
);

-- 인덱스
CREATE INDEX idx_payment_auth_token_cache_payment_id ON payment_auth_token_cache(payment_id);
CREATE INDEX idx_payment_auth_token_cache_expires_at ON payment_auth_token_cache(expires_at);

-- ============================================
-- 테이블 주석 (선택사항)
-- ============================================
COMMENT ON TABLE payments IS '결제 기록 (payment_method별로 카드/포인트 구분 저장)';
COMMENT ON TABLE payment_pg_config IS 'PG사별 설정 및 키 정보 (가중치 기반 선택)';
COMMENT ON TABLE payment_refund_history IS '환불 이력 (부분/전체 취소 기록)';
COMMENT ON TABLE payment_auth_token_cache IS '이니시스 인증 결과 임시 저장 (유효기간 제한)';

COMMENT ON COLUMN payments.payment_id IS 'PAY-YYYYMMDD-NNN 형식';
COMMENT ON COLUMN payments.payment_method IS 'CARD: 신용카드, POINT: 적립금';
COMMENT ON COLUMN payments.pg_company IS 'INICIS: 이니시스, TOSS_PAY: 토스페이';
COMMENT ON COLUMN payment_pg_config.weight IS '가중치 (확률 선택용)';
COMMENT ON COLUMN payment_refund_history.payment_method IS 'CARD 또는 POINT';
