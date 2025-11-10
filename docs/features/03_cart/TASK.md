# 장바구니 기능 개발 TASK

## 📋 개요

사용자가 상품을 장바구니에 담고 조회, 수정, 삭제할 수 있는 기능을 구현합니다.
로그인 없이도 사용 가능하며, 세션 기반으로 관리됩니다.

**선행 작업**: 상품 관리(02_product) 완료 ✅
**참고 문서**:
- docs/CLAUDE.md
- docs/features/03_cart/PRD.md
- docs/api-guide.md
- docs/conventions/api/x2bee-convention.md
- docs/conventions/sql/sql-convention.md
- docs/fo-guide.md

---

## 🎯 Backend 개발 작업

### Task B-1: 데이터베이스 스키마 생성

**설명**: carts, cart_items 테이블 생성

**산출물**:
- src/main/resources/db/init_cart.sql (SQL 스크립트)

**작업 항목**:
- [x] carts 테이블 생성
  - `cart_id` BIGSERIAL PK
  - `member_id` BIGINT (NULL 가능, FK → members)
  - `session_id` VARCHAR(100) (비로그인 사용자 세션)
  - `total_price` BIGINT NOT NULL DEFAULT 0 (>= 0 제약)
  - `item_count` INT NOT NULL DEFAULT 0 (>= 0 제약)
  - `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
  - `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP

- [x] cart_items 테이블 생성
  - `cart_item_id` BIGSERIAL PK
  - `cart_id` BIGINT NOT NULL (FK → carts, CASCADE DELETE)
  - `product_id` BIGINT NOT NULL (FK → products)
  - `quantity` INT NOT NULL (> 0 제약)
  - `unit_price` BIGINT NOT NULL (>= 0 제약)
  - `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
  - `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
  - UNIQUE 제약: (cart_id, product_id)

- [x] 인덱스 생성
  - carts: member_id, session_id
  - cart_items: cart_id, product_id

- [x] SQL 컨벤션 준수

**참고**:
- docs/conventions/sql/sql-convention.md

---

### Task B-2: Entity 클래스 작성

**설명**: Cart, CartItem 엔티티 작성

**산출물**:
- src/main/java/com/payment/api/app/entity/Cart.java
- src/main/java/com/payment/api/app/entity/CartItem.java

**작업 항목**:
- [x] Cart Entity 작성
  - @Alias("Cart"), @Getter, @Builder, @NoArgsConstructor, @AllArgsConstructor
  - serialVersionUID = 1L
  - Fields: cartId, memberId, sessionId, totalPrice, itemCount, createdAt, updatedAt
  - cartItems 관계 (List<CartItem>)

- [x] CartItem Entity 작성
  - @Alias("CartItem"), @Getter, @Builder, @NoArgsConstructor, @AllArgsConstructor
  - serialVersionUID = 1L
  - Fields: cartItemId, cartId, productId, quantity, unitPrice, createdAt, updatedAt

- [x] Validation 어노테이션 추가 (필요 시)

**참고**:
- docs/api-guide.md (Lombok & Builder 패턴)
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-3: Request/Response DTO 작성

**설명**: 장바구니 관련 Request/Response DTO 작성

**산출물**:
- src/main/java/com/payment/api/app/dto/request/cart/AddToCartRequest.java
- src/main/java/com/payment/api/app/dto/request/cart/UpdateCartItemRequest.java
- src/main/java/com/payment/api/app/dto/response/cart/CartItemResponse.java
- src/main/java/com/payment/api/app/dto/response/cart/CartResponse.java

**작업 항목**:
- [x] AddToCartRequest DTO 작성
  - `Long productId`
  - `Integer quantity`
  - @Builder, serialVersionUID = 1L

- [x] UpdateCartItemRequest DTO 작성
  - `Integer quantity`
  - @Builder, serialVersionUID = 1L

