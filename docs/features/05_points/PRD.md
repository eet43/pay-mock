# 적립금 관리 기능 PRD (Product Requirements Document)

## 문서 정보

- **버전**: 1.0
- **작성일**: 2025-10-29
- **기능명**: 적립금 관리 (Points Management)
- **선행 작업**: 회원 관리 ✅

---

## 1. 기능 개요

### 1.1 목적

회원이 보유한 적립금을 효율적으로 관리하고, 주문/결제 시 적립금을 사용하고 환불받을 수 있는 기능을 제공합니다.

### 1.2 범위

- 적립금 조회 (잔액)
- 적립금 이력 관리 (적립, 사용, 환불)
- 적립금 차감 및 환불 처리
- 마이페이지에서 적립금 내역 조회

### 1.3 기본 규칙

- **초기 적립금**: 회원 가입 시 자동 지급 (100,000,000원)
- **최소 사용 금액**: 100원
- **사용 단위**: 100원 단위
- **보유 적립금 범위**: 0원 이상 (음수 불가)

---

## 2. 요구사항 명세

### 2.1 적립금 조회 (FR-3.1)

**우선순위**: P0 (필수)

#### 2.1.1 잔액 조회 API

**엔드포인트**: `GET /api/points`

**설명**: 로그인한 회원의 현재 적립금 잔액 조회

**요청**:
- 세션에서 `memberId` 자동 추출
- 파라미터 없음

**응답**:
```json
{
  "success": true,
  "data": {
    "memberId": 1,
    "balance": 100000000,
    "updatedAt": "2025-10-29T10:30:00"
  }
}
```

**에러**:
- `404 Not Found`: 회원을 찾을 수 없음
- `401 Unauthorized`: 로그인하지 않은 상태

---

#### 2.1.2 적립금 사용 가능 금액 조회

**엔드포인트**: `GET /api/points/available`

**설명**: 주문서 화면에서 사용 가능한 적립금 조회

**요청**:
- 세션에서 `memberId` 자동 추출

**응답**:
```json
{
  "success": true,
  "data": {
    "availableAmount": 100000000
  }
}
```

---

### 2.2 적립금 이력 조회 (FR-3.2)

**우선순위**: P1 (높음)

**엔드포인트**: `GET /api/points/history`

**설명**: 회원의 적립금 변동 이력 조회 (마이페이지)

**요청**:
```
GET /api/points/history?page=0&size=20&type=ALL
```

**쿼리 파라미터**:
- `page`: 페이지 번호 (기본값: 0)
- `size`: 페이지당 항목 수 (기본값: 20, 최대: 100)
- `type`: 이력 유형 필터 (ALL, EARN, USE, REFUND)

**응답**:
```json
{
  "success": true,
  "data": {
    "histories": [
      {
        "historyId": 1,
        "memberId": 1,
        "amount": 100000000,
        "type": "EARN",
        "description": "회원가입 적립금",
        "createdAt": "2025-10-24T10:00:00"
      },
      {
        "historyId": 2,
        "memberId": 1,
        "amount": -50000,
        "type": "USE",
        "description": "ORD-20251024-001 주문 결제",
        "createdAt": "2025-10-29T10:30:00"
      }
    ],
    "totalCount": 100,
    "page": 0,
    "size": 20,
    "totalPages": 5
  }
}
```

**에러**:
- `404 Not Found`: 회원을 찾을 수 없음
- `400 Bad Request`: 유효하지 않은 페이지

---

### 2.3 적립금 차감 (FR-3.3 - 내부 서비스)

**설명**: 결제 승인 시 적립금 차감 처리

**메서드**: `void deductPoints(Long memberId, Long amount, String description)`

**로직**:
1. 회원의 현재 적립금 조회
2. 사용 금액이 보유 적립금을 초과하지 않는지 검증
3. 적립금 차감 (balance - amount)
4. point_history 기록 (type: USE, amount: -차감금액)
5. 트랜잭션으로 원자성 보장

**예외**:
- `IllegalArgumentException`: 보유 적립금 부족
- `IllegalArgumentException`: 사용 금액이 100원 단위가 아님

---

### 2.4 적립금 환불 (FR-3.3 - 내부 서비스)

**설명**: 주문 취소 시 적립금 환불 처리

**메서드**: `void refundPoints(Long memberId, Long amount, String description)`

