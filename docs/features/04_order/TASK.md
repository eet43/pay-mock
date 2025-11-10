# 주문서 관리 기능 개발 TASK

## 📋 개요

사용자가 장바구니 또는 상품상세에서 바로 주문서 화면으로 이동하여 배송지 정보를 입력하고 결제를 진행합니다.
**주문서는 DB에 저장하지 않으며, 결제 승인 API 내에서 주문 데이터를 생성합니다.**

**선행 작업**: 회원 관리 ✅, 상품 관리 ✅, 장바구니 ✅
**참고 문서**:
- docs/CLAUDE.md
- docs/features/04_order/PRD.md
- docs/api-guide.md
- docs/conventions/api/x2bee-convention.md
- docs/conventions/sql/sql-convention.md
- docs/fo-guide.md
---

## 🎯 Backend 개발 작업

### Task B-1: 데이터베이스 스키마 생성

**설명**: orders, order_items 테이블 생성

**산출물**:
- src/main/resources/db/init_order.sql (SQL 스크립트)

**작업 항목**:
- [ ] orders 테이블 생성
  - `order_id` BIGSERIAL PK
  - `order_number` VARCHAR(50) UNIQUE NOT NULL
  - `member_id` BIGINT NOT NULL FK → members
  - `total_amount` BIGINT NOT NULL (상품 총액)
  - `point_amount` BIGINT NOT NULL DEFAULT 0 (사용 적립금)
  - `payment_amount` BIGINT NOT NULL (최종 결제액)
  - `order_status` VARCHAR(20) NOT NULL ('COMPLETED', 'CANCELLED')
  - `shipping_name` VARCHAR(50) NOT NULL
  - `shipping_phone` VARCHAR(20) NOT NULL
  - `shipping_address` VARCHAR(255) NOT NULL
  - `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
  - `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP

- [ ] order_items 테이블 생성
  - `order_item_id` BIGSERIAL PK
  - `order_id` BIGINT NOT NULL FK → orders (CASCADE DELETE)
  - `product_id` BIGINT NOT NULL FK → products
  - `product_name` VARCHAR(200) NOT NULL
  - `price` BIGINT NOT NULL
  - `quantity` INT NOT NULL
  - `item_status` VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' ('COMPLETED', 'CANCELLED') - 부분취소용
  - `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
  - `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP

- [ ] 인덱스 생성
  - orders: member_id, order_status, created_at DESC
  - order_items: order_id, product_id

- [ ] CHECK 제약 조건 (payment_amount >= 0, total_amount > 0)
- [ ] SQL 컨벤션 준수

**참고**:
- docs/conventions/sql/sql-convention.md

---

### Task B-2: Entity 클래스 작성

**설명**: Order, OrderItem 엔티티 작성

**산출물**:
- src/main/java/com/payment/api/app/entity/Order.java
- src/main/java/com/payment/api/app/entity/OrderItem.java

**작업 항목**:
- [ ] Order Entity 작성
  - @Alias("Order"), @Getter, @Builder, @NoArgsConstructor, @AllArgsConstructor
  - serialVersionUID = 1L
  - Fields: orderId, orderNumber, memberId, totalAmount, pointAmount, paymentAmount, orderStatus, shippingName, shippingPhone, shippingAddress, createdAt, updatedAt
  - List<OrderItem> orderItems (관계)

- [ ] OrderItem Entity 작성
  - @Alias("OrderItem"), @Getter, @Builder, @NoArgsConstructor, @AllArgsConstructor
  - serialVersionUID = 1L
  - Fields: orderItemId, orderId, productId, productName, price, quantity, itemStatus, createdAt, updatedAt

- [ ] Validation 어노테이션 추가 (필요 시)

**참고**:
- docs/api-guide.md (Lombok & Builder 패턴)
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-3: Request/Response DTO 작성

**설명**: 주문서 관련 Request/Response DTO 작성

**산출물**:
- src/main/java/com/payment/api/app/dto/request/order/CreateOrderSheetRequest.java
- src/main/java/com/payment/api/app/dto/request/order/CancelOrderItemRequest.java
- src/main/java/com/payment/api/app/dto/response/order/OrderSheetResponse.java
- src/main/java/com/payment/api/app/dto/response/order/OrderItemResponse.java
- src/main/java/com/payment/api/app/dto/response/order/OrderResponse.java