- [x] CartItemResponse DTO 작성
  - `Long cartItemId`, `Long productId`, `String productName`, `Integer quantity`, `Long unitPrice`, `Long totalPrice`, `Integer stock`, `String imageUrl`
  - @Builder, @Alias, serialVersionUID = 1L

- [x] CartResponse DTO 작성
  - `Long cartId`, `List<CartItemResponse> cartItems`, `Long totalPrice`, `Integer itemCount`
  - @Builder, @Alias, serialVersionUID = 1L

- [x] @Schema 어노테이션 추가 (Swagger)

**참고**:
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-4: Mapper 인터페이스 및 SQL 작성

**설명**: MyBatis Mapper 인터페이스 및 XML 작성

**산출물**:
- src/main/java/com/payment/api/app/repository/cart/CartMapper.java
- src/main/java/com/payment/api/app/repository/cart/CartItemMapper.java
- src/main/resources/mapper/cart/CartMapper.xml
- src/main/resources/mapper/cart/CartItemMapper.xml

**작업 항목**:
- [x] CartMapper 인터페이스 작성
  - `Cart selectByMemberId(Long memberId)`
  - `Cart selectBySessionId(String sessionId)`
  - `Cart selectById(Long cartId)`
  - `void insert(Cart cart)`
  - `void update(Cart cart)`
  - `void delete(Long cartId)`

- [x] CartItemMapper 인터페이스 작성
  - `List<CartItem> selectByCartId(Long cartId)`
  - `List<CartItemResponse> selectByCartIdWithProduct(Long cartId)` (추가됨)
  - `CartItem selectById(Long cartItemId)`
  - `void insert(CartItem cartItem)`
  - `void update(CartItem cartItem)`
  - `void deleteById(Long cartItemId)`
  - `void deleteByCartId(Long cartId)`
  - `CartItem selectByCartIdAndProductId(Long cartId, Long productId)`

- [x] CartMapper.xml 작성
  - selectByMemberId, selectBySessionId, selectById
  - insert (INSERT INTO carts ...)
  - update (UPDATE carts SET total_price, item_count, updated_at ...)
  - delete (DELETE FROM carts WHERE cart_id = ?)
  - /* Mapper.methodName */ 주석 추가
  - 중첩 컬렉션 lazy loading 제거 (성능 개선)

- [x] CartItemMapper.xml 작성
  - selectByCartId (Entity만 반환, 내부 계산용)
  - selectByCartIdWithProduct (LEFT JOIN products, API 응답용)
  - selectById, insert, update, deleteById, deleteByCartId
  - selectByCartIdAndProductId (UNIQUE 제약 확인)
  - /* Mapper.methodName */ 주석 추가

- [x] SQL 컨벤션 준수

**참고**:
- docs/conventions/api/x2bee-convention.md (5. Mapper 작성)
- docs/conventions/sql/sql-convention.md

---

### Task B-5: Service 인터페이스 및 구현 작성

**설명**: 장바구니 비즈니스 로직 구현

**산출물**:
- src/main/java/com/payment/api/app/service/cart/CartService.java (인터페이스)
- src/main/java/com/payment/api/app/service/cart/CartServiceImpl.java (구현)

**작업 항목**:
- [x] CartService 인터페이스 정의
  - `CartResponse getCart(Long memberId, String sessionId)`
  - `CartResponse addToCart(Long memberId, String sessionId, Long productId, Integer quantity)`
  - `CartResponse updateCartItem(Long cartItemId, Integer quantity)`
  - `CartResponse deleteCartItem(Long cartItemId)`
  - `CartResponse clearCart(Long memberId, String sessionId)`

- [x] CartServiceImpl 구현 클래스 작성 (@Service, @Slf4j, @RequiredArgsConstructor, @Transactional)
  - CartMapper, CartItemMapper, ProductMapper 의존성 주입

- [x] getCart() 메서드 구현
  - sessionId 또는 memberId로 cart 조회
  - cart 없으면 빈 cart 반환
  - cartItem 목록 함께 조회

