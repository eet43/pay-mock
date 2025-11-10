# 상품 관리 기능 PRD (Product Requirements Document)

## 문서 정보

- **버전**: 1.0
- **기능명**: 상품 관리 (Product Management)
- **범위**: 상품 정보 관리 및 조회

---

## 1. 기능 개요

본 기능은 쇼핑몰의 상품을 관리하고 사용자가 상품을 조회할 수 있는 기능을 제공합니다.

### 1.1 목표

- 상품 정보의 체계적인 관리 (CRUD)
- 사용자에게 상품 정보 조회 기능 제공
- 장바구니, 주문 기능의 기반 데이터 제공

### 1.2 범위

#### 포함 범위

- 상품 기본 정보 관리 (상품명, 가격, 재고, 설명, 이미지)
- 상품 목록 조회 (페이징, 정렬)
- 상품 상세 조회

#### 제외 범위

- 상품 카테고리 분류
- 상품 리뷰/평점
- 상품 검색 (필터링)
- 상품 추천
- 관리자 상품 관리 페이지

---

## 2. 기능 요구사항

### 2.1 상품 기본 정보

#### FR-2.1.1 상품 속성

상품이 가져야 할 필수 속성:

| 속성명        | 타입         | 설명            | 필수 | 예시                |
| ------------- | ------------ | --------------- | ---- | ------------------- |
| `productId`   | BIGINT       | 상품 고유 ID    | O    | 1                   |
| `productName` | VARCHAR(200) | 상품명          | O    | "노트북"            |
| `price`       | BIGINT       | 상품 가격 (원)  | O    | 1500000             |
| `stock`       | INT          | 재고 수량       | O    | 10                  |
| `description` | TEXT         | 상품 설명       | X    | "고성능 노트북"     |
| `imageUrl`    | VARCHAR(500) | 상품 이미지 URL | X    | "https://..."       |
| `createdAt`   | TIMESTAMP    | 생성일시        | O    | 2025-10-28 10:00:00 |

#### FR-2.1.2 상품 상태

- **활성**: 일반적인 상품 (판매 가능)
- 상품의 활성/비활성 상태는 현재 미구현 (향후 확장)

---

## 3. API 명세

### 3.1 상품 목록 조회

#### GET /api/products

**설명**: 상품 목록을 페이징과 함께 조회합니다.

**쿼리 파라미터**:

| 파라미터 | 타입   | 필수 | 기본값           | 설명                                             |
| -------- | ------ | ---- | ---------------- | ------------------------------------------------ |
| `page`   | INT    | X    | 0                | 페이지 번호 (0부터 시작)                         |
| `size`   | INT    | X    | 20               | 페이지당 상품 개수                               |
| `sort`   | STRING | X    | `createdAt,desc` | 정렬 기준 (`productId`, `price`, `createdAt` 등) |

**응답 성공 (200 OK)**:

```json
{
  "code": "0000",
  "message": "상품 목록 조회 완료",
  "payload": {
    "products": [
      {
        "productId": 1,
        "productName": "노트북",
        "price": 1500000,
        "stock": 10,
        "description": "고성능 노트북",
        "imageUrl": "https://example.com/image1.jpg",
        "createdAt": "2025-10-28T10:00:00"
      },
      {
        "productId": 2,
        "productName": "마우스",
        "price": 30000,
        "stock": 100,
        "description": "무선 마우스",
        "imageUrl": "https://example.com/image2.jpg",
        "createdAt": "2025-10-28T09:00:00"
      }
    ],
    "totalCount": 50,
    "page": 0,
    "size": 20,
    "totalPages": 3
  }
}
```

**응답 실패 (400 Bad Request)**:

```json
{
  "code": "E0001",
  "message": "유효하지 않은 페이지 번호입니다.",
  "payload": null
}
```

---

### 3.2 상품 상세 조회

#### GET /api/products/{productId}

**설명**: 특정 상품의 상세 정보를 조회합니다.

**경로 파라미터**:

| 파라미터    | 타입   | 설명    |
| ----------- | ------ | ------- |
| `productId` | BIGINT | 상품 ID |

**응답 성공 (200 OK)**:

```json
{
  "code": "0000",
  "message": "상품 상세 조회 완료",
  "payload": {
    "productId": 1,
    "productName": "노트북",
    "price": 1500000,
    "stock": 10,
    "description": "고성능 노트북, 최신 사양",
    "imageUrl": "https://example.com/image1.jpg",
    "createdAt": "2025-10-28T10:00:00"
  }
}
```

**응답 실패 - 상품 없음 (404 Not Found)**:

```json
{
  "code": "E0002",
  "message": "상품을 찾을 수 없습니다.",
  "payload": null
}
```

---

## 4. 데이터베이스 설계

