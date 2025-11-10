# 결제 관리 기능 PRD (Product Requirements Document)

## 문서 정보

- **버전**: 1.2
- **작성일**: 2025-10-29
- **최종 수정일**: 2025-10-30
- **기능명**: 결제 관리 (Payment Management)
- **PG사**: KG이니시스 (공식 SDK 기반)
- **선행 작업**: 주문 관리(04_order) ✅, 적립금(05_points) ✅

---

## 1. 기능 개요

### 1.1 목적

사용자가 주문을 결제할 때 다음 결제 방식을 지원합니다:
- **신용카드만 결제** (PG사 API 호출)
- **포인트 전액 결제** (PG사 요청 없이 포인트만 차감)
- **포인트 + 신용카드 혼합 결제** (포인트 차감 후 카드로 결제)

결제 시 PG사(이니시스, 토스페이)를 전략 패턴으로 통합하여 유연한 결제 처리를 제공합니다.

### 1.2 범위

- 결제 준비 (결제 위젯 초기화)
- 결제 승인 (PG사 결제 처리)
- 결제 데이터 저장 (payments 테이블)
- **포인트 전액 결제** (PG사 요청 없이 포인트만 차감)
- 혼합 결제 처리 (포인트 + 카드)
- 결제 취소 (부분/전체 환불)
- 결제 내역 조회 및 환불 이력 관리

### 1.3 PG 통합 전략

#### 1.3.1 PG사 선택 알고리즘

사용자가 신용카드 결제를 선택했을 때, 설정된 **가중치에 따라 확률로 PG사를 자동 선택**합니다.

```
총 가중치 = 100 (고정)

기본 설정:
- 이니시스: 가중치 50 (확률 50%)
- 토스페이: 가중치 50 (확률 50%)

선택 알고리즘:
random(0~100) ≤ 50 → 이니시스
random(0~100) > 50 → 토스페이
```

**설정 변경**:
- DB 설정 테이블에서 가중치 동적 조정 가능
- 환경 변수로도 오버라이드 가능

---

## 2. 요구사항 명세

### 2.1 결제 준비 (FR-1.1)

**우선순위**: P0 (필수)

**설명**: 주문서에서 "결제하기" 클릭 시 결제 준비 정보 조회

**엔드포인트**: `POST /api/payments/ready`

**요청**:
```json
{
  "orderId": null,
  "totalAmount": 150000,
  "pointAmount": 50000,
  "paymentAmount": 100000,
  "paymentMethod": "CARD",
  "pgCompany": null,
  "merchantId": "ORD-20251027-001",
  "memberEmail": "user@example.com",
  "memberPhone": "010-1234-5678"
}
```

**응답** (200):
```json
{
  "code": "0000",
  "message": "결제 준비 완료",
  "payload": {
    "paymentId": "PAY-20251030-A1B2C3D4E5F6",
    "totalAmount": 150000,
    "pointAmount": 50000,
    "paymentAmount": 100000,
    "paymentMethod": "CARD",
    "pgCompany": "INICIS",
    "mid": "INIpayTest",
    "signature": "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4",
    "verification": "b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5",
    "mKey": "c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6",
    "timestamp": 1730224000000,
    "pgConfig": {
      "merchantId": "ORD202510301234",
      "clientKey": "INIpayTest",
      "orderName": "상품 3개",
      "successUrl": "http://localhost:3000/api/payments/inicis-callback",
      "failUrl": "http://localhost:3000/checkout",
      "cancelUrl": "http://localhost:3000/checkout"
    },
    "createdAt": "2025-10-30T10:00:00.000"
  }
}
```

**Inicis SDK 필드 설명**:
- `mid`: 이니시스 상점 ID
- `signature`: SHA256 해시 (oid + price + timestamp) - 16진수 형식
- `verification`: SHA256 해시 (oid + price + signKey + timestamp) - 16진수 형식
- `mKey`: SHA256 해시 (signKey) - 16진수 형식
- `timestamp`: 타임스탬프 (밀리초)

