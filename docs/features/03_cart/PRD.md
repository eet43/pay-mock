# 장바구니 기능 PRD (Product Requirements Document)

## 1. 기능 개요

사용자가 상품을 장바구니에 담고 조회, 수정, 삭제할 수 있는 기능을 제공합니다.
장바구니는 세션 기반으로 관리되며, 로그인 없이도 사용할 수 있습니다.

**관련 기능**: 상품 관리(02_product) 완료 후 개발

---

## 2. 주요 기능

### 2.1 장바구니 목록 조회
- 현재 사용자의 장바구니 아이템 조회
- 장바구니가 비었을 때 안내 메시지 표시

### 2.2 장바구니 아이템 추가
- 상품 상세 페이지에서 수량 선택 후 추가
- 동일 상품이 이미 있으면 수량 업데이트
- 재고 체크

### 2.3 장바구니 아이템 수정
- 수량 변경
- 재고 범위 내에서만 수정 가능

### 2.4 장바구니 아이템 삭제
- 개별 아이템 삭제
- 전체 장바구니 비우기

### 2.5 장바구니 합계 계산
- 아이템별 소계 (단가 × 수량)
- 전체 합계금액
- 아이템 개수 표시

---

## 3. 기술 사양

### 3.1 데이터 모델

#### Cart Entity
```
- cartId (BIGSERIAL PK)
- memberId (BIGINT, NULL 가능 - 비로그인 사용자는 세션ID 저장)
- sessionId (VARCHAR, 비로그인 사용자 세션 추적)
- totalPrice (BIGINT)
- itemCount (INT)
- createdAt (TIMESTAMP)
- updatedAt (TIMESTAMP)
```

#### CartItem Entity
```
- cartItemId (BIGSERIAL PK)
- cartId (BIGINT FK → Cart)
- productId (BIGINT FK → Product)
- quantity (INT)
- unitPrice (BIGINT - 주문 시점의 상품 가격)
- createdAt (TIMESTAMP)
- updatedAt (TIMESTAMP)
```

### 3.2 API 명세

#### 1. 장바구니 조회
```
GET /api/carts
Response:
{
  "code": "00000",
  "message": "장바구니 조회 성공",
  "payload": {
    "cartId": 1,
    "cartItems": [
      {
        "cartItemId": 1,
        "productId": 1,
        "productName": "상품명",
        "quantity": 2,
        "unitPrice": 10000,
        "totalPrice": 20000,
        "stock": 50,
        "imageUrl": "..."
      }
    ],
    "totalPrice": 20000,
    "itemCount": 1
  }
}
```

#### 2. 장바구니에 아이템 추가
```
POST /api/carts/items
Request:
{
  "productId": 1,
  "quantity": 2
}

Response:
{
  "code": "00000",
  "message": "장바구니에 추가되었습니다",
  "payload": {
    "cartId": 1,
    "cartItems": [...],
    "totalPrice": 20000,
    "itemCount": 1
  }
}

Error:
- 400: 잘못된 요청 (quantity <= 0 또는 재고 초과)
- 404: 상품을 찾을 수 없음
```

#### 3. 장바구니 아이템 수량 수정
```
PUT /api/carts/items/{cartItemId}
Request:
{
  "quantity": 3
}

Response:
{
  "code": "00000",
  "message": "수량이 변경되었습니다",
  "payload": {
    "cartItemId": 1,
    "quantity": 3,
    "totalPrice": 30000
  }
}

Error:
- 400: 수량 범위 초과
- 404: 장바구니 아이템을 찾을 수 없음
```

#### 4. 장바구니 아이템 삭제
```
DELETE /api/carts/items/{cartItemId}

Response:
{
  "code": "00000",
  "message": "장바구니에서 삭제되었습니다",
  "payload": {
    "cartId": 1,
    "cartItems": [...],
    "totalPrice": 0,
    "itemCount": 0
  }
}

Error:
- 404: 장바구니 아이템을 찾을 수 없음
```

#### 5. 장바구니 비우기
```
DELETE /api/carts

Response:
{
  "code": "00000",
  "message": "장바구니가 비워졌습니다",
  "payload": {
    "cartId": 1,
    "cartItems": [],
    "totalPrice": 0,
    "itemCount": 0
  }
}
```

---

## 4. 세션 관리 (비로그인 사용자)

### 4.1 세션 ID 생성
- 비로그인 사용자: UUID 기반 세션 ID 생성
- 쿠키에 저장 (Path: /, HttpOnly)
- 만료 시간: 30일

### 4.2 장바구니 식별
- 로그인 사용자: memberId로 식별
- 비로그인 사용자: sessionId로 식별
- 필터 또는 Interceptor에서 세션 ID 검증/생성

---

## 5. 프론트엔드 화면

### 5.1 장바구니 페이지
- URL: /cart
- 헤더: "장바구니"
- 아이템 목록:
  - 상품 이미지, 이름, 가격, 수량, 소계
  - 수량 수정 버튼 (±), 삭제 버튼