### 4.1 products 테이블

```sql
CREATE TABLE products (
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

-- 인덱스
CREATE INDEX idx_products_created_at ON products(created_at DESC);
CREATE INDEX idx_products_price ON products(price);
```

### 4.2 테이블 설명

| 컬럼           | 타입         | 제약조건                  | 설명                     |
| -------------- | ------------ | ------------------------- | ------------------------ |
| `product_id`   | BIGSERIAL    | PK                        | 상품 고유 ID (자동 증가) |
| `product_name` | VARCHAR(200) | NOT NULL                  | 상품명                   |
| `price`        | BIGINT       | NOT NULL, >= 0            | 상품 가격 (원)           |
| `stock`        | INT          | NOT NULL, >= 0, DEFAULT 0 | 재고 수량                |
| `description`  | TEXT         | NULL                      | 상품 설명                |
| `image_url`    | VARCHAR(500) | NULL                      | 상품 이미지 URL          |
| `created_at`   | TIMESTAMP    | DEFAULT CURRENT_TIMESTAMP | 생성일시                 |

---

## 5. 비즈니스 규칙

### 5.1 상품 조회 규칙

#### BR-2.1: 페이징 규칙

- **기본 페이지 크기**: 20건
- **최대 페이지 크기**: 100건
- **페이지 번호**: 0부터 시작 (0-based indexing)
- **유효성 검증**:
  - `page >= 0`
  - `size > 0 && size <= 100`
  - 유효하지 않은 경우: 400 Bad Request

#### BR-2.2: 상품 노출 규칙

- 모든 활성 상품만 사용자에게 노출
- 현재 버전에서는 모든 상품이 활성 상태 (soft delete 미지원)

#### BR-2.3: 재고 표시

- 재고 수량은 그대로 표시 (재고 부족 경고 없음)
- 장바구니/주문 시 재고 검증 (별도 기능)

---

## 6. 에러 케이스

### 6.1 에러 코드 정의

| 에러 코드 | HTTP 상태 | 메시지                           | 원인                    |
| --------- | --------- | -------------------------------- | ----------------------- |
| E0000     | 500       | 서버 오류가 발생했습니다.        | 예상치 못한 서버 에러   |
| E0001     | 400       | 유효하지 않은 페이지 번호입니다. | page < 0 또는 size <= 0 |
| E0002     | 404       | 상품을 찾을 수 없습니다.         | 해당 productId 없음     |

### 6.2 에러 시나리오

#### 시나리오 1: 잘못된 페이지 파라미터

**요청**: GET /api/products?page=-1&size=20

**응답**: 400 Bad Request

```json
{
  "code": "E0001",
  "message": "유효하지 않은 페이지 번호입니다.",
  "payload": null
}
```

#### 시나리오 2: 존재하지 않는 상품 조회

**요청**: GET /api/products/999999

**응답**: 404 Not Found

```json
{
  "code": "E0002",
  "message": "상품을 찾을 수 없습니다.",
  "payload": null
}
```

---

## 7. 샘플 데이터

개발 및 테스트를 위한 샘플 상품 데이터:

```sql
INSERT INTO products (product_name, price, stock, description, image_url)
VALUES
  ('노트북', 1500000, 10, '고성능 노트북, 최신 사양', 'https://example.com/notebook.jpg'),
  ('마우스', 30000, 100, '무선 마우스, 편안한 그립감', 'https://example.com/mouse.jpg'),
  ('키보드', 80000, 50, '기계식 키보드, 청축 스위치', 'https://example.com/keyboard.jpg'),
  ('모니터', 300000, 15, '4K UHD 모니터, 27인치', 'https://example.com/monitor.jpg'),
  ('헤드폰', 200000, 25, '무선 헤드폰, 노이즈 캔슬링', 'https://example.com/headphone.jpg');
```

---

## 8. 향후 확장 계획

### 8.1 단기 (Phase 2)

- [ ] 상품 카테고리 분류
- [ ] 상품 상태 관리 (활성/비활성, Soft Delete)
- [ ] 상품 할인/프로모션
- [ ] 상품 정렬 옵션 확대 (인기도, 가격대 등)

### 8.2 중기 (Phase 3)

- [ ] 상품 검색 기능 (Full-Text Search)
- [ ] 상품 필터링 (가격대, 재고 여부 등)
- [ ] 상품 리뷰 및 평점
- [ ] 상품 추천 알고리즘

### 8.3 장기 (Phase 4)

- [ ] 상품 이미지 다중 업로드
- [ ] 상품 옵션 (색상, 사이즈 등)
- [ ] 사용자 위시리스트
- [ ] 가격 변동 이력 추적

---

**최종 수정일**: 2025-10-28
**버전**: 1.0