**에러**:
- `400 Bad Request`: 결제액 < 100원
- `401 Unauthorized`: 로그인 필수
- `404 Not Found`: 회원 정보 없음

---

### 2.2 결제 승인 (FR-1.2)

**우선순위**: P0 (필수)

**설명**: PG사로부터 받은 결제 승인 정보로 최종 결제 완료

**엔드포인트**: `POST /api/payments/approve`

**요청**:
```json
{
  "paymentId": "PAY-20251030-A1B2C3D4E5F6",
  "pgCompany": "INICIS",
  "paymentMethod": "CARD",
  "totalAmount": 150000,
  "pointAmount": 50000,
  "paymentAmount": 100000,
  "merchantId": "ORD202510301234",
  "authToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "authUrl": "https://stdapi.inicis.com/v1/payments/approval",
  "orderSheet": {
    "items": [
      {
        "productId": 1,
        "productName": "상품명",
        "price": 100000,
        "quantity": 1,
        "totalPrice": 100000
      }
    ],
    "totalAmount": 150000,
    "pointAmount": 50000,
    "paymentAmount": 100000,
    "memberInfo": {
      "memberId": 1,
      "name": "홍길동",
      "email": "hong@example.com",
      "phone": "010-1234-5678"
    },
    "shippingInfo": {
      "shippingName": "홍길동",
      "shippingPhone": "010-1234-5678",
      "shippingAddress": "서울시 강남구..."
    }
  }
}
```

**Inicis 필드 설명**:
- `authToken`: 이니시스 인증 창에서 반환된 인증 토큰
- `authUrl`: 이니시스 인증 후 승인요청 URL (이니시스 응답에서 수신)
- `orderSheet`: 주문 정보 (주문 생성에 필요)

**응답** (200):
```json
{
  "code": "0000",
  "message": "결제 승인 완료",
  "payload": {
    "paymentId": "PAY-20251027-001",
    "orderId": 1,
    "orderNumber": "ORD-20251027-001",
    "paymentStatus": "APPROVED",
    "totalAmount": 150000,
    "pointAmount": 50000,
    "paymentAmount": 100000,
    "pgCompany": "INICIS",
    "pgPaymentId": "INICIS-PAY-12345678",
    "paidAt": "2025-10-27T10:05:00.000",
    "createdAt": "2025-10-27T10:00:00.000"
  }
}
```

**처리 순서**:
1. 결제 정보 검증
2. 포인트 사용 검증 (잔액 확인)
3. **주문 생성** (OrderService.createOrderWithItems())
4. **포인트 차감** (PointsService.deductPoints())
5. 결제 데이터 저장 (혼합 결제 시 2개 row)
6. 재고 차감 (ProductService.decreaseStock())

**혼합 결제 처리**:
- paymentAmount > 0이면 **신용카드 결제 row** 생성
- pointAmount > 0이면 **포인트 결제 row** 생성

예: totalAmount=100,000, pointAmount=30,000, paymentAmount=70,000
```
payments 테이블:
- Row 1: payment_id='PAY-001', payment_method='CARD', amount=70000
- Row 2: payment_id='PAY-001', payment_method='POINT', amount=30000
```

**에러**:
- `400 Bad Request`: 금액 불일치, 포인트 부족
- `404 Not Found`: 결제 정보 없음, 회원 없음
- `409 Conflict`: 이미 승인된 결제

---

### 2.3 결제 취소 (FR-2.1)

**우선순위**: P1

**설명**: 주문 부분취소 시 해당 결제액 환불

**내부 호출**: `PaymentService.refundPayment(orderId, refundAmount)`