**작업 항목**:
- [ ] CreateOrderSheetRequest DTO 작성
  - `List<Long> cartItemIds` (선택한 장바구니 아이템 IDs)
  - 또는 `Long productId, Integer quantity` (상품상세에서 바로 주문)
  - @Builder, serialVersionUID = 1L

- [ ] CancelOrderItemRequest DTO 작성 (부분취소용)
  - `List<Long> orderItemIds` (취소할 order_item IDs)
  - `String cancelReason` (선택사항)
  - @Builder, serialVersionUID = 1L

- [ ] OrderSheetResponse DTO 작성 (주문서 화면용 - DB 저장 X)
  - `Long cartId` (또는 identifier)
  - `List<OrderItemResponse> items` (상품 목록)
  - `Long totalAmount` (상품 총액)
  - `Long availablePoints` (사용 가능 적립금)
  - `MemberInfo member` (주문자 정보 자동 입력)
  - `@Builder, @Alias, serialVersionUID = 1L`

- [ ] OrderItemResponse DTO 작성
  - `Long orderItemId` (부분취소 시 필요)
  - `Long productId`, `String productName`, `Long price`, `Integer quantity`, `Long totalPrice`, `Integer stock`, `String imageUrl`
  - `String itemStatus` (COMPLETED, CANCELLED)
  - @Builder, @Alias, serialVersionUID = 1L

- [ ] OrderResponse DTO 작성 (주문 완료 후)
  - `Long orderId`, `String orderNumber`, `Long totalAmount`, `Long pointAmount`, `Long paymentAmount`, `String orderStatus`, `LocalDateTime createdAt`
  - `List<OrderItemResponse> items`
  - @Builder, @Alias, serialVersionUID = 1L

- [ ] @Schema 어노테이션 추가 (Swagger)

**참고**:
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-4: Mapper 인터페이스 및 SQL 작성

**설명**: MyBatis Mapper 인터페이스 및 XML 작성

**산출물**:
- src/main/java/com/payment/api/app/repository/order/OrderMapper.java
- src/main/java/com/payment/api/app/repository/order/OrderItemMapper.java
- src/main/resources/mapper/order/OrderMapper.xml
- src/main/resources/mapper/order/OrderItemMapper.xml

**작업 항목**:
- [ ] OrderMapper 인터페이스 작성
  - `void insertOrder(Order order)` (주문 생성 - 결제승인 내에서)
  - `Order selectById(Long orderId)` (주문 상세 조회)
  - `List<Order> selectByMemberId(Long memberId, int offset, int limit)` (주문 목록)
  - `Long countByMemberId(Long memberId)` (주문 개수)
  - `void updateStatus(Long orderId, String status)` (상태 업데이트)
  - `String selectOrderNumberForLocking(Long orderId)` (order_number 조회 - 동시성 처리용)

- [ ] OrderItemMapper 인터페이스 작성
  - `void insertOrderItem(OrderItem orderItem)` (주문 아이템 생성)
  - `List<OrderItem> selectByOrderId(Long orderId)` (주문 아이템 조회)
  - `void updateItemStatus(Long orderItemId, String status)` (부분취소 - 상품별 상태 업데이트)
  - `OrderItem selectById(Long orderItemId)` (orderItem 상세 조회)

- [ ] OrderMapper.xml 작성
  - insertOrder: auto-increment order_number 처리
  - selectById: LEFT JOIN order_items
  - selectByMemberId: pagination, ORDER BY created_at DESC
  - countByMemberId
  - updateStatus: UPDATE orders SET order_status, updated_at
  - selectOrderNumberForLocking: SELECT order_number FOR UPDATE (동시성 처리)
  - /* Mapper.methodName */ 주석 추가

- [ ] OrderItemMapper.xml 작성
  - insertOrderItem, selectByOrderId, selectById
  - updateItemStatus: UPDATE order_items SET item_status, updated_at WHERE order_item_id = ?
  - /* Mapper.methodName */ 주석 추가

- [ ] SQL 컨벤션 준수

**주의사항**:
- order_number는 자동 생성 (예: ORD-20251024-001)
- INSERT 시 SELECT 문으로 sequence 관리 또는 UUID 사용
- ResultMap 구성 (snake_case ↔ camelCase 매핑)
- item_status로 부분취소 구현