**로직**:
1. 회원의 현재 적립금 조회
2. 환불 금액이 유효한지 검증
3. 적립금 증가 (balance + amount)
4. point_history 기록 (type: REFUND, amount: 환불금액)
5. 트랜잭션으로 원자성 보장

**예외**:
- `IllegalArgumentException`: 환불 금액이 100원 단위가 아님

---

## 3. 데이터베이스 스키마

### 3.1 points 테이블 (이미 생성됨)

```sql
CREATE TABLE points (
    point_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL UNIQUE REFERENCES members(member_id) ON DELETE CASCADE,
    balance BIGINT NOT NULL DEFAULT 0 CHECK (balance >= 0),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_points_member_id ON points(member_id);
```

**컬럼 설명**:
- `point_id`: 적립금 계정 ID (PK)
- `member_id`: 회원 ID (FK, UNIQUE)
- `balance`: 보유 적립금 (0 이상)
- `updated_at`: 마지막 업데이트 시간

---

### 3.2 point_history 테이블 (이미 생성됨)

```sql
CREATE TABLE point_history (
    history_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL REFERENCES members(member_id) ON DELETE CASCADE,
    amount BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('EARN', 'USE', 'REFUND')),
    description VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_point_history_member_id ON point_history(member_id);
CREATE INDEX idx_point_history_created_at ON point_history(created_at DESC);
```

**컬럼 설명**:
- `history_id`: 이력 ID (PK)
- `member_id`: 회원 ID (FK)
- `amount`: 금액 변동 (EARN: 양수, USE/REFUND: 양수/음수)
- `type`: 이력 유형 (EARN, USE, REFUND)
- `description`: 설명 (예: "회원가입 적립금", "ORD-20251024-001 결제")
- `created_at`: 생성 시간

---

## 4. API 명세

### 4.1 적립금 잔액 조회

```
GET /api/points

응답 (200 OK):
{
  "success": true,
  "data": {
    "memberId": 1,
    "balance": 100000000,
    "updatedAt": "2025-10-29T10:30:00"
  }
}

에러:
- 404 Not Found: 회원을 찾을 수 없음
- 401 Unauthorized: 로그인 필요
```

---

### 4.2 사용 가능 적립금 조회

```
GET /api/points/available

응답 (200 OK):
{
  "success": true,
  "data": {
    "availableAmount": 100000000
  }
}
```

---

### 4.3 적립금 이력 조회

```
GET /api/points/history?page=0&size=20&type=ALL

응답 (200 OK):
{
  "success": true,
  "data": {
    "histories": [
      {
        "historyId": 1,
        "memberId": 1,
        "amount": 100000000,
        "type": "EARN",
        "description": "회원가입 적립금",
        "createdAt": "2025-10-24T10:00:00"
      }
    ],
    "totalCount": 100,
    "page": 0,
    "size": 20,
    "totalPages": 5
  }
}
```

---

## 5. 비즈니스 로직

### 5.1 적립금 초기화

- **시기**: 회원 가입 완료 시
- **금액**: 100,000,000원 (고정)
- **처리**: MemberService.signup() 내에서 자동 처리
- **이력 기록**: type=EARN, description="회원가입 적립금"

### 5.2 적립금 사용

- **시기**: 결제 승인 완료 시
- **검증**: 사용 금액 <= 보유 금액
- **단위**: 100원 단위만 사용 가능
- **최소**: 100원 이상만 사용 가능
- **처리**: PaymentService.approve() 내에서 호출
- **이력 기록**: type=USE, amount=-(사용금액)

### 5.3 적립금 환불

- **시기**: 주문 취소 시
- **처리**: OrderService.cancelOrderItems() 내에서 호출
- **이력 기록**: type=REFUND, amount=환불금액

---

## 6. 화면 명세

### 6.1 마이페이지 - 적립금 잔액 표시

**위치**: `/mypage`

**표시 정보**:
- 현재 보유 적립금 (BOLD)
- "적립금 내역" 링크

**예시**:
```
┌─────────────────────────────┐
│ 보유 적립금: 100,000,000원  │
│ 적립금 내역 보기 →          │
└─────────────────────────────┘
```

---

### 6.2 마이페이지 - 적립금 내역

**경로**: `/mypage/points-history`

**표시 정보**:
- 적립금 변동 이력 테이블
  - 일시
  - 유형 (적립, 사용, 환불)
  - 금액
  - 설명
- 페이징
- 유형 필터 (전체, 적립, 사용, 환불)