**로직**:
1. 주문의 결제 정보 조회 (payment_status='APPROVED')
2. 환불 금액 유효성 검증
3. **카드 금액 우선 환불** (payment_method='CARD')
4. **포인트 환불** (payment_method='POINT') - 차감액만큼만
5. 환불 기록 저장
6. 배경 작업으로 실제 PG 취소 API 호출

**환불 규칙**:
```
예: 원주문 = 100,000원 (카드 70,000 + 포인트 30,000)
   부분취소 = 50,000원

환불 순서:
1. 카드 환불: min(카드 결제액, 환불액) = min(70,000, 50,000) = 50,000
   - 남은 환불액 = 0
2. 포인트 환불: 0 (환불액 남음 없음)
   - 실제 반영: 카드 50,000 환불, 포인트 0 환불

다른 예: 부분취소 = 80,000원

1. 카드 환불: min(70,000, 80,000) = 70,000
   - 남은 환불액 = 80,000 - 70,000 = 10,000
2. 포인트 환불: 10,000
   - 실제 반영: 카드 70,000 환불, 포인트 10,000 환불
```

**에러**:
- `404 Not Found`: 결제 정보 없음
- `400 Bad Request`: 환불액 > 결제액

---

### 2.4 결제 내역 조회 (FR-2.2)

**우선순위**: P1

**엔드포인트**: `GET /api/payments?page=0&size=20`

**설명**: 회원의 결제 내역 조회 (마이페이지)

**응답** (200):
```json
{
  "code": "0000",
  "message": "결제 내역 조회 완료",
  "payload": {
    "payments": [
      {
        "paymentId": "PAY-20251027-001",
        "orderId": 1,
        "orderNumber": "ORD-20251027-001",
        "totalAmount": 150000,
        "pointAmount": 50000,
        "paymentAmount": 100000,
        "paymentStatus": "APPROVED",
        "pgCompany": "INICIS",
        "paymentMethod": "CARD",
        "paidAt": "2025-10-27T10:05:00.000",
        "createdAt": "2025-10-27T10:00:00.000"
      },
      {
        "paymentId": "PAY-20251027-001",
        "orderId": 1,
        "orderNumber": "ORD-20251027-001",
        "totalAmount": 150000,
        "pointAmount": 50000,
        "paymentAmount": 100000,
        "paymentStatus": "APPROVED",
        "pgCompany": "INICIS",
        "paymentMethod": "POINT",
        "paidAt": "2025-10-27T10:05:00.000",
        "createdAt": "2025-10-27T10:00:00.000"
      }
    ],
    "totalCount": 10,
    "page": 0,
    "size": 20,
    "totalPages": 1
  }
}
```

---

## 3. 데이터베이스 스키마

### 3.1 payments 테이블

```sql
CREATE TABLE payments (
    payment_id VARCHAR(50) NOT NULL,
    order_id BIGINT REFERENCES orders(order_id) ON DELETE CASCADE,
    member_id BIGINT NOT NULL REFERENCES members(member_id) ON DELETE CASCADE,
    pg_company VARCHAR(50) NOT NULL CHECK (pg_company IN ('INICIS', 'TOSS_PAY', 'POINT')),
    payment_method VARCHAR(50) NOT NULL CHECK (payment_method IN ('CARD', 'POINT')),
    amount BIGINT NOT NULL CHECK (amount > 0),
    payment_status VARCHAR(20) NOT NULL CHECK (payment_status IN ('PENDING', 'APPROVED', 'CANCELLED', 'FAILED')),
    pg_payment_id VARCHAR(100),
    merchant_id VARCHAR(100),
    transaction_id VARCHAR(100),
    receipt_url VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (payment_id, payment_method)
);

CREATE INDEX idx_payments_member_id ON payments(member_id);
CREATE INDEX idx_payments_order_id ON payments(order_id);
CREATE INDEX idx_payments_status ON payments(payment_status);
CREATE INDEX idx_payments_created_at ON payments(created_at DESC);
```

