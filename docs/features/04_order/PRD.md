# 주문 관리 기능 PRD

## 1. 기능 개요

사용자가 장바구니 또는 상품상세에서 주문서 화면으로 이동하여 배송지를 입력하고 결제를 진행합니다.
**주문서는 DB에 저장하지 않으며, 결제 승인 API 내에서 주문 데이터를 생성합니다.**
주문 완료 후 마이페이지에서 주문 목록 조회 및 부분취소(상품별)가 가능합니다.

**관련 기능**: 회원 관리(01_member) ✅, 상품 관리(02_product) ✅, 장바구니(03_cart) ✅, 적립금(05_points) ✅, 결제(06_payment) ✅

**주요 변경사항** (2025-10-30):
- 결제 승인 시 orderSheet 데이터 필수 포함
- 주문 생성 시 결제 정보(totalAmount, pointAmount, paymentAmount) 함께 저장
- 포인트 차감 및 재고 감소 모두 결제 승인 단계에서 처리

---

## 2. 요구사항 명세

### FR-1.1 주문서 생성 (조회만, DB 저장 X)

- **우선순위**: P0 (필수)
- **설명**: 장바구니 또는 상품상세에서 주문서 화면 데이터 조회
- **입력**:
  - cartItemIds (선택): 장바구니에서 선택한 아이템 IDs 배열
  - 또는 productId, quantity: 상품상세에서 바로주문
- **출력**:
  - items: 주문 상품 목록 (productId, productName, price, quantity, totalPrice, stock, imageUrl)
  - totalAmount: 상품 총액
  - availablePoints: 사용 가능한 적립금
  - memberInfo: 주문자 정보 (name, phone, address - 자동 입력)
- **검증 규칙**:
  - 재고 확인 (quantity > stock이면 에러)
  - 회원 정보 필수 확인
- **후처리**: 없음 (DB 저장 X, 메모리에만 임시 저장)

**API 명세**:
```
POST /api/orders/sheet
Content-Type: application/json
Authorization: session (memberId)

Request Body (장바구니 선택):
{
  "cartItemIds": [1, 2, 3]
}

또는 Request Body (상품상세 바로주문):
{
  "productId": 1,
  "quantity": 2
}

Response (200):
{
  "timestamp": "2025-10-27T10:00:00.000",
  "code": "0000",
  "message": "주문서 생성 완료",
  "payload": {
    "cartId": null,
    "items": [
      {
        "orderItemId": null,
        "productId": 1,
        "productName": "상품명",
        "price": 50000,
        "quantity": 2,
        "totalPrice": 100000,
        "stock": 50,
        "imageUrl": "/images/product1.jpg"
      }
    ],
    "totalAmount": 150000,
    "availablePoints": 100000000,
    "memberInfo": {
      "memberId": 1,
      "name": "홍길동",
      "phone": "010-1234-5678",
      "address": "서울시 강남구 테헤란로"
    }
  }
}

Error (400):
{
  "timestamp": "2025-10-27T10:00:00.000",
  "code": "E0001",
  "message": "재고가 부족합니다."
}

Error (401):
{
  "code": "E0401",
  "message": "로그인이 필요합니다."
}

Error (404):
{
  "code": "E0002",
  "message": "회원을 찾을 수 없습니다."
}
```

---

### FR-1.2 주문 생성 (결제승인 후 자동 생성)

- **우선순위**: P0 (필수)
- **설명**: 결제 승인 API 내에서 주문 데이터 자동 생성 (post-processing)
- **호출 위치**: PaymentService.approvePayment() 내부
- **입력**:
  - memberId, items, totalAmount, pointAmount, paymentAmount
  - shippingName, shippingPhone, shippingAddress
- **출력**:
  - orderId, orderNumber, totalAmount, pointAmount, paymentAmount
  - orderStatus: 'COMPLETED'
  - items with itemStatus: 'COMPLETED'
  - createdAt
- **검증 규칙**:
  - 재고 확인 (다시 한 번)
  - 적립금 유효성 (0 이상, balance 이하)
  - 최소 결제액 (100원 이상)
- **후처리**:
  - Order, OrderItems 저장
  - PointsService.deductPoints() 호출 (적립금 차감) ← PaymentService에서 호출
  - PointHistory에 USE 기록 ← PointsService에서 기록
  - ProductService.decreaseStock() 호출 (재고 차감) ← PaymentService에서 호출
  - 트랜잭션 처리 필수

