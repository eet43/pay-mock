# 결제 시스템 PRD (Product Requirements Document)

## 문서 정보

- **버전**: 1.0
- **작성일**: 2025-10-24
- **프로젝트명**: 다중 결제수단 통합 결제 시스템
- **문서 목적**: 주결제수단(신용카드)과 부결제수단(적립금)을 활용한 전자상거래 결제 프로세스 구현

---

## 1. 프로젝트 개요

### 1.1 비즈니스 목표

본 프로젝트는 사용자가 신용카드와 적립금을 조합하여 결제할 수 있는 통합 결제 시스템을 구축하며, 복수 PG사(이니시스, 나이스페이)를 지원하는 확장 가능한 아키텍처를 목표로 합니다.

### 1.2 프로젝트 범위

- **포함 범위**: 회원 관리, 상품/장바구니 관리, 주문서 생성, 결제 처리, 주문 관리, 적립금 관리
- **제외 범위**: 배송 관리 시스템, 재고 관리 시스템, CS 시스템

### 1.3 성공 지표

- 23개 핵심 요구사항 중 최소 15개 이상(65%) 정상 동작
- PG 승인 성공률 95% 이상
- 결제 처리 시간 3초 이내

---

## 2. 기술 아키텍처

### 2.1 시스템 구성도

```
┌─────────────────┐
│   View Layer    │  Next.js (React 기반 SSR)
│   (Frontend)    │  - 사용자 인터페이스
└────────┬────────┘  - 결제 인증창 통합
         │
         │ REST API
         │
┌────────▼────────┐
│  Server Layer   │  Spring Boot (Java)
│   (Backend)     │  - 비즈니스 로직
└────────┬────────┘  - PG 연동 처리
         │
         │ MyBatis
         │
┌────────▼────────┐
│    DB Layer     │  PostgreSQL
│   (Database)    │  - 데이터 영속성
└─────────────────┘
```

### 2.2 기술 스택

| Layer    | Technology          | Version | Purpose                 |
| -------- | ------------------- | ------- | ----------------------- |
| Frontend | Next.js             | Latest  | SSR, SEO 최적화         |
| Backend  | Spring Boot         | 3.x     | REST API, 비즈니스 로직 |
| ORM      | MyBatis             | 3.x     | SQL 매핑, DB 접근       |
| Database | PostgreSQL          | 15.x    | 관계형 데이터 저장      |
| Payment  | 이니시스/나이스페이 | -       | PG 결제 인증/승인       |

### 2.3 환경 구성

- **Local**: 로컬 개발 환경
- **Dev**: 개발 서버 환경
- **Prod**: 운영 환경

---

## 3. 사용자 시나리오

### 3.1 사용자 여정 맵

```
회원가입 → 로그인 → 상품조회 → 장바구니 담기 → 주문서 작성
→ 결제하기 → PG인증 → 결제승인 → 주문완료 → 마이페이지 → 주문취소
```

### 3.2 주요 사용자 플로우

#### 3.2.1 회원 가입 및 인증

1. 사용자가 회원 가입 페이지 접속
2. 필수 정보 입력 (이메일, 비밀번호, 이름, 연락처)
3. 개인정보 제공 동의 및 약관 동의
4. 회원 가입 완료 시 100,000,000원 적립금 자동 지급
5. 로그인 페이지로 이동

#### 3.2.2 상품 구매 프로세스

1. 사용자가 상품 조회 후 장바구니에 담기
2. 우측 상단 장바구니 아이콘 클릭하여 장바구니 화면 이동
3. 장바구니에서 구매할 상품 선택
4. "선택 상품 주문" 버튼 클릭하여 주문서 화면 이동

#### 3.2.3 주문서 작성 및 결제

1. **배송지 정보 선택**: 등록된 배송지 중 선택 또는 신규 입력
2. **주문 상품 확인**: 상품명, 수량, 금액 확인 및 수정 가능
3. **적립금 사용**: 보유 적립금 확인 및 사용 금액 입력
4. **최종 결제 금액 확인**: 상품금액 - 적립금 사용액
5. **결제하기 버튼 클릭**