**컬럼 설명**:
- `payment_id`: 결제 ID (PK, 포맷: PAY-YYYYMMDD-UUIDUUIDUUID, UUID 사용으로 중복 방지)
- `order_id`: 주문 ID (FK, NULL 가능: 결제 준비 단계)
- `member_id`: 회원 ID (FK)
- `pg_company`: PG사 또는 결제 방식 ('INICIS', 'TOSS_PAY', 'POINT')
- `payment_method`: 결제 방식 ('CARD', 'POINT')
- `amount`: 결제 금액 (카드 또는 포인트)
- `payment_status`: 결제 상태 ('PENDING', 'APPROVED', 'CANCELLED', 'FAILED')
- `pg_payment_id`: PG사 결제 ID (승인 후)
- `merchant_id`: 상점 ID / 주문번호 (포맷: ORD+YYYYMMDD+4자리, 예: ORD202510301234)
- `transaction_id`: 거래 ID (승인 후)
- `receipt_url`: 영수증 URL
- `created_at`, `updated_at`: 타임스탬프

---

### 3.2 payment_pg_config 테이블

```sql
CREATE TABLE payment_pg_config (
    config_id BIGSERIAL PRIMARY KEY,
    pg_company VARCHAR(50) NOT NULL UNIQUE,
    weight INT NOT NULL CHECK (weight > 0),
    enabled BOOLEAN DEFAULT TRUE,
    client_key VARCHAR(200),
    secret_key VARCHAR(200),
    api_endpoint VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO payment_pg_config (pg_company, weight, client_key, api_endpoint)
VALUES
    ('INICIS', 50, 'iniKey_xxxx', 'https://api.inicis.com'),
    ('TOSS_PAY', 50, 'tossKey_yyyy', 'https://api.tosspayments.com');
```

**용도**:
- PG사별 가중치 동적 설정
- API 키 관리
- PG사 활성화/비활성화

---

### 3.3 payment_refund_history 테이블

```sql
CREATE TABLE payment_refund_history (
    refund_id BIGSERIAL PRIMARY KEY,
    payment_id VARCHAR(50) NOT NULL REFERENCES payments(payment_id),
    order_id BIGINT REFERENCES orders(order_id),
    refund_amount BIGINT NOT NULL CHECK (refund_amount > 0),
    refund_status VARCHAR(20) CHECK (refund_status IN ('PENDING', 'APPROVED', 'FAILED')),
    refund_reason VARCHAR(255),
    pg_refund_id VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_refund_payment_id ON payment_refund_history(payment_id);
CREATE INDEX idx_refund_order_id ON payment_refund_history(order_id);
```

---

## 4. 전략 패턴 (Strategy Pattern) 설계

### 4.1 PG 인터페이스

```java
public interface PaymentGateway {
    PaymentApprovalResponse approve(PaymentApprovalRequest request);
    PaymentRefundResponse refund(PaymentRefundRequest request);
    String getCompanyName();
}
```

### 4.2 구현체

```java
// 이니시스 구현
@Component
public class InicisPG implements PaymentGateway { ... }

// 토스페이 구현
@Component
public class TossPayPG implements PaymentGateway { ... }
```

### 4.3 PG 팩토리

```java
@Service
public class PaymentGatewayFactory {
    // 가중치 기반 확률로 PG사 자동 선택
    public PaymentGateway selectPG(String paymentMethod) { ... }

    // 특정 PG사 명시적 선택
    public PaymentGateway getPG(String pgCompany) { ... }
}
```

---

## 5. API 흐름도

### 5.1 포인트 전액 결제 흐름 (★ NEW)

```
Frontend                Backend
   |                      |
   |--"포인트로 결제"---->  |
   |                      |--POST /ready
   |                      |  (pointAmount=totalAmount)
   |                      |--Payment 저장
   |                      |<--응답(paymentId)
   |<--결제위젯표시------ |
   |                      |
   |--POST /approve-----> | (PG API 호출 안함!)
   |                      |--포인트 차감
   |                      |--주문 생성
   |                      |--payments 저장 (APPROVED)
   |                      |--재고 차감
   |<--주문ID반환------- |
   |--/order-complete/--> |
   |  (orderId)           |
```