**예시**:
```
적립금 내역

[필터: 전체 ▼] [검색]

| 일시 | 유형 | 금액 | 설명 | 잔액 |
|------|------|------|------|------|
| 2025-10-29 10:30 | 사용 | -50,000 | ORD-20251024-001 결제 | 99,950,000 |
| 2025-10-24 10:00 | 적립 | 100,000,000 | 회원가입 적립금 | 100,000,000 |

[이전] 1 2 3 [다음]
```

---

### 6.3 주문서 화면 - 적립금 입력

**위치**: `/checkout`

**표시 정보**:
- "보유 적립금: 100,000,000원"
- "사용할 적립금 입력" (input field)
- 실시간 유효성 검증
  - 보유 금액 초과 불가
  - 100원 단위만 가능
  - 최소 100원
- "사용하지 않음" 버튼

**예시**:
```
┌─────────────────────────────────────┐
│ 보유 적립금: 100,000,000원          │
│                                     │
│ 사용할 적립금:                       │
│ [________입력________] 원            │
│                                     │
│ [사용하지 않음]                      │
│                                     │
│ 최종 결제액: 2,950,000원 ←  자동계산 │
└─────────────────────────────────────┘
```

---

## 7. 제약 조건 및 규칙

### 7.1 금액 검증

| 조건 | 검증 | 에러 메시지 |
|------|------|-----------|
| 사용금액 > 보유금액 | FAIL | "보유 적립금을 초과할 수 없습니다." |
| 사용금액 % 100 ≠ 0 | FAIL | "100원 단위로만 사용 가능합니다." |
| 0 < 사용금액 < 100 | FAIL | "최소 100원 이상 사용 가능합니다." |
| 사용금액 = 0 | OK | 사용하지 않음 (유효) |
| 0 < 사용금액 ≤ 보유금액 | OK | 사용 가능 |

---

### 7.2 트랜잭션 처리

모든 적립금 변동 작업은 `@Transactional` 어노테이션으로 원자성 보장:
- points 테이블 업데이트
- point_history 레코드 생성
- 동시에 성공 또는 동시에 실패

---

## 8. 의존성 및 통합

### 8.1 Member 서비스와의 통합

```
MemberService.signup()
  └─ PointService.initializePoints(memberId, 100000000)
     └─ Points 레코드 생성
     └─ PointHistory 기록 (EARN)
```

### 8.2 Payment 서비스와의 통합 (다음 단계)

```
PaymentService.approve()
  └─ OrderService.createOrderWithItems()
     └─ PointService.deductPoints(memberId, pointAmount)
        └─ Points balance 차감
        └─ PointHistory 기록 (USE)
```

### 8.3 Order 서비스와의 통합 (다음 단계)

```
OrderService.cancelOrderItems()
  └─ PointService.refundPoints(memberId, refundAmount)
     └─ Points balance 증가
     └─ PointHistory 기록 (REFUND)
```

---

## 9. 테스트 계획

### 9.1 단위 테스트 (PointService)

#### TC-1: 적립금 잔액 조회
- 회원의 현재 적립금 정확하게 반환

#### TC-2: 적립금 사용 (차감)
- 보유 금액 내에서 사용 가능
- 100원 단위 검증
- balance 정확히 업데이트
- point_history 기록 (USE)

#### TC-3: 적립금 사용 실패 - 잔액 부족
- `IllegalArgumentException` 발생
- 데이터 변경 없음

#### TC-4: 적립금 사용 실패 - 단위 오류
- 100원 단위가 아님 (예: 50원)
- `IllegalArgumentException` 발생

#### TC-5: 적립금 환불
- 정확한 금액 환불
- balance 증가 확인
- point_history 기록 (REFUND)

#### TC-6: 적립금 이력 조회
- 페이징 정상 작동
- 유형 필터링 정상 작동
- 최신순 정렬 확인

---

### 9.2 통합 테스트

#### TC-7: 회원가입 → 적립금 생성
- Member 생성 시 Points 자동 생성
- 초기값 100,000,000원 확인
- PointHistory 기록 (EARN) 확인

#### TC-8: 적립금 사용 시나리오
- 주문 결제 시 적립금 차감
- 최종 결제액 = 상품액 - 적립금
- point_history (USE) 기록

---

## 10. 보안 고려사항

- 적립금 금액은 서버에서만 계산 (클라이언트 신뢰 금지)
- 세션 확인 후 memberId 추출
- 모든 변동 작업 이력 기록 (감시 목적)
- 음수 적립금 방지 (DB CHECK 제약)

---

**문서 종료**