#### 3.2.4 결제 인증 및 승인

1. 서버가 PG사 가중치 기반으로 PG 선택 (이니시스/나이스페이) 및 해당 인증 필수값 FO 응답
2. 선택된 PG의 결제 인증 FO에서 JS 동적 호출
3. 팝업창에서 PG 결제 인증창 표시
4. 사용자가 카드 정보 입력 및 인증 완료
5. 인증 결과를 서버로 전송
6. 서버가 PG사에 승인 요청
7. 승인 성공 시 주문 완료 처리
8. 승인 성공시 서버 성공 로그 데이터 수집
9. 승인, 인증, 주문 실패시 서버 실패 로그 데이터 수집

#### 3.2.5 주문 완료 및 관리

1. 주문 완료 페이지에서 주문 정보 확인
2. 마이페이지에서 주문 내역 조회
3. 주문 상태가 "주문완료"인 건에 대해 주문 취소 가능
4. 주문 취소 시 PG 승인취소 + 적립금 환불 처리 + 서버 로그 데이터 수집

#### 3.2.6 로그아웃

- 주문서 화면을 제외한 모든 화면의 우측 상단 로그아웃 버튼으로 로그아웃

---

## 4. 기능 요구사항

### 4.1 회원 관리 (Member Management)

#### FR-1.1 회원 가입

- **우선순위**: P0 (필수)
- **설명**: 신규 사용자 회원 가입 기능 (소셜로그인 지원 x)
- **입력**: 이메일, 비밀번호, 이름, 전화번호, 주소
- **출력**: 회원 ID, 가입 완료 메시지
- **약관동의**: 개인정보 동의 필수, 따로 저장은 x
- **검증 규칙**:
  - 이메일 중복 체크
  - 비밀번호 8자 이상, 영문+숫자+특수문자 조합
  - 전화번호 형식 검증 (010-XXXX-XXXX)
- **후처리**: 100,000,000원 적립금 자동 지급

#### FR-1.2 로그인/로그아웃

- **우선순위**: P0 (필수)
- **설명**: 회원 인증 및 세션 관리
- **로그인 입력**: 이메일, 비밀번호
- **로그인 출력**: 회원 정보(id)
- **로그아웃**: 주문서 제외 모든 화면 우측 상단 로그아웃 버튼
- **세션 관리**: 편의성을 위한 회원 id 세션관리

#### FR-1.3 회원 정보 관리

- **우선순위**: P1 (높음)
- **설명**: 마이페이지에서 개인정보 조회 및 수정 (id 세션으로 조회)
- **조회 가능 정보**: 이름, 이메일, 전화번호, 주소, 적립금 잔액

---

### 4.2 상품 및 장바구니 관리

#### FR-2.1 상품 정보 관리

- **우선순위**: P0 (필수)
- **설명**: 상품 기본 정보 관리
- **상품 속성**: 상품 ID, 상품명, 가격, 재고, 상품 설명, 이미지 URL
- **데이터베이스 테이블**: `products`

#### FR-2.2 장바구니 관리

- **우선순위**: P0 (필수)
- **설명**: 사용자별 장바구니 상품 관리
- **기능**:
  - 장바구니 상품 추가
  - 장바구니 상품 수량 변경
  - 장바구니 상품 삭제
  - 장바구니 상품 선택 (체크박스)
- **접근**: 모든 화면 우측 상단 장바구니 아이콘
- **데이터베이스 테이블**: `cart_items`

---

### 4.3 적립금 관리

#### FR-3.1 적립금 조회

- **우선순위**: P0 (필수)
- **설명**: 회원의 현재 적립금 잔액 조회
- **조회 위치**: 주문서 화면, 마이페이지
- **데이터베이스 테이블**: `points`

#### FR-3.2 적립금 사용

- **우선순위**: P0 (필수)
- **설명**: 주문서에서 적립금 사용 금액 설정
- **제약 조건**:
  - 보유 적립금 이내로만 사용 가능
  - 최소 사용 금액: 100원
  - 100원 단위로만 사용 가능
- **실시간 검증**: 입력 시 잔액 초과 여부 체크

