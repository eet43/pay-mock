-- ============================================
-- 결제 로그 테이블 추가 (V3)
-- ============================================

-- ============================================
-- 1. PAYMENT_AUTH_LOGS 테이블 (결제 인증 로그)
-- ============================================
CREATE TABLE IF NOT EXISTS payment_auth_logs (
    log_id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(order_id) ON DELETE CASCADE,
    pg_provider VARCHAR(50) NOT NULL,  -- INICIS, TOSS_PAY
    request_data TEXT,                 -- JSON 형식의 인증 요청 데이터
    response_data TEXT,                -- JSON 형식의 인증 응답 데이터
    success BOOLEAN DEFAULT FALSE,     -- 인증 성공 여부
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 인덱스 생성
CREATE INDEX idx_payment_auth_logs_order_id ON payment_auth_logs(order_id);
CREATE INDEX idx_payment_auth_logs_pg_provider ON payment_auth_logs(pg_provider);
CREATE INDEX idx_payment_auth_logs_created_at ON payment_auth_logs(created_at DESC);
CREATE INDEX idx_payment_auth_logs_success ON payment_auth_logs(success);

COMMENT ON TABLE payment_auth_logs IS '결제 인증 로그 (PG SDK 인증 요청/응답 기록)';
COMMENT ON COLUMN payment_auth_logs.log_id IS '로그 ID (자동증가)';
COMMENT ON COLUMN payment_auth_logs.order_id IS '주문 ID (외래키)';
COMMENT ON COLUMN payment_auth_logs.pg_provider IS 'PG 제공자 (INICIS, TOSS_PAY 등)';
COMMENT ON COLUMN payment_auth_logs.request_data IS 'PG 인증 요청 데이터 (JSON 형식)';
COMMENT ON COLUMN payment_auth_logs.response_data IS 'PG 인증 응답 데이터 (JSON 형식)';
COMMENT ON COLUMN payment_auth_logs.success IS '인증 성공 여부';
COMMENT ON COLUMN payment_auth_logs.created_at IS '로그 생성 일시';

-- ============================================
-- 2. PAYMENT_APPROVAL_LOGS 테이블 (결제 승인 로그)
-- ============================================
CREATE TABLE IF NOT EXISTS payment_approval_logs (
    log_id BIGSERIAL PRIMARY KEY,
    payment_id VARCHAR(50) NOT NULL,   -- 결제 ID (문자열)
    request_data TEXT,                 -- JSON 형식의 승인 요청 데이터
    response_data TEXT,                -- JSON 형식의 승인 응답 데이터
    success BOOLEAN DEFAULT FALSE,     -- 승인 성공 여부
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 인덱스 생성
CREATE INDEX idx_payment_approval_logs_payment_id ON payment_approval_logs(payment_id);
CREATE INDEX idx_payment_approval_logs_created_at ON payment_approval_logs(created_at DESC);
CREATE INDEX idx_payment_approval_logs_success ON payment_approval_logs(success);

COMMENT ON TABLE payment_approval_logs IS '결제 승인 로그 (PG 승인 API 요청/응답 기록)';
COMMENT ON COLUMN payment_approval_logs.log_id IS '로그 ID (자동증가)';
COMMENT ON COLUMN payment_approval_logs.payment_id IS '결제 ID';
COMMENT ON COLUMN payment_approval_logs.request_data IS 'PG 승인 요청 데이터 (JSON 형식)';
COMMENT ON COLUMN payment_approval_logs.response_data IS 'PG 승인 응답 데이터 (JSON 형식)';
COMMENT ON COLUMN payment_approval_logs.success IS '승인 성공 여부';
COMMENT ON COLUMN payment_approval_logs.created_at IS '로그 생성 일시';

-- ============================================
-- 3. PAYMENT_CANCEL_LOGS 테이블 (결제 취소/환불 로그)
-- ============================================
CREATE TABLE IF NOT EXISTS payment_cancel_logs (
    log_id BIGSERIAL PRIMARY KEY,
    payment_id VARCHAR(50) NOT NULL,   -- 결제 ID (문자열)
    cancel_type VARCHAR(20) NOT NULL,  -- USER_CANCEL (사용자 요청), NETWORK_CANCEL (자동 망취소)
    request_data TEXT,                 -- JSON 형식의 취소 요청 데이터
    response_data TEXT,                -- JSON 형식의 취소 응답 데이터
    success BOOLEAN DEFAULT FALSE,     -- 취소 성공 여부
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CHECK (cancel_type IN ('USER_CANCEL', 'NETWORK_CANCEL'))
);

-- 인덱스 생성
CREATE INDEX idx_payment_cancel_logs_payment_id ON payment_cancel_logs(payment_id);
CREATE INDEX idx_payment_cancel_logs_cancel_type ON payment_cancel_logs(cancel_type);
CREATE INDEX idx_payment_cancel_logs_created_at ON payment_cancel_logs(created_at DESC);
CREATE INDEX idx_payment_cancel_logs_success ON payment_cancel_logs(success);

COMMENT ON TABLE payment_cancel_logs IS '결제 취소/환불 로그 (PG 취소/환불 API 요청/응답 기록)';
COMMENT ON COLUMN payment_cancel_logs.log_id IS '로그 ID (자동증가)';
COMMENT ON COLUMN payment_cancel_logs.payment_id IS '결제 ID';
COMMENT ON COLUMN payment_cancel_logs.cancel_type IS '취소 유형 (USER_CANCEL: 사용자 요청, NETWORK_CANCEL: 자동 망취소)';
COMMENT ON COLUMN payment_cancel_logs.request_data IS 'PG 취소 요청 데이터 (JSON 형식)';
COMMENT ON COLUMN payment_cancel_logs.response_data IS 'PG 취소 응답 데이터 (JSON 형식)';
COMMENT ON COLUMN payment_cancel_logs.success IS '취소 성공 여부';
COMMENT ON COLUMN payment_cancel_logs.created_at IS '로그 생성 일시';

-- ============================================
-- 테이블 생성 확인
-- ============================================
-- SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_name LIKE 'payment_%logs';