**참고**:
- docs/conventions/api/x2bee-convention.md (5. Mapper 작성)
- docs/conventions/sql/sql-convention.md

---

### Task B-5: Service 인터페이스 및 구현 작성

**설명**: 주문서 및 주문 비즈니스 로직 구현

**산출물**:
- src/main/java/com/payment/api/app/service/order/OrderService.java (인터페이스)
- src/main/java/com/payment/api/app/service/order/OrderServiceImpl.java (구현)

**작업 항목**:
- [x] OrderService 인터페이스 정의
  - `OrderSheetResponse createOrderSheet(Long memberId, CreateOrderSheetRequest request)` (주문서 조회만 - DB 저장 X)
  - `OrderResponse createOrderWithItems(Long memberId, CreateOrderRequest request)` (주문 생성 + OrderItems - 결제승인 내에서 호출)
  - `OrderResponse getOrder(Long orderId)` (주문 상세 조회)
  - `List<OrderResponse> getOrdersByMember(Long memberId, int page, int size)` (주문 목록)
  - `OrderListResponse getOrdersByMemberWithPaging(Long memberId, int page, int size)` (주문 목록 + 페이징 정보)
  - `void cancelOrderItems(Long orderId, CancelOrderItemRequest request)` (부분취소 - 상품별)

- [x] OrderServiceImpl 구현 클래스 작성
  - @Service, @Slf4j, @RequiredArgsConstructor, @Transactional

- [x] createOrderSheet() 메서드 구현
  - 장바구니 또는 상품 정보 조회 (DB 조회)
  - 재고 확인
  - 회원 정보 조회 (적립금 포함)
  - **DB에 저장하지 않음** (메모리에만 임시 저장)
  - OrderSheetResponse 반환
  - 트랜잭션 불필요 (읽기 전용)

- [x] createOrderWithItems() 메서드 구현
  - **결제승인 API 내에서만 호출됨**
  - 주문서 데이터 받음 (주문자, 배송지, 상품, 적립금)
  - order_number 생성 (sequence 또는 UUID)
  - Order 엔티티 생성 및 저장
  - OrderItem들 저장 (item_status = 'COMPLETED')
  - @Transactional 필수 (원자성 보장)
  - OrderResponse 반환

- [x] getOrder() 메서드 구현
  - orderId로 주문 상세 조회
  - order_items 함께 로드 (item_status 포함)

- [x] getOrdersByMember() 메서드 구현
  - memberId로 주문 목록 조회
  - 페이징 처리 (offset, limit)

- [x] getOrdersByMemberWithPaging() 메서드 구현 (NEW)
  - memberId로 주문 목록 조회
  - 페이징 처리 (offset, limit)
  - totalCount 조회 및 totalPages 계산
  - OrderListResponse 반환 (page 정보 포함)

- [x] cancelOrderItems() 메서드 구현
  - orderItemIds 목록으로 부분취소
  - 각 orderItem의 item_status = 'CANCELLED'로 업데이트
  - 취소된 아이템들의 금액 계산
  - PaymentService.refundPayment() 호출
    - 카드 환불 우선
    - 적립금 환불 (남은 금액)

- [x] 로깅 추가 (log.debug, log.info)
- [x] Builder 패턴으로 객체 생성
- [x] @Transactional 어노테이션 적용 (CUD 작업)

**주의사항**:
- createOrderSheet()는 읽기 전용 (트랜잭션 불필요)
- createOrderWithItems()는 결제승인 내에서만 호출됨
- @Transactional(propagation = Propagation.REQUIRED) 필수
- order_number 충돌 방지 (UNIQUE 제약)
- 부분취소는 orderItem 단위 (상품별)
- 주문서와 실제 주문 분리
- cancelOrderItems()에서 PaymentService.refundPayment() 호출 필수

**참고**:
- docs/conventions/api/x2bee-convention.md (4. 서비스 작성)

---

### Task B-6: Controller 작성

**설명**: 주문서 및 주문 HTTP API 엔드포인트 구현

**산출물**:
- src/main/java/com/payment/api/app/controller/order/OrderController.java