**내부 호출 순서**:
```java
// PaymentService.approvePayment() 내에서
1. OrderService.createOrderWithItems(memberId, orderSheetData) → orderId 반환
2. PointsService.deductPoints(memberId, pointAmount) → 포인트 차감
3. ProductService.decreaseStock(items) → 재고 차감
// 이후 PaymentApproveResponse에 orderId 포함
```

---

### FR-2.1 주문 상세 조회

- **우선순위**: P1
- **설명**: 주문 ID로 주문 상세 정보 조회
- **입력**: orderId
- **출력**:
  - orderId, orderNumber, totalAmount, pointAmount, paymentAmount
  - orderStatus, createdAt, updatedAt
  - items: 주문 상품 목록 (itemStatus 포함)
  - shippingInfo: 배송지 정보
- **검증 규칙**: 회원 권한 확인 (자신의 주문만 조회 가능)

**API 명세**:
```
GET /api/orders/{orderId}
Authorization: session (memberId)

Response (200):
{
  "code": "0000",
  "message": "주문 상세 조회 완료",
  "payload": {
    "orderId": 1,
    "orderNumber": "ORD-20251027-001",
    "totalAmount": 150000,
    "pointAmount": 50000,
    "paymentAmount": 100000,
    "orderStatus": "COMPLETED",
    "items": [
      {
        "orderItemId": 1,
        "productId": 1,
        "productName": "상품명",
        "price": 50000,
        "quantity": 2,
        "totalPrice": 100000,
        "itemStatus": "COMPLETED"
      }
    ],
    "shippingInfo": {
      "shippingName": "김수신",
      "shippingPhone": "010-9876-5432",
      "shippingAddress": "서울시 송파구 올림픽로"
    },
    "createdAt": "2025-10-27T10:00:00.000",
    "updatedAt": "2025-10-27T10:00:00.000"
  }
}

Error (404):
{
  "code": "E0002",
  "message": "주문을 찾을 수 없습니다."
}
```

---

### FR-2.2 주문 목록 조회 (마이페이지용)

- **우선순위**: P1
- **설명**: 회원의 주문 목록 조회 (페이징)
- **입력**: memberId (세션), page, size
- **출력**:
  - orders: 주문 목록 배열
  - totalCount: 전체 주문 수
  - page, size, totalPages: 페이징 정보
- **검증 규칙**: 페이지 번호 유효성 (0 이상)

**API 명세**:
```
GET /api/orders?page=0&size=20
Authorization: session (memberId)

Response (200):
{
  "code": "0000",
  "message": "주문 목록 조회 완료",
  "payload": {
    "orders": [
      {
        "orderId": 2,
        "orderNumber": "ORD-20251027-002",
        "totalAmount": 200000,
        "pointAmount": 30000,
        "paymentAmount": 170000,
        "orderStatus": "COMPLETED",
        "items": [
          {
            "orderItemId": 3,
            "productId": 2,
            "productName": "상품2",
            "price": 100000,
            "quantity": 2,
            "totalPrice": 200000,
            "itemStatus": "COMPLETED"
          }
        ],
        "createdAt": "2025-10-27T11:00:00.000"
      }
    ],
    "totalCount": 5,
    "page": 0,
    "size": 20,
    "totalPages": 1
  }
}
```

---

### FR-3.1 주문 부분취소 (상품별)

- **우선순위**: P1
- **설명**: 주문의 특정 상품(orderItem)들을 취소 (전체 취소 X)
- **입력**:
  - orderId
  - orderItemIds: 취소할 상품 IDs 배열
  - cancelReason (선택): 취소 사유
- **출력**: 성공 메시지 + 취소된 아이템 정보
- **검증 규칙**:
  - itemStatus = 'COMPLETED'인 것만 취소 가능
  - 이미 취소된 아이템은 재취소 불가
  - 회원 권한 확인
  - **취소할 상품이 모든 COMPLETED 상품이면 전체취소 API 호출** (Frontend에서 감지)
- **후처리**:
  - order_items.item_status = 'CANCELLED' 업데이트
  - 취소된 아이템 금액 계산
  - **PaymentService.refundPayment() 호출** (카드 먼저, 포인트 나중)
    - PaymentService 내에서 포인트 환불과 카드 환불을 모두 처리
  - OrderHistory에 기록 (별도 테이블 - 향후)