- [x] addToCart() 메서드 구현
  - 재고 확인 (ProductMapper)
  - 기존 cartItem 확인 (같은 상품)
  - 있으면: quantity 업데이트
  - 없으면: 신규 cartItem 생성
  - cart의 totalPrice, itemCount 재계산
  - DB 저장 후 검증 로깅 추가

- [x] updateCartItem() 메서드 구현
  - 수량 유효성 검증 (1 <= quantity <= stock)
  - cartItem 업데이트
  - cart의 totalPrice, itemCount 재계산
  - 실패 시: IllegalArgumentException

- [x] deleteCartItem() 메서드 구현
  - cartItem 삭제
  - cart의 totalPrice, itemCount 재계산
  - cart에 아이템이 없으면 cart 삭제

- [x] clearCart() 메서드 구현
  - 모든 cartItem 삭제
  - cart 삭제

- [x] 로깅 추가 (log.debug, log.info)
- [x] Builder 패턴으로 객체 생성
- [x] @Transactional 어노테이션 적용 (원자성 보장)

**참고**:
- docs/conventions/api/x2bee-convention.md (4. 서비스 작성)

---

### Task B-6: Controller 작성

**설명**: 장바구니 HTTP API 엔드포인트 구현

**산출물**:
- src/main/java/com/payment/api/app/controller/cart/CartController.java

**작업 항목**:
- [x] CartController 작성
  - @RestController, @RequestMapping("/carts"), @Slf4j, @RequiredArgsConstructor
  - @Tag(name = "장바구니", description = "장바구니 관리 API")
  - 세션 ID 추출 로직 (@SessionAttribute or 쿠키)

- [x] GET /api/carts (장바구니 조회)
  - 세션 ID or memberId로 cart 조회
  - CartResponse 반환

- [x] POST /api/carts/items (아이템 추가)
  - AddToCartRequest 받음
  - addToCart() 호출
  - CartResponse 반환
  - 에러 처리: 400 Bad Request, 404 Not Found

- [x] PUT /api/carts/items/{cartItemId} (수량 수정)
  - UpdateCartItemRequest 받음
  - updateCartItem() 호출
  - CartResponse 반환
  - 에러 처리: 400 Bad Request, 404 Not Found

- [x] DELETE /api/carts/items/{cartItemId} (아이템 삭제)
  - deleteCartItem() 호출
  - CartResponse 반환

- [x] DELETE /api/carts (장바구니 비우기)
  - clearCart() 호출
  - CartResponse 반환

- [x] Response<T> 객체로 응답 래핑
- [x] 로깅 추가 (log.debug)

**참고**:
- docs/conventions/api/x2bee-convention.md (3. 컨트롤러 작성)

---

### Task B-7: 단위 테스트 작성

**설명**: CartService 레이어 단위 테스트

**산출물**:
- src/test/java/com/payment/api/app/service/cart/CartServiceTest.java

**작업 항목**:
- [ ] CartServiceTest 클래스 작성
  - @ExtendWith(MockitoExtension.class)
  - @Mock CartMapper, CartItemMapper, ProductMapper
  - @InjectMocks CartServiceImpl
  - 테스트 데이터 초기화 (@BeforeEach)

- [ ] TC-1: 장바구니 조회 (비어있음)
  - cart 없음 → 신규 생성 또는 빈 cart 반환

- [ ] TC-2: 장바구니 조회 (아이템 있음)
  - cartItem 3개 조회
  - totalPrice 계산 검증

- [ ] TC-3: 아이템 추가 (신규)
  - productId=1, quantity=2
  - 신규 cartItem 생성 확인

- [ ] TC-4: 아이템 추가 (기존 상품)
  - 같은 상품 추가 → quantity 누적

- [ ] TC-5: 재고 초과 시 에러
  - quantity > stock
  - assertThrows(IllegalArgumentException.class)

- [ ] TC-6: 수량 수정
  - quantity 3 → 5
  - cartItem 업데이트 확인