**작업 항목**:
- [x] OrderController 작성
  - @RestController, @RequestMapping("/orders"), @Slf4j, @RequiredArgsConstructor
  - @Tag(name = "주문 관리", description = "주문서 및 주문 API")

- [x] POST /api/orders/sheet (주문서 생성 - 조회만)
  - CreateOrderSheetRequest 받음
  - createOrderSheet() 호출
  - OrderSheetResponse 반환
  - SessionUtils.getMemberIdRequired()로 memberId 추출
  - 에러 처리: 400 Bad Request, 404 Not Found
  - **DB에 저장하지 않음**

- [x] GET /api/orders/{orderId} (주문 상세 조회)
  - getOrder() 호출
  - OrderResponse 반환
  - 에러 처리: 404 Not Found

- [x] GET /api/orders (주문 목록 조회 - 마이페이지용)
  - @RequestParam int page, size
  - getOrdersByMemberWithPaging() 호출
  - OrderListResponse 반환 (페이징 정보 포함)
  - SessionUtils.getMemberIdRequired()로 memberId 추출

- [x] POST /api/orders/{orderId}/cancel-items (부분취소 - 상품별)
  - CancelOrderItemRequest 받음 (orderItemIds)
  - cancelOrderItems() 호출
  - 성공 메시지 반환
  - 에러 처리: 404 Not Found, 400 Bad Request (이미 취소됨)
  - **PG 취소 로직은 별도 Payment 서비스에서 처리**

- [x] Response<T> 객체로 응답 래핑
- [x] @Operation, @ApiResponses 어노테이션 추가 (Swagger)
- [x] 로깅 추가 (log.debug)
- [x] SessionUtils 사용 (하드코딩된 memberId 제거)

**주의사항**:
- POST /api/orders (주문 생성) 엔드포인트는 없음
- 주문 생성은 Payment 승인 API 내에서 처리됨
- 취소는 부분취소 (상품별)
- 세션 관리는 SessionUtils 유틸리티 사용

**참고**:
- docs/conventions/api/x2bee-convention.md (3. 컨트롤러 작성)
- SessionUtils: com.payment.api.app.util.SessionUtils

---

### Task B-7: 단위 테스트 작성

**설명**: OrderService 레이어 단위 테스트

**산출물**:
- src/test/java/com/payment/api/app/service/order/OrderServiceTest.java

**작업 항목**:
- [ ] OrderServiceTest 클래스 작성
  - @ExtendWith(MockitoExtension.class)
  - @Mock OrderMapper, OrderItemMapper, CartItemMapper, ProductMapper, PointsMapper
  - @InjectMocks OrderServiceImpl

- [ ] TC-1: 주문서 생성 (장바구니 선택)
  - cartItemIds=[1, 2, 3]으로 요청
  - 장바구니 아이템 3개 조회
  - OrderSheetResponse 반환 확인
  - DB 저장 X 확인

- [ ] TC-2: 주문서 생성 (상품상세 바로주문)
  - productId=1, quantity=2
  - 상품 정보 조회
  - OrderSheetResponse 반환 확인

- [ ] TC-3: 주문 생성 (결제승인 후)
  - CreateOrderRequest로 주문 생성
  - Order, OrderItems 저장 확인
  - order_number 생성 확인
  - item_status = 'COMPLETED' 확인

- [ ] TC-4: 주문 상세 조회
  - orderId=1로 조회
  - OrderResponse + order_items 반환 확인

- [ ] TC-5: 주문 목록 조회 (페이징)
  - memberId=1, page=0, size=20
  - 주문 5개 조회, totalCount=50 확인

- [ ] TC-6: 부분취소 (상품별)
  - orderId=1, orderItemIds=[1, 2]
  - item_status='CANCELLED' 업데이트 확인

- [ ] TC-7: 재고 초과 시 에러
  - quantity > stock
  - assertThrows(IllegalArgumentException.class)

- [ ] given-when-then 패턴 사용
- [ ] assertEquals, assertThrows, verify 검증

**참고**:
- docs/api-guide.md (테스트 코드 섹션)

---

## 🎯 Frontend 개발 작업

### Task F-1: 주문서 페이지 UI

**설명**: 주문서 화면 구현 (배송지 입력, 상품 확인, 적립금 사용)