**호출 순서**:
```java
// OrderService.cancelOrderItems() 내에서
1. order_items.item_status = 'CANCELLED' 업데이트
2. 취소 금액 계산 (price × quantity)
3. PaymentService.refundPayment(orderId, refundAmount) 호출
   → PaymentService가 카드/포인트 환불을 모두 처리
```

**API 명세**:
```
POST /api/orders/{orderId}/cancel-items
Content-Type: application/json
Authorization: session (memberId)

Request Body:
{
  "orderItemIds": [1, 2],
  "cancelReason": "상품 불량"
}

Response (200):
{
  "code": "0000",
  "message": "주문 부분취소 완료",
  "payload": {
    "orderId": 1,
    "cancelledItems": [
      {
        "orderItemId": 1,
        "productId": 1,
        "productName": "상품1",
        "price": 50000,
        "quantity": 2,
        "refundAmount": 100000,
        "itemStatus": "CANCELLED"
      }
    ],
    "totalRefundAmount": 100000,
    "refundPoint": 30000,
    "refundPayment": 70000
  }
}

Error (400):
{
  "code": "E0001",
  "message": "이미 취소된 상품입니다."
}

Error (404):
{
  "code": "E0002",
  "message": "주문을 찾을 수 없습니다."
}
```

---

### FR-3.2 주문 전체취소 (모든 상품 취소)

- **우선순위**: P1
- **설명**: 주문의 모든 상품을 한 번에 취소 (INICIS V2 전체취소 API 사용)
- **입력**: orderId
- **출력**: 성공 메시지
- **검증 규칙**:
  - 모든 itemStatus = 'COMPLETED'인 것들만 취소 (CANCELLED는 이미 제외됨)
  - 회원 권한 확인
- **후처리**:
  - 모든 order_items.item_status = 'CANCELLED' 업데이트
  - **PaymentService.totalRefundPayment() 호출** (INICIS V2 API)
    - 모든 카드 결제액 환불 (INICIS V2 total cancel API 호출)
    - 모든 적립금 환불
  - PaymentRefundHistory에 기록

**호출 순서**:
```java
// OrderService.cancelOrderAll() 내에서
1. 모든 order_items.item_status = 'CANCELLED' 업데이트
2. PaymentService.totalRefundPayment(orderId) 호출
   → PaymentService가 INICIS V2 total cancel + 포인트 환불을 모두 처리
```

**Frontend 자동 감지**:
- 취소 팝업에서 "취소할 상품이 모두 선택되었을 때" 자동으로 이 API 호출
- 사용자는 일부/전체 구분 없이 체크박스만 선택 후 확인 클릭
- Frontend에서 자동 감지하여 적절한 API 호출

**API 명세**:
```
POST /api/orders/{orderId}/cancel-all
Content-Type: application/json
Authorization: session (memberId)

Request Body: (없음)

Response (200):
{
  "code": "0000",
  "message": "주문 전체취소 완료"
}

Error (400):
{
  "code": "E0001",
  "message": "이미 취소된 상품이 포함되어 있습니다."
}

Error (404):
{
  "code": "E0002",
  "message": "주문을 찾을 수 없습니다."
}

Error (500):
{
  "code": "E0003",
  "message": "환불 처리 중 오류가 발생했습니다."
}
```

---

## 3. 기술 사양

### 3.1 데이터 모델

#### orders 테이블
```
- order_id (BIGSERIAL PK)
- order_number (VARCHAR(50) UNIQUE NOT NULL) - ORD-YYYYMMDD-NNN 형식
- member_id (BIGINT NOT NULL FK → members)
- total_amount (BIGINT NOT NULL) - 상품 총액
- point_amount (BIGINT NOT NULL DEFAULT 0) - 사용한 적립금
- payment_amount (BIGINT NOT NULL) - 최종 결제액 (= total_amount - point_amount)
- order_status (VARCHAR(20) NOT NULL) - 'COMPLETED', 'CANCELLED'
- shipping_name (VARCHAR(50) NOT NULL) - 수령인 이름
- shipping_phone (VARCHAR(20) NOT NULL) - 수령인 전화번호
- shipping_address (VARCHAR(255) NOT NULL) - 배송지 주소
- created_at (TIMESTAMP DEFAULT CURRENT_TIMESTAMP)
- updated_at (TIMESTAMP DEFAULT CURRENT_TIMESTAMP)

Indexes:
- member_id (주문 목록 조회 성능)
- order_status, created_at DESC (상태별 조회)
- order_number (빠른 조회)

Constraints:
- payment_amount >= 0
- total_amount > 0
- point_amount <= total_amount
```

