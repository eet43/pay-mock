# 회원 관리 기능 PRD

## 1. 기능 개요

회원 가입, 로그인/로그아웃, 회원 정보 조회 및 수정 기능을 제공합니다.
회원 가입 시 100,000,000원의 초기 적립금이 자동 지급됩니다.

---

## 2. 요구사항 명세

### FR-1.1 회원 가입

- **우선순위**: P0 (필수)
- **설명**: 신규 사용자 회원 가입 기능 (소셜로그인 지원 X)
- **입력**:
  - email: 문자열, 중복 불가
  - password: 8자 이상, 영문+숫자+특수문자 조합 필수
  - name: 문자열, 필수
  - phone: 형식 검증 (010-XXXX-XXXX)
  - address: 문자열, 선택
- **출력**: memberId, email, name
- **검증 규칙**:
  - 이메일 중복 체크
  - 비밀번호 8자 이상 + 영문+숫자+특수문자 조합 검증
  - 전화번호 형식: 010-XXXX-XXXX
- **후처리**:
  - 회원 ID 기반 적립금 계정 생성
  - 초기 적립금 100,000,000원 자동 지급
  - 적립금 이력 기록 (type: 'EARN')

**API 명세**:
```
POST /api/auth/signup
Content-Type: application/json

Request Body:
{
  "email": "user@example.com",
  "password": "password123!",
  "name": "홍길동",
  "phone": "010-1234-5678",
  "address": "서울시 강남구"
}

Response (200):
{
  "timestamp": "2025-10-27T10:00:00.000",
  "code": "0000",
  "message": "회원가입이 완료되었습니다.",
  "payload": {
    "memberId": 1,
    "email": "user@example.com",
    "name": "홍길동"
  }
}

Response (400 - 이메일 중복):
{
  "timestamp": "2025-10-27T10:00:00.000",
  "code": "1004",
  "message": "이미 가입된 이메일입니다.",
  "payload": null
}
```

---

### FR-1.2 로그인/로그아웃

- **우선순위**: P0 (필수)
- **설명**: 회원 인증 및 세션 관리
- **로그인 입력**: email, password
- **로그인 출력**: memberId, email, name
- **로그아웃**: 주문서 제외 모든 화면의 우측 상단에 로그아웃 버튼
- **세션 관리**: 회원 ID를 세션에 저장하여 편의성 제공

**API 명세**:
```
POST /api/auth/login
Request Body:
{
  "email": "user@example.com",
  "password": "password123!"
}

Response (200):
{
  "code": "0000",
  "message": "로그인되었습니다.",
  "payload": {
    "memberId": 1,
    "email": "user@example.com",
    "name": "홍길동"
  }
}

POST /api/auth/logout
Response (200):
{
  "code": "0000",
  "message": "로그아웃되었습니다.",
  "payload": null
}
```

---

### FR-1.3 회원 정보 관리

- **우선순위**: P1 (높음)
- **설명**: 마이페이지에서 개인정보 조회 및 수정 (세션 기반)
- **조회 정보**: name, email, phone, address, 적립금 잔액
- **수정 가능**: name, phone, address
- **수정 불가**: email, memberId

**API 명세**:
```
GET /api/members
Response (200):
{
  "code": "0000",
  "payload": {
    "memberId": 1,
    "email": "user@example.com",
    "name": "홍길동",
    "phone": "010-1234-5678",
    "address": "서울시 강남구",
    "pointBalance": 100000000
  }
}

PUT /api/members
Request Body:
{
  "name": "홍길동",
  "phone": "010-9876-5432",
  "address": "서울시 서초구"
}

Response (200):
{
  "code": "0000",
  "message": "회원정보가 수정되었습니다.",
  "payload": { /* 수정된 회원정보 */ }
}
```

---

## 3. 데이터베이스 스키마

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

CREATE TABLE points (
    point_id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL UNIQUE REFERENCES members(member_id),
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

CREATE INDEX idx_members_email ON members(email);
CREATE INDEX idx_points_member_id ON points(member_id);
CREATE INDEX idx_point_history_member_id ON point_history(member_id);
```

---

## 4. 에러 케이스

| 에러 코드 | 설명 | HTTP 상태 |
|---------|------|---------|
| E1001 | 이메일 중복 | 400 |
| E1002 | 비밀번호 형식 오류 | 400 |
| E1003 | 전화번호 형식 오류 | 400 |
| E1004 | 회원을 찾을 수 없음 | 400 |
| E1005 | 비밀번호 불일치 | 400 |
| E9000 | 서버 오류 | 500 |

---

**최종 수정일**: 2025-10-27
**버전**: 1.0