### 5.2 신용카드 + 포인트 혼합 결제 흐름

```
Frontend                Backend                    PG사
   |                      |                         |
   |--"카드+포인트 결제"-> |                         |
   |                      |--POST /ready           |
   |                      |  (pointAmount + paymentAmount)
   |                      |--Payments 저장 (2개 row) |
   |<--결제위젯표시------- |                         |
   |                      |                         |
   |--사용자 결제--------> |                         |
   |                      |--결제승인API---------->  |
   |                      |<--승인응답(transId)---- |
   |--POST /approve-----> |                         |
   |                      |--포인트 차감            |
   |                      |--주문 생성              |
   |                      |--payments 업데이트      |
   |                      |--재고 차감              |
   |<--주문ID반환------- |                         |
   |--/order-complete/--> |                         |
   |  (orderId)           |                         |
```

### 5.3 신용카드만 결제 흐름

```
Frontend                Backend                    PG사
   |                      |                         |
   |--"결제하기"------->   |                         |
   |                      |--POST /ready---------->  |
   |                      |<--응답(PAY-ID, PG)----- |
   |<--결제위젯표시------- |                         |
   |                      |                         |
   |--사용자 결제--------> |                         |
   |                      |--결제승인API---------->  |
   |                      |<--승인응답(transId)---- |
   |--POST /approve-----> |                         |
   |                      |--주문 생성              |
   |                      |--payments 저장         |
   |                      |--재고 차감              |
   |<--주문ID반환------- |                         |
   |--/order-complete/--> |                         |
   |  (orderId)           |                         |
```

---

## 6. 비즈니스 규칙

### 6.1 PG사 선택

```
IF paymentMethod = 'CARD' THEN
    randomValue = random(0, 100)
    totalWeight = 50 + 50 = 100

    IF randomValue <= 50 THEN
        selectedPG = 'INICIS'
    ELSE
        selectedPG = 'TOSS_PAY'
    END
ELSE
    selectedPG = null (포인트 결제는 PG사 필요 없음)
END
```

### 6.2 결제 방식 결정

```
IF pointAmount == totalAmount THEN
    // ★ 포인트 전액 결제: PG사 요청 없음
    - PG API 호출 안함
    - INSERT payments (payment_id, payment_method='POINT', amount=totalAmount, pg_company='POINT')
    - 포인트 차감
    - 주문 생성

ELSE IF pointAmount > 0 AND paymentAmount > 0 THEN
    // 혼합 결제: 포인트 + 카드
    - INSERT payments (payment_id, payment_method='POINT', amount=pointAmount, pg_company='POINT')
    - INSERT payments (payment_id, payment_method='CARD', amount=paymentAmount, pg_company='INICIS')
    - 포인트 차감
    - 신용카드 결제 (PG API)
    - 주문 생성

ELSE
    // 카드만: 신용카드 결제
    - INSERT payments (payment_id, payment_method='CARD', amount=paymentAmount, pg_company='INICIS')
    - 신용카드 결제 (PG API)
    - 주문 생성
END
```

### 6.3 환불 규칙

```
총환불액 = cancellationAmount

// 카드 환불 먼저
cardRefundAmount = min(originalCardAmount, totalRefundAmount)
totalRefundAmount = totalRefundAmount - cardRefundAmount

// 포인트 환불 (남은 금액만)
pointRefundAmount = min(originalPointAmount, totalRefundAmount)

// 저장
INSERT payment_refund_history (refund_amount=cardRefundAmount+pointRefundAmount)
```

---

## 7. 에러 정의