#### order_items 테이블
```
- order_item_id (BIGSERIAL PK)
- order_id (BIGINT NOT NULL FK → orders ON DELETE CASCADE)
- product_id (BIGINT NOT NULL FK → products)
- product_name (VARCHAR(200) NOT NULL) - 주문 시점 상품명
- price (BIGINT NOT NULL) - 주문 시점 단가
- quantity (INT NOT NULL) - 수량
- item_status (VARCHAR(20) NOT NULL DEFAULT 'COMPLETED') - 'COMPLETED', 'CANCELLED' (부분취소용)
- created_at (TIMESTAMP DEFAULT CURRENT_TIMESTAMP)
- updated_at (TIMESTAMP DEFAULT CURRENT_TIMESTAMP)

Indexes:
- order_id (같은 주문의 items 조회)
- product_id (상품별 분석)

Constraints:
- quantity > 0
```

---

## 4. 에러 정의

| 에러코드 | HTTP 상태 | 메시지 | 원인 |
|---------|----------|--------|------|
| E0001 | 400 | 재고가 부족합니다. | 주문 수량 > 상품 재고 |
| E0001 | 400 | 이미 취소된 상품입니다. | 부분취소 시 item_status = 'CANCELLED' |
| E0001 | 400 | 유효하지 않은 페이지 번호입니다. | 페이지 < 0 |
| E0001 | 400 | 유효하지 않은 주문서 데이터입니다. | cartItemIds 또는 productId 모두 없음 |
| E0001 | 400 | 최소 결제액(100원)을 넘지 못합니다. | payment_amount < 100 |
| E0002 | 404 | 주문을 찾을 수 없습니다. | 존재하지 않는 orderId |
| E0002 | 404 | 회원을 찾을 수 없습니다. | 존재하지 않는 memberId |
| E0002 | 404 | 상품을 찾을 수 없습니다. | 존재하지 않는 productId |
| E0401 | 401 | 로그인이 필요합니다. | 세션 없음 (memberId null) |
| E0401 | 401 | 접근 권한이 없습니다. | 다른 사용자의 주문 조회/취소 시도 |

---

## 5. 비즈니스 규칙

### 5.1 주문 금액 계산
```
총액 = 상품1(가격 × 수량) + 상품2(가격 × 수량) + ...
사용 적립금 = 고객이 입력한 값 (0 이상 보유액 이하)
결제액 = 총액 - 사용 적립금
조건: 결제액 >= 100원 (최소 결제액)
```

### 5.2 주문번호 생성
```
형식: ORD-YYYYMMDD-NNN (예: ORD-20251027-001)
생성: INSERT 시점에 시퀀스 또는 UUID 기반
특성: UNIQUE 제약으로 중복 방지
```

### 5.3 부분취소 규칙
```
- orderItem 단위로만 취소 가능 (전체 주문 취소 X)
- 취소 상품의 item_status = 'CANCELLED'로 업데이트
- 이미 CANCELLED인 상품은 재취소 불가
- 취소 금액 자동 계산: 상품가격 × 수량

환불 처리:
1. 적립금 부분: PointsService.refundPoints() 호출
   - 환불액 = (사용적립금 / 총액) × 취소금액
2. 결제금액 부분: PaymentService에서 PG 취소 API 호출
   - 환불액 = (결제액 / 총액) × 취소금액
```

### 5.4 재고 관리
```
- 주문서 생성 시: 재고 확인 (조회만)
- 주문 생성 시: 재고 재확인 (결제승인 직전)
- 재고 차감: 결제승인 완료 후 (PaymentService에서 처리)
  - ProductService.decreaseStock(productId, quantity)
```

---

## 6. 통합 시나리오

### 시나리오 1: 장바구니에서 주문
```
1. 사용자가 장바구니의 일부 상품 선택
2. "주문하기" 클릭
   - FO: POST /api/orders/sheet { cartItemIds: [1, 2] }
   - BE: cartItems 조회 → 재고 확인 → OrderSheetResponse 반환
3. 주문서 화면 표시
   - 주문 상품 확인
   - 배송지 입력 (기본값: 회원 정보)
   - 적립금 입력 (사용 가능: 1억원)
   - 결제 방법 선택 (포인트, 신용카드, 혼합)
   - 최종 결제액 계산 (실시간)
4. "결제하기" 클릭
   - FO: POST /api/payments/ready { 주문 정보 }
   - BE: PaymentService.readyPayment() 호출 → PG 위젯 설정 반환
5. PG 결제 완료 (사용자가 카드 입력)
   - FO: POST /api/payments/approve { 결제 정보 }
   - BE: PaymentService.approvePayment() 호출
     1. OrderService.createOrderWithItems() 호출 (주문 생성)
     2. PointsService.deductPoints() 호출 (포인트 차감)
     3. ProductService.decreaseStock() 호출 (재고 차감)
6. 주문 완료 페이지 표시
   - orderId, 주문번호, 결제액, 적립금 사용액 표시
```