- 요약 섹션:
  - 아이템 개수
  - 총액
  - "계속 쇼핑", "주문하기" 버튼

### 5.2 장바구니 아이콘 (헤더)
- 아이콘 클릭 → 장바구니 페이지 이동
- 배지에 아이템 개수 표시

### 5.3 상품 상세 페이지
- "장바구니에 추가" 버튼 → 모달 또는 토스트 안내
- "수량 선택 후 추가" 안내

---

## 6. 비즈니스 로직

### 6.1 장바구니 추가 시
1. 상품 재고 확인
2. 동일 상품이 이미 있으면 수량 누적
3. cartId 없으면 신규 생성
4. cartItem 생성 또는 수량 업데이트

### 6.2 수량 수정 시
1. 재고 범위 검증 (1 ≤ quantity ≤ stock)
2. cartItem의 quantity 업데이트
3. cart의 totalPrice, itemCount 재계산

### 6.3 삭제 시
1. cartItem 삭제
2. cart의 totalPrice, itemCount 재계산
3. cart에 아이템이 없으면 cart 삭제 (선택)

### 6.4 총액 계산
```
totalPrice = SUM(cartItem.unitPrice * cartItem.quantity)
itemCount = COUNT(cartItem)
```

---

## 7. 에러 처리

| 상황 | HTTP Code | Error Code | Message |
|------|-----------|-----------|---------|
| 수량이 0 이하 | 400 | INVALID_QUANTITY | 수량은 1개 이상이어야 합니다 |
| 재고 초과 | 400 | INSUFFICIENT_STOCK | 선택한 수량이 재고를 초과합니다 |
| 상품 없음 | 404 | PRODUCT_NOT_FOUND | 상품을 찾을 수 없습니다 |
| 장바구니 아이템 없음 | 404 | CART_ITEM_NOT_FOUND | 장바구니 아이템을 찾을 수 없습니다 |
| 장바구니 없음 | 404 | CART_NOT_FOUND | 장바구니를 찾을 수 없습니다 |

---

## 8. 데이터베이스 스키마

### 8.1 Cart 테이블
```sql
CREATE TABLE carts (
  cart_id BIGSERIAL PRIMARY KEY,
  member_id BIGINT REFERENCES members(member_id) ON DELETE CASCADE,
  session_id VARCHAR(100),
  total_price BIGINT DEFAULT 0 CHECK (total_price >= 0),
  item_count INT DEFAULT 0 CHECK (item_count >= 0),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 인덱스
CREATE INDEX idx_cart_member_id ON carts(member_id);
CREATE INDEX idx_cart_session_id ON carts(session_id);
```

### 8.2 CartItem 테이블
```sql
CREATE TABLE cart_items (
  cart_item_id BIGSERIAL PRIMARY KEY,
  cart_id BIGINT NOT NULL REFERENCES carts(cart_id) ON DELETE CASCADE,
  product_id BIGINT NOT NULL REFERENCES products(product_id),
  quantity INT NOT NULL CHECK (quantity > 0),
  unit_price BIGINT NOT NULL CHECK (unit_price >= 0),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 인덱스
CREATE INDEX idx_cart_item_cart_id ON cart_items(cart_id);
CREATE INDEX idx_cart_item_product_id ON cart_items(product_id);

-- 제약: 같은 상품은 한 번만 추가
ALTER TABLE cart_items ADD CONSTRAINT uq_cart_product
  UNIQUE (cart_id, product_id);
```

---

## 9. 개발 순서 (Backend)

1. **B-1**: init_cart.sql (테이블 생성)
2. **B-2**: Cart, CartItem Entity 작성
3. **B-3**: CartResponse, CartItemResponse DTO 작성
4. **B-4**: CartMapper, CartItemMapper, SQL 작성
5. **B-5**: CartService, CartServiceImpl 작성
6. **B-6**: CartController 작성
7. **B-7**: CartServiceTest 작성 (10개 이상 테스트)

---

## 10. 개발 순서 (Frontend)

1. **F-1**: 장바구니 페이지 UI (CartPage, CartItem 컴포넌트)
2. **F-2**: 장바구니 상태 관리 (Zustand 스토어)
3. **F-3**: API 클라이언트 (cart.ts)
4. **F-4**: 상품 상세 페이지 "추가" 기능 연동

---

## 11. 테스트 케이스

### Backend
- 장바구니 조회 (비어있음/아이템 있음)
- 아이템 추가 (신규/기존 상품)
- 아이템 수량 수정
- 아이템 삭제
- 재고 초과 시 에러
- 수량 유효성 검증

### Frontend
- 장바구니 페이지 로드
- 아이템 수량 수정
- 아이템 삭제
- 전체 삭제
- 상품 상세 페이지에서 추가 후 확인
- 반응형 레이아웃

---

**작성일**: 2025-10-28
**버전**: 1.0