| 에러코드 | HTTP | 메시지 | 원인 |
|---------|------|--------|------|
| E0001 | 400 | 결제액이 100원 미만입니다. | **totalAmount < 100** (포인트 전액 포함) |
| E0001 | 400 | 사용 가능한 포인트를 초과했습니다. | pointAmount > balance |
| E0001 | 400 | 금액이 일치하지 않습니다. | totalAmount ≠ pointAmount + paymentAmount |
| E0002 | 404 | 결제 정보를 찾을 수 없습니다. | 존재하지 않는 paymentId |
| E0002 | 404 | 주문 정보를 찾을 수 없습니다. | 존재하지 않는 orderId |
| E0401 | 401 | 로그인이 필요합니다. | 세션 없음 |
| E0409 | 409 | 이미 승인된 결제입니다. | 중복 승인 시도 |
| E0409 | 409 | PG사 응답 오류입니다. | PG API 실패 |

---

## 8. 보안 고려사항

- 결제 금액은 **서버에서만 계산** (클라이언트 신뢰 금지)
- PG API 키는 **환경 변수**에서 로드 (소스 코드 제외)
- 모든 결제 시도 및 결과 이력 기록 (감시/분석)
- 결제 승인 시 **멱등성 보장** (중복 승인 방지)
- 민감한 정보 (카드번호 등)는 **저장하지 않음** (PG사에서만 관리)

---

## 9. 이니시스 공식 SDK 통합

### 9.1 프론트엔드 결제 흐름

```
1. 결제 준비 (/payments/ready)
   ↓
2. Inicis SDK 로드
   ↓
3. HTML Form 생성 (mid, oid, price, signature, verification, mKey, timestamp 등)
   ↓
4. INIStdPay.pay('FormName') 호출 → 이니시스 인증 창 오픈
   ↓
5. 사용자 인증 입력
   ↓
6. Inicis → FO API 라우트 (/api/payments/inicis-callback) POST
   - resultCode, authToken, authUrl 포함
   ↓
7. FO API 라우트에서 응답 처리
   - sessionStorage에 이니시스 응답 저장
   - /order-complete/[id]?resultCode=...&authToken=...&authUrl=... 으로 리다이렉트
   ↓
8. order-complete 페이지에서 결제 승인 API (/payments/approve) 호출
   - authToken, authUrl, orderSheet 포함
   ↓
9. 백엔드에서 이니시스 승인 API 호출
   - authUrl로 최종 승인 요청
   ↓
10. 주문 생성, 포인트 차감, 결제 저장
```

### 9.2 해시 생성 규칙 (SHA256, 16진수 형식)

**인증 요청 (결제 준비 단계)**:
- **signature**: SHA256(`oid={oid}&price={price}&timestamp={timestamp}`)
- **verification**: SHA256(`oid={oid}&price={price}&signKey={signKey}&timestamp={timestamp}`)
- **mKey**: SHA256(`{signKey}`)

**승인 요청**:
- **signature**: SHA256(`authToken={authToken}&timestamp={timestamp}`)
- **verification**: SHA256(`authToken={authToken}&signKey={signKey}&timestamp={timestamp}`)

### 9.3 주요 구현 포인트

- 결제 ID: UUID 12자리 사용 (중복 방지, 예: `PAY-20251030-A1B2C3D4E5F6`)
- 주문번호: 하이픈 제거 (예: `ORD202510301234`)
- returnUrl: FO API 라우트 (`/api/payments/inicis-callback`)
- 결제 데이터 보존: sessionStorage에 저장 후 order-complete에서 복원
- 중복 승인 방지: sessionStorage 플래그로 처리
- orderSheet 필수: 승인 API 호출 시 반드시 포함 (주문 생성에 필요)

---

**최종 수정일**: 2025-10-30
**버전**: 1.2 (KG이니시스 공식 SDK 통합, UUID 기반 결제 ID, 이니시스 인증 흐름 추가)