#### FR-3.3 적립금 차감 및 환불

- **우선순위**: P0 (필수)
- **설명**: 결제 시 적립금 차감, 취소 시 환불
- **트랜잭션**: 결제 승인과 동시에 적립금 차감 (Atomic)
- **환불 처리**: 주문 취소 시 사용한 적립금 전액 환불
- **이력 관리**: 적립금 변동 이력 기록 (`point_history`)

---

### 4.4 주문서 관리

#### FR-4.1 주문서 생성

- **우선순위**: P0 (필수)
- **설명**: 장바구니에서 선택한 상품으로 주문서 생성
- **필수 정보**:
  1. 주문자 정보 (회원 정보 자동 입력)
  2. 배송지 정보 (등록된 배송지 선택 또는 신규 입력)
  3. 주문 상품 정보 (상품명, 수량, 금액)
  4. 적립금 사용 정보
  5. 약관 동의 (필수)

#### FR-4.2 주문서 상품 정보 수정

- **우선순위**: P1 (높음)
- **설명**: 주문서에서 상품 수량 변경 가능
- **제약 조건**: 재고 수량 이내로만 변경 가능
- **실시간 계산**: 수량 변경 시 금액 자동 재계산

#### FR-4.3 배송지 관리

- **우선순위**: P1 (높음)
- **설명**: 등록된 배송지 선택 또는 신규 배송지 입력
- **배송지 정보**: 수령인, 전화번호, 주소, 우편번호
- **기본 배송지**: 회원의 기본 배송지 자동 선택

---

### 4.5 결제 처리

#### FR-5.1 결제 금액 계산

- **우선순위**: P0 (필수)
- **설명**: 최종 결제 금액 계산
- **계산식**: `결제 금액 = 상품 총액 - 적립금 사용액`
- **금액 검증**:
  - 최소 결제 금액: 101원 이상
  - 최대 결제 금액: 100원 초과 (100원 이하는 결제 불가)
  - 1,000원 이하도 결제 인증 진행 가능

#### FR-5.2 PG사 선택 로직

- **우선순위**: P0 (필수)
- **설명**: 서버 관리 가중치 기반 PG사 자동 선택
- **지원 PG**: 이니시스, 나이스페이
- **선택 방식**:
  - 각 PG사별 가중치 설정 (예: 이니시스 70%, 나이스페이 30%)
  - 가중치 기반 랜덤 선택
  - 장애 발생 시 다른 PG로 자동 전환 (Fallback)
- **데이터베이스 테이블**: `pg_config`

#### FR-5.3 결제 인증 (Authentication)

- **우선순위**: P0 (필수)
- **설명**: PG사 결제 인증창 호출 및 인증 처리
- **프로세스**:
  1. 서버에서 PG사 선택 및 인증 파라미터 생성
  2. 선택된 PG의 결제 인증 JS 동적 다운로드
  3. JS 다운로드 완료 후 인증 함수 실행
  4. 팝업창에서 PG 인증창 표시 (선택적)
  5. 사용자 카드 정보 입력 및 인증
  6. 인증 결과 응답값 수신
- **인증 방식**: PC 환경 지원
- **JS 로딩**: 페이지 진입 시 미리 로드하지 않고, 결제 시 동적 로드
- **데이터베이스 테이블**: `payment_auth_logs`

#### FR-5.4 결제 승인 (Approval)

- **우선순위**: P0 (필수)
- **설명**: PG사에 결제 승인 요청 및 처리
- **프로세스**:
  0. 주문서 먼저 생성 후, 결제 승인 API 호출(망취소를 최소화 하기 위함)
  1. 인증 응답값 검증 (위변조 체크)
  2. PG사에 승인 요청 전송
  3. 승인 응답 수신 및 검증
  4. 승인 금액 vs 주문 금액 일치 여부 확인
  5. 일치하지 않을 경우 망취소 처리
- **트랜잭션**: 승인 성공 시 주문 생성 + 적립금 차감 (Atomic)
- **데이터베이스 테이블**: `payment_approval_logs`, `payments`

#### FR-5.5 망취소 (Network Cancel)