**산출물**:
- app/checkout/page.tsx
- app/components/checkout/OrderSheet.tsx
- app/components/checkout/ShippingForm.tsx
- app/components/checkout/OrderSummary.tsx

**작업 항목**:
- [ ] CheckoutPage 컴포넌트 작성
  - 'use client' 선언
  - URL 쿼리 파라미터 또는 상태로 주문서 데이터 수신
  - useEffect로 주문서 초기화 (POST /api/orders/sheet)
  - 로딩/에러 상태 표시
  - 로그인하지 않은 경우 리다이렉트

- [ ] OrderSheet 컴포넌트 작성
  - 주문자 정보 표시 (자동 입력)
  - 배송지 입력 폼
  - 주문 상품 목록 표시 (수량 수정 불가)
  - 적립금 사용 입력
  - 최종 결제액 계산 (실시간)

- [ ] ShippingForm 컴포넌트 작성
  - 수령인, 전화번호, 주소, 우편번호 입력
  - 배송지 기본값: 회원 정보 (name, phone, address)
  - 폼 검증 (Zod)

- [ ] OrderSummary 컴포넌트 작성
  - 상품 총액, 적립금 사용액, 최종 결제액 표시
  - 금액 계산: `결제액 = 상품액 - 적립금`
  - 최소 결제액 검증 (100원 이하 불가)

- [ ] 상태 관리
  - 주문서 데이터 (items, totalAmount, availablePoints)
  - 배송지 정보 (shippingName, phone, address)
  - 적립금 사용액 (pointAmount)
  - 최종 결제액 (paymentAmount)

- [ ] "결제하기" 버튼
  - 폼 검증 완료 시 활성화
  - 클릭 시 Payment 결제 준비 API 호출 (다음 스텝)

- [ ] "장바구니로" 버튼
  - 주문서 취소 (메모리 삭제)

**주의사항**:
- 주문서는 DB에 저장하지 않음 (메모리에만 임시 저장)
- 결제 승인 후에 주문 생성
- 주문서 데이터는 checkoutStore에 임시 저장

---

### Task F-2: 주문서 데이터 전달

**설명**: 상품상세/장바구니 → 주문서 페이지 데이터 전달

**산출물**:
- app/products/[productId]/page.tsx (수정)
- app/cart/page.tsx (수정)
- app/stores/checkoutStore.ts (새로 작성)

**작업 항목**:
- [ ] 상품상세에서 "바로 주문하기" 구현
  - 수량 입력받음
  - checkoutStore에 저장
  - /checkout으로 이동

- [ ] 장바구니에서 "선택 상품 주문" 구현
  - 선택된 상품들 (체크박스)
  - checkoutStore에 저장
  - /checkout으로 이동

- [ ] checkoutStore (Zustand) 작성
  - State: orderSheetData, shippingInfo, pointAmount
  - Actions: setOrderSheetData(), setShippingInfo(), setPointAmount(), clearCheckout()
  - 주문 전까지만 메모리에 유지

**주의사항**:
- 주문서 데이터는 임시 (결제 전까지 메모리)
- 장바구니에서 선택된 아이템만 주문서로 전달
- 결제 완료 후 store 초기화

---

### Task F-3: API 클라이언트 작성

**설명**: 주문 관련 API 클라이언트 작성

**산출물**:
- app/lib/api/order.ts (새로 작성)

**작업 항목**:
- [ ] API 함수 작성
  - `createOrderSheet(request)`: 주문서 생성 (조회만)
  - `getOrder(orderId)`: 주문 상세 조회
  - `getOrders(page, size)`: 주문 목록 조회 (마이페이지용)
  - `cancelOrderItems(orderId, orderItemIds)`: 부분취소 (상품별)

- [ ] Response 타입 정의
  - OrderSheet, OrderItem, Order 인터페이스

- [ ] 에러 처리

**주의사항**:
- 주문 생성 API는 없음 (결제승인 내에서 처리됨)
- 취소는 부분취소 API (상품별)

---

### Task F-4: 주문 완료 페이지

**설명**: 결제 완료 후 주문 완료 화면

**산출물**:
- app/order-complete/page.tsx

**작업 항목**:
- [ ] OrderCompletePage 컴포넌트 작성
  - 'use client' 선언
  - URL 파라미터 orderId 추출
  - GET /api/orders/{orderId} 호출
  - 주문 정보 표시 (주문번호, 상품, 결제액, 배송지)
  - "마이페이지" 링크
  - "계속 쇼핑" 링크