### 시나리오 2: 상품상세에서 바로주문
```
1. 상품상세 페이지에서 수량 선택 후 "바로 주문하기"
2. FO: POST /api/orders/sheet { productId: 1, quantity: 2 }
3. 이후는 시나리오 1과 동일 (결제 방법 선택부터)
```

### 시나리오 3: 마이페이지에서 부분취소
```
1. 마이페이지 → 주문 목록 조회
   - GET /api/orders?page=0&size=20
2. 특정 주문 클릭 → 주문 상세 보기
   - GET /api/orders/{orderId}
3. 상품별 취소 버튼 클릭
   - 취소할 상품 선택 (체크박스)
   - 취소 사유 입력 (선택)
4. "취소 확인" 클릭
   - FO: POST /api/orders/{orderId}/cancel-items { orderItemIds: [1] }
5. 부분취소 처리
   - BE: OrderService.cancelOrderItems() 호출
     1. item_status = 'CANCELLED' 업데이트
     2. 환불액 계산
     3. PaymentService.refundPayment(orderId, refundAmount) 호출
        → PaymentService가 카드/포인트 환불을 모두 처리:
        - 카드 환불 우선 (min(카드금액, 환불액))
        - 포인트 환불 후 (남은 환불액만)
6. 성공 메시지 + 취소된 주문 상세 재표시
```

### 시나리오 4: 마이페이지에서 전체취소 (모든 상품 취소)
```
1. 마이페이지 → 주문 목록 조회
   - GET /api/orders?page=0&size=20
2. 특정 주문 클릭 → 주문 상세 보기
   - GET /api/orders/{orderId}
3. 상품별 취소 버튼 클릭
   - 취소할 상품 선택 (체크박스)
   - 취소 사유는 입력하지 않음 (선택사항)
4. **모든 상품을 선택** → Frontend가 자동 감지
   - 모달 헤더 변경: "주문 부분취소" → "주문 전체취소"
   - 확인 버튼 텍스트 변경: "부분취소 확인" → "전체취소 확인"
5. "전체취소 확인" 클릭
   - FO: POST /api/orders/{orderId}/cancel-all (자동 선택된 API)
6. 전체취소 처리
   - BE: OrderService.cancelOrderAll() 호출
     1. 모든 order_items.item_status = 'CANCELLED' 업데이트
     2. PaymentService.totalRefundPayment(orderId) 호출
        → PaymentService가 INICIS V2 total cancel + 포인트 환불을 모두 처리:
        - 카드 환불: INICIS V2 total cancel API 호출
        - 포인트 환불: PointsService.refundPoints() 호출
7. 성공 메시지 + 취소된 주문 상세 재표시
```

**Frontend 자동 감지 로직**:
```typescript
// OrderItemCancelModal.tsx에서
const isAllItemsSelected =
  selectedItems.size > 0 &&
  selectedItems.size === cancellableItems.length

if (isAllItemsSelected) {
  // 전체취소 API 호출
  await cancelOrderAll(orderId)
} else {
  // 부분취소 API 호출
  await cancelOrderItems(orderId, { orderItemIds, cancelReason })
}
```

---

## 7. 우선순위 및 일정

| 기능 | 우선순위 | 상태 | 예상기간 |
|------|---------|------|---------|
| FR-1.1 주문서 생성 | P0 | ✅ 완료 | - |
| FR-1.2 주문 생성 | P0 | ✅ 완료 | - |
| FR-2.1 주문 상세 조회 | P1 | ✅ 완료 | - |
| FR-2.2 주문 목록 조회 | P1 | ✅ 완료 | - |
| FR-3.1 부분취소 | P1 | ✅ 완료 | - |
| FR-3.2 전체취소 | P1 | ✅ 완료 | - |

---

**최종 수정일**: 2025-11-03
**버전**: 1.1

### 변경 이력
- **2025-11-03**: FR-3.2 전체취소 기능 추가 + Frontend 자동 감지 로직 구현
