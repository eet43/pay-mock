-- ============================================
-- V2: 포인트 전액 결제 지원 (pg_company에 'POINT' 추가)
-- ============================================

-- payments 테이블의 pg_company CHECK 제약조건 수정
-- PostgreSQL에서 CHECK 제약조건은 직접 수정 불가능하므로 삭제 후 재생성

-- 1. 기존 제약조건 삭제 (Flyway 관리 외 제약이므로 명시적 삭제 필요)
ALTER TABLE payments DROP CONSTRAINT IF EXISTS payments_pg_company_check;

-- 2. 새로운 CHECK 제약조건 추가 (POINT 포함)
ALTER TABLE payments ADD CONSTRAINT payments_pg_company_check
    CHECK (pg_company IN ('INICIS', 'TOSS_PAY', 'POINT'));

-- 테이블 주석 업데이트
COMMENT ON COLUMN payments.pg_company IS 'INICIS: 이니시스, TOSS_PAY: 토스페이, POINT: 포인트 결제';