- [ ] TC-7: 수량 수정 실패 (범위 초과)
  - quantity > stock
  - assertThrows(IllegalArgumentException.class)

- [ ] TC-8: 아이템 삭제
  - deleteCartItem() 호출
  - cartItem 삭제 확인

- [ ] TC-9: 장바구니 비우기
  - clearCart() 호출
  - 모든 cartItem 삭제 확인

- [ ] TC-10: 수량이 0 이하일 때 에러
  - quantity <= 0
  - assertThrows(IllegalArgumentException.class)

- [ ] given-when-then 패턴 사용
- [ ] assertEquals, assertThrows, verify 사용으로 검증

**참고**:
- docs/api-guide.md (테스트 코드 섹션)

---

## 🎯 Frontend 개발 작업

### Task F-1: 장바구니 페이지 UI

**설명**: 장바구니 목록을 표시하는 페이지 구현

**산출물**:
- app/cart/page.tsx (또는 app/carts/page.tsx)
- app/components/cart/CartItem.tsx
- app/components/cart/CartSummary.tsx

**작업 항목**:
- [ ] CartPage 컴포넌트 작성
  - 'use client' 선언
  - useEffect로 장바구니 조회 (GET /api/carts)
  - 로딩/에러 상태 표시
  - 장바구니가 비었을 때 안내 메시지

- [ ] CartItem 컴포넌트 작성
  - 상품 이미지, 이름, 가격, 수량, 소계 표시
  - 수량 수정 (±, input)
  - 삭제 버튼

- [ ] CartSummary 컴포넌트 작성
  - 아이템 개수, 총액 표시
  - "계속 쇼핑" (/) 버튼
  - "주문하기" (/checkout) 버튼

- [ ] 반응형 디자인 (테이블 또는 카드 레이아웃)

---

### Task F-2: 장바구니 상태 관리

**설명**: Zustand를 사용한 전역 장바구니 상태 관리

**산출물**:
- app/stores/cartStore.ts

**작업 항목**:
- [ ] cartStore 작성
  - useCartStore hook 정의
  - States: cartItems, totalPrice, itemCount
  - Actions: fetchCart(), addToCart(), updateQuantity(), removeItem(), clearCart()
  - 장바구니 데이터 캐싱

---

### Task F-3: API 클라이언트 확장

**설명**: 기존 API 클라이언트에 장바구니 API 추가

**산출물**:
- app/lib/api/cart.ts (새로 작성)

**작업 항목**:
- [ ] API 함수 작성
  - `getCart()`: 장바구니 조회
  - `addToCart(productId, quantity)`: 아이템 추가
  - `updateCartItem(cartItemId, quantity)`: 수량 수정
  - `deleteCartItem(cartItemId)`: 아이템 삭제
  - `clearCart()`: 장바구니 비우기

- [ ] Response 타입 정의
  - CartItem 인터페이스
  - CartResponse 인터페이스

- [ ] 에러 처리

---

### Task F-4: 상품 상세 페이지 연동

**설명**: 상품 상세 페이지의 "장바구니 추가" 버튼 동작 구현

**산출물**:
- app/products/[productId]/page.tsx (수정)

**작업 항목**:
- [ ] handleAddToCart() 함수 구현
  - addToCart() API 호출
  - 성공 시 토스트 메시지 표시
  - 에러 시 에러 메시지 표시
  - 장바구니 상태 업데이트

---

## ✅ 통합 테스트 체크리스트

- [ ] 장바구니 페이지 로드 (비어있음/아이템 있음)
- [ ] 상품 상세 페이지에서 추가 → 장바구니 페이지 확인
- [ ] 아이템 수량 수정
- [ ] 아이템 삭제
- [ ] 장바구니 비우기
- [ ] 총액 계산 정확성
- [ ] 재고 초과 시 에러 처리
- [ ] 헤더 장바구니 아이콘 배지 업데이트
- [ ] 반응형 디자인 확인

---

**최종 수정일**: 2025-10-28
**버전**: 1.0