- **우선순위**: P0 (필수)
- **설명**: 승인 후 검증 실패 시 자동 취소
- **발생 조건**:
  - 승인 금액 ≠ 주문 금액
  - 승인 후 서버 오류 발생
  - 중복 승인 감지
- **처리**: PG사에 즉시 취소 요청 전송
- **데이터베이스 테이블**: `payment_cancel_logs`

---

### 4.6 주문 관리

#### FR-6.1 주문 생성

- **우선순위**: P0 (필수)
- **설명**: 주문 생성 후 결제 승인 요청(망취소를 최소화 하기 위함 => 같은 트랜잭션 내)
- **주문 정보**:
  - 주문 번호 (자동 생성)
  - 주문자 정보
  - 배송지 정보
  - 주문 상품 정보
  - 결제 정보 (적립금 + 카드 결제)
  - 주문 상태: "주문완료"
- **데이터베이스 테이블**: `orders`, `order_items`

#### FR-6.2 주문 조회

- **우선순위**: P0 (필수)
- **설명**: 주문 완료 페이지 및 마이페이지에서 주문 조회
- **조회 정보**: 주문 번호, 주문 일시, 상품 정보, 결제 금액, 주문 상태

#### FR-6.3 주문 취소

- **우선순위**: P0 (필수)
- **설명**: 주문 상태가 "주문완료"인 건에 대해 취소 처리
- **조건**: 주문 상태 = "주문완료"일 때만 취소 버튼 표시
- **프로세스**:
  1. 사용자가 주문 취소 버튼 클릭
  2. 취소 확인 팝업 표시
  3. 서버에 취소 요청 전송
  4. PG사에 승인취소 요청
  5. 적립금 환불 처리
  6. 주문 상태 "취소완료"로 변경
- **트랜잭션**: PG 취소 + 적립금 환불 (Atomic)
- **데이터베이스 테이블**: `payment_cancel_logs`, `point_history`
- **주의사항**
  1. 여러개 상품에 대해서 부분 취소가 가능해야함.
  2. 취소에 의한 환불정책은 카드 결제금 먼저 환불처리되며 전액 환불됐을 시 이후 포인트 환불처리
  3. 결제 취소 데이터도 카드, 포인트 2개의 row 가 쌓여야함

---

### 4.7 마이페이지

#### FR-7.1 마이페이지 메인

- **우선순위**: P1 (높음)
- **설명**: 회원 정보 요약 및 주요 메뉴 제공
- **표시 정보**:
  - 회원 이름
  - 보유 적립금
  - 최근 주문 내역 (최대 5건)
- **메뉴**: 개인정보 수정, 주문 목록, 적립금 내역

#### FR-7.2 주문 목록

- **우선순위**: P0 (필수)
- **설명**: 회원의 전체 주문 내역 조회
- **표시 정보**: 주문 번호, 주문 일시, 상품명, 결제 금액, 주문 상태
- **필터**: 주문 상태별 필터 (전체, 주문완료, 취소완료)
- **페이징**: 페이지당 20건

---

## 5. 비기능 요구사항

### 5.1 성능 요구사항

- **NFR-1**: 결제 승인 처리 시간 3초 이내
- **NFR-2**: 페이지 로딩 시간 2초 이내
- **NFR-3**: 데이터베이스 쿼리 응답 시간 500ms 이내

### 5.2 가용성 요구사항

- **NFR-4**: 시스템 가용률 99.9% 이상
- **NFR-5**: PG사 장애 시 다른 PG로 자동 전환

### 5.3 확장성 요구사항

- **NFR-6**: PG사 추가 시 최소한의 코드 수정으로 확장 가능
- **NFR-7**: 결제수단 추가 시 인터페이스 기반 확장 설계

### 5.4 테스트 요구사항

- **NFR-8**: 서비스 레이어 단위 테스트 작성 (JUnit 5)
- **NFR-9**: 테스트 커버리지 70% 이상
- **NFR-10**: PG 연동 Mocking 테스트
- **NFR-11**: 새로운 기능 추가시, 반드시 기존 테스트 코드 모두 정상 실행 동작