---

### Task F-5: 마이페이지 - 주문 목록 및 부분취소

**설명**: 마이페이지에서 주문 목록 조회 및 부분취소 구현

**산출물**:
- app/mypage/page.tsx (수정)
- app/components/mypage/OrderList.tsx
- app/components/mypage/OrderItemCancelModal.tsx
- app/components/provider/AuthProvider.tsx (NEW - 세션 동기화)

**작업 항목**:
- [x] 마이페이지에 주문 목록 섹션 추가
  - GET /api/orders (memberId 자동)
  - OrderListResponse 반환 (페이징 정보 포함)
  - 주문 목록 페이징 표시 (10개/페이지)

- [x] OrderList 컴포넌트 작성
  - 주문 정보 표시 (주문번호, 일시, 상품, 결제액)
  - 각 주문의 상품 목록 표시 (item_status 표시)
  - 취소됨 상품: "취소됨" 배지 (빨강)
  - 배송중 상품: "배송중" 배지 (초록)
  - "상세보기" 버튼 → 주문 완료 페이지로 이동
  - 페이지 네비게이션 (이전/다음 및 페이지 번호)

- [x] 부분취소 버튼
  - 상품별 취소 가능 (item_status = 'COMPLETED'인 것만)
  - COMPLETED 상품이 없으면 버튼 숨김
  - 취소 버튼 클릭 시 모달 표시

- [x] OrderItemCancelModal 컴포넌트 작성
  - 취소할 상품 선택 (체크박스)
  - "모두 선택" / "모두 해제" 기능
  - 취소 사유 입력 (선택사항)
  - 환불액 계산 표시 (실시간)
    - 취소할 상품액
    - 적립금 환불 (비례 계산)
    - 결제액 환불
  - "부분취소 확인" 버튼
  - POST /api/orders/{orderId}/cancel-items 호출
  - 성공 시 주문 목록 새로고침
  - 로딩/에러 상태 표시

- [x] AuthProvider 컴포넌트 추가 (세션 동기화)
  - 페이지 로드 시 자동으로 getMember() 호출
  - 쿠키 기반 세션 복구
  - credentials: 'include' 설정
  - 새로고침 후 로그인 상태 유지

**주의사항**:
- 부분취소는 상품별 (orderItemId 단위)
- 취소된 상품은 item_status = 'CANCELLED'로 표시
- 환불은 2가지 처리: 적립금 부분, 카드 부분 (Payment 서비스)
- 페이지 새로고침 시 AuthProvider가 세션 자동 복구

---

## ✅ 통합 테스트 체크리스트

### 현재 세션 (2025-10-30) 완료 작업:
- [x] Backend: 주문서 생성 API (조회만, DB 저장 X)
- [x] Backend: 주문 목록 조회 API (페이징 정보 포함)
- [x] Backend: 부분취소 API + PaymentService 통합
- [x] Backend: SessionUtils (세션 관리 유틸리티)
- [x] Frontend: 마이페이지 주문 목록 표시 (페이징)
- [x] Frontend: 부분취소 모달 및 환불 미리보기
- [x] Frontend: AuthProvider (세션 동기화)

### 다음 세션 (2025-10-31) 테스트 작업:

#### 단위 테스트 (Unit Test)
- [ ] OrderServiceTest 작성
  - [ ] TC-1: createOrderSheet() - 장바구니 선택 주문
  - [ ] TC-2: createOrderSheet() - 상품상세 바로 주문
  - [ ] TC-3: createOrderWithItems() - 주문 생성
  - [ ] TC-4: getOrder() - 주문 상세 조회
  - [ ] TC-5: getOrdersByMemberWithPaging() - 주문 목록 (페이징)
  - [ ] TC-6: cancelOrderItems() - 부분취소
  - [ ] TC-7: cancelOrderItems() - 이미 취소된 상품 에러
  - [ ] TC-8: 재고 부족 에러

- [ ] OrderControllerTest 작성
  - [ ] API 응답 형식 검증 (Response<T>)
  - [ ] SessionUtils 통합 테스트 (memberId 추출)