### 5.5 로깅 및 모니터링

- **NFR-12**: 결제 관련 모든 요청/응답 로그 기록

---

## 6. 데이터베이스 설계

### 6.1 ERD 개념도

```
┌─────────────┐       ┌──────────────┐       ┌─────────────┐
│   members   │───┬───│    points    │       │  products   │
└─────────────┘   │   └──────────────┘       └─────────────┘
                  │                                 ▲
                  │   ┌──────────────┐              │
                  ├───│    carts     │              │
                  │   └────────┬─────┘              │
                  │            │                   │
                  │   ┌────────▼──────┐            │
                  │   │  cart_items   │────────────┘
                  │   └───────────────┘
                  │
                  │   ┌──────────────┐       ┌──────────────┐
                  ├───│    orders    │───────│ order_items  │
                  │   └──────────────┘       └──────────────┘
                  │           │                      ▲
                  │           │                      │
                  │           │                   (references)
                  │           │                   products
                  │   ┌───────▼──────┐
                  └───│   payments   │
                      └───────┬──────┘
                              │
                ┌─────────────┼─────────────┐
                │             │             │
    ┌───────────▼──────┐ ┌───▼────────┐ ┌──▼─────────────┐
    │ payment_auth_logs│ │payment_    │ │payment_cancel_ │
    │                  │ │approval_   │ │logs            │
    └──────────────────┘ │logs        │ └────────────────┘
                         └────────────┘
```

### 6.2 주요 테이블 정의

#### 6.2.1 members (회원)