#### 통합 테스트 (Integration Test)
- [ ] 페이지 새로고침 시 로그인 상태 유지 (AuthProvider)
- [ ] 마이페이지 → 주문 목록 조회 (페이징)
- [ ] 마이페이지 → 부분취소 버튼 표시 (COMPLETED 아이템만)
- [ ] 부분취소 모달 → 아이템 선택 및 환불액 계산
- [ ] 부분취소 모달 → "모두 선택" / "모두 해제"
- [ ] 부분취소 API 호출 및 상태 업데이트

#### 엔드-투-엔드 테스트 (E2E Test) - Playwright
- [ ] 로그인 유지 (새로고침)
  - [ ] 회원 로그인
  - [ ] 페이지 새로고침
  - [ ] 로그인 상태 유지 확인
  - [ ] Header에 로그인 정보 표시

- [ ] 마이페이지 주문 목록
  - [ ] 마이페이지 접속
  - [ ] "주문 관리" 탭 클릭
  - [ ] 주문 목록 표시 (페이징)
  - [ ] 이전/다음 페이지 네비게이션
  - [ ] "상세보기" 버튼 → 주문 완료 페이지

- [ ] 부분취소 플로우
  - [ ] 주문 목록에서 "부분취소" 버튼 클릭
  - [ ] 취소 모달 열기
  - [ ] 아이템 선택 (체크박스)
  - [ ] "모두 선택" 기능
  - [ ] 환불액 실시간 계산 확인
  - [ ] "부분취소 확인" 클릭
  - [ ] 로딩 상태 표시
  - [ ] 성공 후 모달 닫기
  - [ ] 주문 목록 자동 새로고침
  - [ ] 취소된 상품 "취소됨" 배지 표시

#### 데이터베이스 검증
- [ ] order_items.item_status = 'CANCELLED' 확인
- [ ] 취소된 금액이 정확한지 검증

#### API 응답 검증
- [ ] GET /api/orders → OrderListResponse (totalCount, totalPages 포함)
- [ ] POST /api/orders/{orderId}/cancel-items → Response<Void>
- [ ] 에러 응답 (404, 400 etc.)

#### 보안 및 세션 검증
- [ ] SessionUtils.getMemberIdRequired() - 미로그인 시 예외
- [ ] 다른 사용자 주문 접근 불가
- [ ] 쿠키 HttpOnly 설정 확인
- [ ] CORS 설정 확인

---

## 📝 다음 세션 진행 방식

### 테스트 실행 순서:
1. **Backend 단위 테스트** (OrderServiceTest)
   - 경로: `api/src/test/java/com/payment/api/app/service/order/OrderServiceTest.java`
   - 실행: `mvn test -Dtest=OrderServiceTest`

2. **Backend 통합 테스트**
   - 세션 및 SessionUtils 검증
   - API 응답 형식 검증

3. **Frontend 통합 테스트**
   - AuthProvider 동작 확인 (개발자 도구 → Application → Cookies)
   - 마이페이지 주문 목록 렌더링
   - 부분취소 모달 기능

4. **E2E 테스트** (선택사항)
   - Playwright를 사용한 엔드-투-엔드 테스트
   - 로그인 유지, 주문 조회, 부분취소 전체 플로우

### 테스트 환경 준비:
```bash
# Backend 테스트 실행
cd api
mvn clean test

# Frontend 테스트 실행 (개발 서버 필요)
cd fo
npm run dev

# 수동 테스트 (브라우저)
# 1. http://localhost:3000/mypage 접속
# 2. 로그인 후 "주문 관리" 탭 확인
# 3. 부분취소 기능 테스트
```

### 각 테스트 체크포인트:
| 항목 | 예상 결과 | 검증 방법 |
|------|---------|---------|
| 로그인 유지 | 새로고침 후 로그인 상태 유지 | AuthProvider 로그 확인 |
| 주문 목록 페이징 | 10개/페이지로 표시 | 페이지 번호 클릭 |
| 부분취소 API | item_status='CANCELLED' | DB 직접 확인 또는 UI |
| 환불 처리 | PaymentService 호출 | 로그 확인 |
| 에러 처리 | 적절한 에러 메시지 | 콘솔/UI 확인 |

---

**최종 수정일**: 2025-10-30
**버전**: 1.2
**상태**: 구현 완료, 다음 세션 테스트 대기