```sql
CREATE TABLE members (
    member_id BIGSERIAL PRIMARY KEY,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    name VARCHAR(50) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    address VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.2 points (적립금)

```sql
CREATE TABLE points (
    point_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL REFERENCES members(member_id),
    balance BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE point_history (
    history_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL REFERENCES members(member_id),
    amount BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL, -- 'EARN', 'USE', 'REFUND'
    description VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.3 products (상품)

```sql
CREATE TABLE products (
    product_id BIGSERIAL PRIMARY KEY,
    product_name VARCHAR(200) NOT NULL,
    price BIGINT NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    description TEXT,
    image_url VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.4 carts (장바구니)

```sql
CREATE TABLE carts (
    cart_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL REFERENCES members(member_id) ON DELETE CASCADE,
    session_id VARCHAR(100),
    total_price BIGINT DEFAULT 0,
    item_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.5 cart_items (장바구니 아이템)

```sql
CREATE TABLE cart_items (
    cart_item_id BIGSERIAL PRIMARY KEY,
    cart_id BIGINT NOT NULL REFERENCES carts(cart_id) ON DELETE CASCADE,
    product_id BIGINT NOT NULL REFERENCES products(product_id),
    quantity INT NOT NULL DEFAULT 1,
    unit_price BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.6 orders (주문)

```sql
CREATE TABLE orders (
    order_id BIGSERIAL PRIMARY KEY,
    order_number VARCHAR(50) UNIQUE NOT NULL,
    member_id BIGINT NOT NULL REFERENCES members(member_id),
    total_amount BIGINT NOT NULL,
    point_amount BIGINT NOT NULL DEFAULT 0,
    payment_amount BIGINT NOT NULL,
    order_status VARCHAR(20) NOT NULL, -- 'COMPLETED', 'CANCELLED'
    shipping_name VARCHAR(50) NOT NULL,
    shipping_phone VARCHAR(20) NOT NULL,
    shipping_address VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_items (
    order_item_id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(order_id),
    product_id BIGINT NOT NULL REFERENCES products(product_id),
    product_name VARCHAR(200) NOT NULL,
    price BIGINT NOT NULL,
    quantity INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.7 payments (결제)

```sql
CREATE TABLE payments (
    payment_id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(order_id),
    pg_provider VARCHAR(20) NOT NULL, -- 'INICIS', 'NICEPAY'
    payment_method VARCHAR(20) NOT NULL, -- 'CARD'
    amount BIGINT NOT NULL,
    payment_status VARCHAR(20) NOT NULL, -- 'APPROVED', 'CANCELLED'
    tid VARCHAR(100), -- PG사 거래 고유번호
    approved_at TIMESTAMP,
    cancelled_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.8 payment_auth_logs (결제 인증 로그)

```sql
CREATE TABLE payment_auth_logs (
    log_id BIGSERIAL PRIMARY KEY,
    order_id BIGINT REFERENCES orders(order_id),
    pg_provider VARCHAR(20) NOT NULL,
    request_data TEXT,
    response_data TEXT,
    success BOOLEAN NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.9 payment_approval_logs (결제 승인 로그)

```sql
CREATE TABLE payment_approval_logs (
    log_id BIGSERIAL PRIMARY KEY,
    payment_id BIGINT REFERENCES payments(payment_id),
    request_data TEXT,
    response_data TEXT,
    success BOOLEAN NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.10 payment_cancel_logs (결제 취소 로그)

```sql
CREATE TABLE payment_cancel_logs (
    log_id BIGSERIAL PRIMARY KEY,
    payment_id BIGINT REFERENCES payments(payment_id),
    cancel_type VARCHAR(20) NOT NULL, -- 'USER_CANCEL', 'NETWORK_CANCEL'
    request_data TEXT,
    response_data TEXT,
    success BOOLEAN NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 6.2.11 pg_config (PG 설정)

```sql
CREATE TABLE pg_config (
    config_id BIGSERIAL PRIMARY KEY,
    pg_provider VARCHAR(20) UNIQUE NOT NULL,
    weight INT NOT NULL DEFAULT 50, -- 가중치 (0-100)
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    merchant_id VARCHAR(100),
    merchant_key VARCHAR(255),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

---

## 7. API 명세

### 7.1 인증 API

#### POST /api/auth/signup

**설명**: 회원 가입  
**요청 바디**:

```json
{
  "email": "user@example.com",
  "password": "password123!",
  "name": "홍길동",
  "phone": "010-1234-5678",
  "address": "서울시 강남구"
}
```

**응답**:

```json
{
  "memberId": 1,
  "message": "회원가입이 완료되었습니다."
}
```

#### POST /api/auth/login

**설명**: 로그인  
**요청 바디**:

```json
{
  "email": "user@example.com",
  "password": "password123!"
}
```

**응답**:

```json
{
  "memberId": 1,
  "email": "user@example.com",
  "name": "홍길동"
}
```

#### POST /api/auth/logout

**설명**: 로그아웃  
**응답**:

```json
{
  "message": "로그아웃되었습니다."
}
```

---

### 7.2 상품 API

#### GET /api/products

**설명**: 상품 목록 조회  
**쿼리 파라미터**: `page`, `size`  
**응답**:

```json
{
  "products": [
    {
      "productId": 1,
      "productName": "노트북",
      "price": 1500000,
      "stock": 10,
      "imageUrl": "https://..."
    }
  ],
  "totalCount": 100
}
```

#### GET /api/product/{productId}

**설명**: 상품 상세조회 조회  
**응답**:

```json
{
  "productId": 1,
  "productName": "노트북",
  "price": 1500000,
  "stock": 10,
  "imageUrl": "https://..."
}
```

---

### 7.3 장바구니 API

#### POST /api/cart

**설명**: 장바구니에 상품 추가  
**요청 바디**:

```json
{
  "productId": 1,
  "quantity": 2
}
```

#### GET /api/cart

**설명**: 장바구니 조회  
**응답**:

```json
{
  "items": [
    {
      "cartItemId": 1,
      "productId": 1,
      "productName": "노트북",
      "price": 1500000,
      "quantity": 2
    }
  ]
}
```

#### DELETE /api/cart/{cartItemId}

**설명**: 장바구니 상품 삭제

---

### 7.4 적립금 API

#### GET /api/points

**설명**: 적립금 잔액 조회  
**응답**:

```json
{
  "balance": 100000000
}
```

---

### 7.5 주문서 API

#### POST /api/orders/sheet

**설명**: 주문서 생성  
**요청 바디**:

```json
{
  "cartItemIds": [1, 2, 3]
}
```

**응답**:

```json
{
  "orderSheet": {
    "member": { ... },
    "items": [ ... ],
    "totalAmount": 3000000,
    "availablePoints": 100000000
  }
}
```

---

### 7.6 결제 API

#### POST /api/payments/prepare

**설명**: 결제 준비 (PG사 선택 및 인증 파라미터 생성)  
**요청 바디**:

```json
{
  "orderNumber": "ORD-20251024-001",
  "totalAmount": 3000000,
  "pointAmount": 500000,
  "paymentAmount": 2500000,
  "items": [ ... ],
  "shippingInfo": { ... }
}
```

**응답**:

```json
{
  "pgProvider": "INICIS",
  "merchantId": "INI_MERCHANT_ID",
  "orderNumber": "ORD-20251024-001",
  "amount": 2500000,
  "timestamp": 1729756800000
}
```

#### POST /api/payments/approve

**설명**: 결제 승인  
**요청 바디**:

```json
{
  "orderNumber": "ORD-20251024-001",
  "pgProvider": "INICIS",
  "authData": {
    "tid": "INICIS_TID_12345",
    "authCode": "AUTH_CODE_12345"
  }
}
```

**응답**:

```json
{
  "success": true,
  "orderId": 123,
  "paymentId": 456
}
```

#### POST /api/payments/cancel

**설명**: 결제 취소 (승인취소)  
**요청 바디**:

```json
{
  "orderId": 123,
  "cancelReason": "단순 변심"
}
```

**응답**:

```json
{
  "success": true,
  "message": "결제가 취소되었습니다."
}
```

---

### 7.7 주문 API

#### GET /api/orders/{orderId}

**설명**: 주문 상세 조회  
**응답**:

```json
{
  "orderId": 123,
  "orderNumber": "ORD-20251024-001",
  "orderStatus": "COMPLETED",
  "totalAmount": 3000000,
  "pointAmount": 500000,
  "paymentAmount": 2500000,
  "items": [ ... ],
  "createdAt": "2025-10-24T10:00:00"
}
```

#### GET /api/orders

**설명**: 주문 목록 조회  
**쿼리 파라미터**: `page`, `size`, `status`  
**응답**:

```json
{
  "orders": [ ... ],
  "totalCount": 50
}
```

---

## 8. 결제 프로세스 상세

### 8.1 결제 시퀀스 다이어그램

```
사용자     Frontend      Backend       PG사
  │           │             │            │
  │ 결제하기   │             │            │
  ├──────────>│             │            │
  │           │ /prepare    │            │
  │           ├────────────>│            │
  │           │             │ PG 선택    │
  │           │<────────────┤            │
  │           │ JS 다운로드  │            │
  │           ├─────────────┼───────────>│
  │           │<────────────┼────────────┤
  │ 인증창    │             │            │
  │<──────────┤             │            │
  │ 카드입력  │             │            │
  ├──────────>│             │            │
  │           │ 인증완료    │            │
  │           ├─────────────┼───────────>│
  │           │<────────────┼────────────┤
  │           │ /approve    │            │
  │           ├────────────>│            │
  │           │             │ 승인요청   │
  │           │             ├───────────>│
  │           │             │ 승인응답   │
  │           │             │<───────────┤
  │           │             │ 금액검증   │
  │           │             │ 주문생성   │
  │           │<────────────┤            │
  │ 완료페이지 │             │            │
  │<──────────┤             │            │
```

### 8.2 결제 금액 제약 조건

| 조건            | 처리                    |
| --------------- | ----------------------- |
| 100원 이하      | 결제 불가 (에러 메시지) |
| 101원 ~ 1,000원 | 결제 인증 진행 가능     |
| 1,001원 이상    | 결제 인증 진행 가능     |

## 9. 확장 가능 설계

### 9.1 결제수단 인터페이스

```java
public interface PaymentMethod {
    PaymentResult execute(PaymentRequest request);
    boolean validate(PaymentRequest request);
    void refund(RefundRequest request);
}

public class CreditCardPayment implements PaymentMethod { ... }
public class PointPayment implements PaymentMethod { ... }
```

### 9.2 PG사 인터페이스

```java
public interface PaymentGateway {
    AuthResponse authenticate(AuthRequest request);
    ApprovalResponse approve(ApprovalRequest request);
    CancelResponse cancel(CancelRequest request);
}

public class InicisGateway implements PaymentGateway { ... }
public class NicepayGateway implements PaymentGateway { ... }
```

### 9.3 PG사 가중치 관리

- 데이터베이스 테이블 `pg_config`에서 가중치 관리
- 관리자 페이지에서 실시간 가중치 조정 가능
- 특정 PG 장애 시 가중치 0으로 설정하여 자동 제외

---

## 10. 환경 설정 관리

### 10.1 환경별 설정 파일

#### Backend (Spring Boot)

```
src/main/resources/
├── application.yml (공통)
├── application-local.yml
├── application-dev.yml
└── application-prod.yml
```

#### Frontend (Next.js)

```
.env.local
.env.dev
.env.prod
```

### 10.2 주요 환경 변수

| 변수명       | 설명                | 예시          |
| ------------ | ------------------- | ------------- |
| `DB_HOST`    | 데이터베이스 호스트 | `localhost`   |
| `DB_PORT`    | 데이터베이스 포트   | `5432`        |
| `DB_NAME`    | 데이터베이스 이름   | `payment_db`  |
| `INICIS_MID` | 이니시스 상점 ID    | `INI_MID_***` |
| `INICIS_KEY` | 이니시스 상점 키    | `INI_KEY_***` |

---

## 11. 보안 고려사항

### 11.1 결제 데이터 보안

- 카드 정보는 서버에 저장하지 않음 (PCI-DSS 준수)
- PG사 응답값 검증 (서명 검증)
- 결제 금액 위변조 방지 (서버 재계산)

### 11.2 개인정보 보호

- 비밀번호 BCrypt 암호화
- 개인정보 암호화 저장 (AES-256)
- 로그에 민감 정보 마스킹

---

## 12. 테스트 계획

### 12.1 테스트 범위

#### 12.1.1 단위 테스트 (Unit Test)

- 서비스 레이어 로직 테스트
- 결제 금액 계산 로직
- 적립금 차감/환불 로직
- PG사 선택 알고리즘

#### 12.1.2 통합 테스트 (Integration Test)

- API 엔드포인트 테스트
- 데이터베이스 트랜잭션 테스트
- PG 연동 Mocking 테스트

#### 12.1.3 E2E 테스트 (End-to-End Test)

- 회원가입 → 로그인 → 장바구니 → 주문 → 결제 → 취소 전체 플로우

### 12.2 테스트 케이스 예시

#### TC-1: 적립금만으로 결제

- **전제조건**: 보유 적립금 >= 상품 금액
- **테스트**: 신용카드 결제 없이 적립금만 사용
- **기대 결과**: 주문 생성, 적립금 차감, 결제 완료

#### TC-2: 적립금 + 신용카드 결제

- **전제조건**: 보유 적립금 < 상품 금액
- **테스트**: 적립금 일부 사용 + 신용카드 결제
- **기대 결과**: 적립금 차감 + PG 승인, 주문 생성

#### TC-3: 결제 금액 100원 이하

- **전제조건**: 최종 결제 금액 <= 100원
- **테스트**: 결제 시도
- **기대 결과**: 에러 메시지 표시, 결제 차단

#### TC-4: PG 승인 금액 불일치

- **전제조건**: 승인 금액 ≠ 주문 금액
- **테스트**: 승인 후 금액 검증
- **기대 결과**: 망취소 자동 실행, 주문 실패

#### TC-5: 주문 취소

- **전제조건**: 주문 상태 = "주문완료"
- **테스트**: 주문 취소 버튼 클릭
- **기대 결과**: PG 승인취소 + 적립금 환불, 상태 "취소완료"

---

**문서 종료**

이 PRD 문서는 프로젝트의 모든 요구사항을 체계적으로 정리하여, 일관되고 명확한 방향으로 개발을 진행할 수 있도록 구성되었습니다.
각 섹션은 독립적으로도 참조 가능하며, 개발 과정에서 지속적으로 업데이트될 수 있습니다.
