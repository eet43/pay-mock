# 결제 관리 기능 개발 TASK

## 📋 개요

사용자가 주문 결제 시 포인트, 신용카드, 또는 혼합 결제(포인트+카드)를 할 수 있습니다.
**KG이니시스 공식 SDK를 사용한 Form 기반 결제 방식**으로 구현되었습니다.
전략 패턴(Strategy Pattern)을 사용하여 PG 통합을 유연하게 관리합니다.

**선행 작업**: 주문 관리(04_order) ✅, 적립금(05_points) ✅

**최종 구현 상태** (2025-10-30):
- ✅ 백엔드: 이니시스 공식 SDK 기반 승인 API, 결제 ID UUID 생성, orderSheet 데이터 처리
- ✅ 프론트엔드: Form 기반 Inicis SDK 통합, sessionStorage 데이터 관리, 중복 승인 방지

**참고 문서**:
- docs/CLAUDE.md
- docs/features/06_payment/PRD.md
- docs/api-guide.md
- docs/conventions/api/x2bee-convention.md
- docs/conventions/sql/sql-convention.md

---

## 🎯 Backend 개발 작업

### Task B-1: 데이터베이스 스키마 생성

**설명**: payments, payment_pg_config, payment_refund_history 테이블 생성

**산출물**:
- src/main/resources/db/init_payment.sql (SQL 스크립트)

**작업 항목**:
- [✅] payments 테이블 생성
  - `payment_id` VARCHAR(50) NOT NULL (PK, 포맷: PAY-YYYYMMDD-UUIDUUIDUUID)
  - `order_id` BIGINT (FK → orders, NULL 가능)
  - `member_id` BIGINT NOT NULL (FK → members)
  - `pg_company` VARCHAR(50) NOT NULL ('INICIS', 'TOSS_PAY', 'POINT')
  - `payment_method` VARCHAR(50) NOT NULL ('CARD', 'POINT')
  - `amount` BIGINT NOT NULL CHECK (amount > 0)
  - `payment_status` VARCHAR(20) NOT NULL ('PENDING', 'APPROVED', 'CANCELLED', 'FAILED')
  - `pg_payment_id` VARCHAR(100)
  - `merchant_id` VARCHAR(100) (포맷: ORD+YYYYMMDD+4자리)
  - `transaction_id` VARCHAR(100)
  - `receipt_url` VARCHAR(500)
  - `created_at`, `updated_at` TIMESTAMP
  - 복합 PK: (payment_id, payment_method)

- [ ] payment_pg_config 테이블 생성
  - `config_id` BIGSERIAL PK
  - `pg_company` VARCHAR(50) UNIQUE NOT NULL ('INICIS', 'TOSS_PAY')
  - `weight` INT NOT NULL CHECK (weight > 0)
  - `enabled` BOOLEAN DEFAULT TRUE
  - `client_key` VARCHAR(200)
  - `secret_key` VARCHAR(200)
  - `api_endpoint` VARCHAR(500)
  - `created_at`, `updated_at` TIMESTAMP

- [ ] payment_refund_history 테이블 생성
  - `refund_id` BIGSERIAL PK
  - `payment_id` VARCHAR(50) NOT NULL (FK → payments)
  - `order_id` BIGINT (FK → orders)
  - `refund_amount` BIGINT NOT NULL CHECK (refund_amount > 0)
  - `refund_status` VARCHAR(20) ('PENDING', 'APPROVED', 'FAILED')
  - `refund_reason` VARCHAR(255)
  - `pg_refund_id` VARCHAR(100)
  - `created_at`, `updated_at` TIMESTAMP

- [ ] 인덱스 생성
  - payments: member_id, order_id, payment_status, created_at DESC
  - payment_refund_history: payment_id, order_id
  - payment_pg_config: pg_company

- [ ] 초기 데이터 INSERT
  - INICIS (가중치 50)
  - TOSS_PAY (가중치 50)

- [ ] SQL 컨벤션 준수

**참고**:
- docs/conventions/sql/sql-convention.md

---

### Task B-2: Entity 클래스 작성

**설명**: Payment, PaymentRefundHistory 엔티티 작성

**산출물**:
- src/main/java/com/payment/api/app/entity/Payment.java
- src/main/java/com/payment/api/app/entity/PaymentRefundHistory.java
- src/main/java/com/payment/api/app/entity/PaymentPgConfig.java

**작업 항목**:
- [✅] Payment Entity 작성
  - @Alias("Payment"), @Getter, @Builder, @NoArgsConstructor, @AllArgsConstructor
  - serialVersionUID = 1L
  - Fields: paymentId, orderId, memberId, pgCompany, paymentMethod, amount, paymentStatus, pgPaymentId, merchantId, transactionId, receiptUrl, createdAt, updatedAt
  - 복합 PK: @EmbeddedId PaymentId (paymentId, paymentMethod)

- [✅] PaymentRefundHistory Entity 작성
  - @Alias("PaymentRefundHistory"), @Getter, @Builder, @NoArgsConstructor, @AllArgsConstructor
  - serialVersionUID = 1L
  - Fields: refundId, paymentId, orderId, refundAmount, refundStatus, refundReason, pgRefundId, createdAt, updatedAt

- [✅] PaymentPgConfig Entity 작성
  - @Alias("PaymentPgConfig"), @Getter, @Builder
  - Fields: configId, pgCompany, weight, enabled, clientKey, secretKey, apiEndpoint, createdAt, updatedAt

**참고**:
- docs/api-guide.md (Lombok & Builder 패턴)
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-3: Request/Response DTO 작성

**설명**: 결제 관련 Request/Response DTO 작성

**산출물**:
- src/main/java/com/payment/api/app/dto/request/payment/PaymentReadyRequest.java
- src/main/java/com/payment/api/app/dto/request/payment/PaymentApproveRequest.java
- src/main/java/com/payment/api/app/dto/response/payment/PaymentReadyResponse.java
- src/main/java/com/payment/api/app/dto/response/payment/PaymentApproveResponse.java
- src/main/java/com/payment/api/app/dto/response/payment/PaymentListResponse.java

**작업 항목**:
- [✅] PaymentReadyRequest DTO 작성
  - `Long orderId` (NULL 가능: 결제 준비 단계)
  - `Long totalAmount`, `Long pointAmount`, `Long paymentAmount`
  - `String paymentMethod` ('CARD', 'POINT')
  - `String pgCompany` (NULL 가능: 자동 선택)
  - `String merchantId`, `String memberEmail`, `String memberPhone`
  - @Builder, serialVersionUID = 1L

- [✅] PaymentApproveRequest DTO 작성
  - `String paymentId`, `String pgPaymentId`, `String pgCompany`
  - `String paymentMethod`, `String paymentStatus`
  - `Long totalAmount`, `Long pointAmount`, `Long paymentAmount`
  - `LocalDateTime paidAt`
  - `String authToken`, `String authUrl` (이니시스 인증 필드 추가)
  - `OrderSheetResponse orderSheet` (주문서 데이터 추가)
  - @Builder, serialVersionUID = 1L

- [✅] PaymentReadyResponse DTO 작성
  - `String paymentId`, `Long totalAmount`, `Long pointAmount`, `Long paymentAmount`
  - `String paymentMethod`, `String pgCompany`
  - `String mid`, `String signature`, `String verification`, `String mKey`, `Long timestamp` (이니시스 SDK 필드 추가)
  - `PaymentPgConfigDTO pgConfig`
    - `String merchantId`, `String clientKey`, `String orderName`
    - `String successUrl`, `String failUrl`, `String cancelUrl`
  - `LocalDateTime createdAt`
  - @Builder, serialVersionUID = 1L

- [✅] PaymentApproveResponse DTO 작성
  - `String paymentId`, `Long orderId`, `String orderNumber`
  - `Long totalAmount`, `Long pointAmount`, `Long paymentAmount`
  - `String paymentStatus`, `String pgCompany`, `String paymentMethod`
  - `String pgPaymentId`, `LocalDateTime paidAt`, `LocalDateTime createdAt`
  - @Builder, serialVersionUID = 1L

- [✅] PaymentListResponse DTO 작성 (페이징 용)
  - `List<PaymentInfo> payments`
  - `Long totalCount`, `int page`, `int size`, `int totalPages`
  - @Builder, serialVersionUID = 1L

- [✅] @Schema 어노테이션 추가 (Swagger)

**참고**:
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-4: Mapper 인터페이스 및 SQL 작성

**설명**: MyBatis Mapper 인터페이스 및 XML 작성

**산출물**:
- src/main/java/com/payment/api/app/repository/payment/PaymentMapper.java
- src/main/java/com/payment/api/app/repository/payment/PaymentRefundHistoryMapper.java
- src/main/java/com/payment/api/app/repository/payment/PaymentPgConfigMapper.java
- src/main/resources/mapper/payment/PaymentMapper.xml
- src/main/resources/mapper/payment/PaymentRefundHistoryMapper.xml
- src/main/resources/mapper/payment/PaymentPgConfigMapper.xml

**작업 항목**:
- [✅] PaymentMapper 인터페이스 작성
  - `void insertPayment(Payment payment)` (결제 데이터 저장)
  - `Payment selectById(String paymentId)` (결제 조회)
  - `List<Payment> selectByOrderId(Long orderId)` (주문별 결제 조회)
  - `List<Payment> selectByMemberId(Long memberId, int offset, int limit)` (페이징)
  - `long countByMemberId(Long memberId)` (페이징 총수)
  - `void updatePaymentStatus(String paymentId, String status)` (결제 상태 업데이트)
  - `void updatePaymentWithPgInfo(String paymentId, String pgPaymentId, String transactionId)` (PG 정보 업데이트)

- [✅] PaymentRefundHistoryMapper 인터페이스 작성
  - `void insertRefundHistory(PaymentRefundHistory history)`
  - `List<PaymentRefundHistory> selectByPaymentId(String paymentId)`
  - `List<PaymentRefundHistory> selectByOrderId(Long orderId)`

- [✅] PaymentPgConfigMapper 인터페이스 작성
  - `PaymentPgConfig selectByCompany(String pgCompany)`
  - `List<PaymentPgConfig> selectAll()` (가중치 계산용)
  - `void updateWeight(String pgCompany, int weight)`

- [✅] PaymentMapper.xml 작성
  - insertPayment: 결제 데이터 INSERT (복합 PK)
  - selectById: payment_id로 조회 (payment_method 포함)
  - selectByOrderId: order_id로 결제 목록 조회
  - selectByMemberId: member_id로 페이징 조회
  - updatePaymentStatus: payment_status 업데이트
  - updatePaymentWithPgInfo: PG 정보 업데이트
  - /* Mapper.methodName */ 주석 추가

- [✅] PaymentRefundHistoryMapper.xml 작성
  - insertRefundHistory: 환불 이력 INSERT
  - selectByPaymentId, selectByOrderId

- [✅] PaymentPgConfigMapper.xml 작성
  - selectByCompany, selectAll
  - updateWeight

- [✅] SQL 컨벤션 준수 (UPPERCASE, SNAKE_CASE, camelCase)

**주의사항**:
- payment_id 형식: PAY-YYYYMMDD-UUIDUUIDUUID (UUID로 변경됨)
- 복합 PK (payment_id + payment_method) 처리
- payment_status 기본값: 'PENDING'

**참고**:
- docs/conventions/api/x2bee-convention.md (5. Mapper 작성)
- docs/conventions/sql/sql-convention.md

---

### Task B-5: 전략 패턴 (Strategy Pattern) 인터페이스 및 구현

**설명**: PG사별 결제 처리를 전략 패턴으로 구현

**산출물**:
- src/main/java/com/payment/api/app/service/payment/gateway/PaymentGateway.java (인터페이스)
- src/main/java/com/payment/api/app/service/payment/gateway/InicisPG.java
- src/main/java/com/payment/api/app/service/payment/gateway/TossPayPG.java
- src/main/java/com/payment/api/app/service/payment/gateway/PaymentGatewayFactory.java

**작업 항목**:
- [✅] PaymentGateway 인터페이스 작성
  ```java
  public interface PaymentGateway {
      PaymentApprovalResponse approve(PaymentApprovalRequest request);
      PaymentRefundResponse refund(PaymentRefundRequest request);
      String getCompanyName();
  }
  ```

- [✅] InicisPG 구현체 작성
  - @Component("inicisPG")
  - @Slf4j
  - approve() 메서드: 이니시스 승인 API 호출
    - authUrl (동적, 인증 결과에서 수신)로 최종 승인 요청
    - authToken, timestamp, signature, verification 포함
    - NVP 형식 + SHA256 Hex 해시 사용
  - refund() 메서드: 이니시스 V2 환불 API 호출
  - cancelTransaction() 메서드: 망취소 (인증 후 10분 이내)
  - getCompanyName(): "INICIS" 반환
  - Hash 생성 메서드: generateSHA256Hex(), generateSHA512()

- [✅] TossPayPG 구현체 작성
  - @Component("tossPayPG")
  - @Slf4j
  - approve() 메서드: 토스페이 API 호출
  - refund() 메서드: 토스페이 환불 API 호출
  - getCompanyName(): "TOSS_PAY" 반환

- [✅] PaymentGatewayFactory 작성
  - @Service, @RequiredArgsConstructor, @Slf4j
  - selectPG(String paymentMethod): **가중치 기반 확률로 PG사 자동 선택**
    ```java
    // 알고리즘:
    // 1. payment_pg_config에서 활성화된 PG 조회
    // 2. 각 PG의 가중치 합계 계산
    // 3. Random(0~totalWeight) 값 생성
    // 4. 누적 가중치로 PG 선택
    ```
  - getPG(String pgCompany): 특정 PG사 직접 반환
  - getAllPGConfigs(): 모든 PG 설정 조회

- [✅] 로깅 추가 (log.debug, log.info)
- [✅] 의존성 주입 (Mapper, RestTemplate 등)

**주의사항**:
- PG API 응답을 PaymentApprovalResponse로 변환
- PG 호출 실패 시 예외 처리
- 가중치 합계가 0이 되면 예외 발생
- 이니시스: authUrl 동적 사용 (인증 결과에서 수신한 URL로 승인 요청)

**참고**:
- Design Patterns: Strategy Pattern
- docs/api-guide.md

---

### Task B-6: Service 인터페이스 및 구현 작성

**설명**: 결제 비즈니스 로직 구현

**산출물**:
- src/main/java/com/payment/api/app/service/payment/PaymentService.java (인터페이스)
- src/main/java/com/payment/api/app/service/payment/PaymentServiceImpl.java (구현)

**작업 항목**:
- [✅] PaymentService 인터페이스 정의
  - `PaymentReadyResponse readyPayment(Long memberId, PaymentReadyRequest request)`
  - `PaymentApproveResponse approvePayment(Long memberId, PaymentApproveRequest request)`
  - `void refundPayment(Long orderId, Long refundAmount)` (주문 취소 시 호출)
  - `PaymentListResponse getPaymentsByMember(Long memberId, int page, int size)`
  - `Payment getPaymentById(String paymentId, String paymentMethod)`

- [✅] PaymentServiceImpl 구현 클래스 작성
  - @Service, @Slf4j, @RequiredArgsConstructor, @Transactional

- [✅] readyPayment() 메서드 구현
  - 결제 금액 검증 (paymentAmount >= 100)
  - 포인트 검증 (pointAmount <= 사용가능 포인트)
  - paymentMethod가 'CARD'이면 PG사 자동 선택
  - Payment 엔티티 생성 (payment_status='PENDING')
  - PaymentReadyResponse 반환 (PG 결제 위젯용 설정 포함)
  - Inicis SDK 필드 포함: mid, signature, verification, mKey, timestamp
  - DB 저장 X (메모리에만 임시 유지)

- [✅] approvePayment() 메서드 구현
  - Payment 정보 조회 및 검증
  - 금액 검증 (totalAmount = pointAmount + paymentAmount)
  - 포인트 잔액 재확인
  - **혼합 결제 처리** (순서: 포인트 먼저, 카드 나중):
    ```java
    IF pointAmount > 0 THEN
        INSERT payments (payment_id, payment_method='POINT', amount=pointAmount, status='APPROVED')
        PointsService.deductPoints(memberId, pointAmount)
    END

    IF paymentAmount > 0 THEN
        INSERT payments (payment_id, payment_method='CARD', amount=paymentAmount, status='PENDING')
        PaymentGateway.approve(authToken, authUrl 포함) 호출
        UPDATE payments SET status='APPROVED', pg_payment_id, transaction_id
    END
    ```
  - **주문 생성** (OrderService.createOrderWithItems() - orderSheet 필수)
  - **재고 차감** (ProductService.decreaseStock())
  - @Transactional 필수 (원자성 보장)
  - PaymentApproveResponse 반환 (orderId 포함)
  - generatePaymentId() 헬퍼: UUID 12자리 사용 (충돌 방지)

- [✅] refundPayment() 메서드 구현
  - 결제 정보 조회 (payment_status='APPROVED')
  - **환불 규칙 적용**:
    ```java
    // 카드 환불 먼저
    cardRefundAmount = min(원래카드금액, 환불액)
    남은환불액 = 환불액 - cardRefundAmount

    // 포인트 환불 (남은 금액만)
    pointRefundAmount = min(원래포인트금액, 남은환불액)

    // 저장
    INSERT payment_refund_history
    UPDATE payments SET status='CANCELLED'
    PointsService.refundPoints(pointRefundAmount)
    ```
  - 배경 작업으로 PG 취소 API 호출 (비동기)
  - 환불 이력 저장

- [✅] getPaymentsByMember() 메서드 구현
  - memberId로 결제 목록 조회 (페이징)
  - payment_method별로 그룹화하여 반환

- [✅] generatePaymentId() 헬퍼 메서드
  - 포맷: PAY-YYYYMMDD-UUIDUUIDUUID (UUID 12자리 사용)

- [✅] 로깅 추가 (log.debug, log.info, log.warn)
- [✅] @Transactional 어노테이션 적용
- [✅] Builder 패턴으로 객체 생성

**주의사항**:
- 결제 금액은 **서버에서만 계산** (클라이언트 신뢰 금지)
- 결제 승인 시 **멱등성 보장** (중복 승인 방지)
- 혼합 결제: **포인트 먼저, 카드 나중** 처리 순서 고정
- 환불 규칙: **카드 먼저, 포인트 나중** 처리 순서 고정
- **orderSheet 필수**: 승인 API 호출 시 반드시 포함 (주문 생성에 필요)

**참고**:
- docs/conventions/api/x2bee-convention.md (4. 서비스 작성)

---

### Task B-7: Controller 작성

**설명**: 결제 HTTP API 엔드포인트 구현

**산출물**:
- src/main/java/com/payment/api/app/controller/payment/PaymentController.java

**작업 항목**:
- [✅] PaymentController 작성
  - @RestController, @RequestMapping("/payments"), @Slf4j, @RequiredArgsConstructor
  - @Tag(name = "결제 관리", description = "결제 준비 및 승인 API")

- [✅] POST /api/payments/ready (결제 준비)
  - @Operation, @ApiResponses 어노테이션
  - PaymentReadyRequest 받음
  - readyPayment() 호출
  - PaymentReadyResponse 반환 (Inicis SDK 필드 포함)
  - 세션에서 memberId 추출
  - 에러: 400 Bad Request (금액 오류), 401 Unauthorized

- [✅] POST /api/payments/approve (결제 승인)
  - @Operation, @ApiResponses 어노테이션
  - PaymentApproveRequest 받음 (authToken, authUrl, orderSheet 포함)
  - approvePayment() 호출
  - PaymentApproveResponse 반환 (orderId 포함)
  - 에러: 400 Bad Request, 404 Not Found, 409 Conflict

- [✅] GET /api/payments (결제 내역 조회)
  - @RequestParam int page, size
  - getPaymentsByMember() 호출
  - PaymentListResponse 반환 (페이징)
  - 세션에서 memberId 추출
  - 페이징 처리

- [✅] GET /api/payments/{paymentId} (결제 상세 조회)
  - @RequestParam String paymentMethod 추가 (복합 PK 조회)
  - getPaymentById() 호출
  - 에러: 404 Not Found

- [✅] Response<T> 객체로 응답 래핑
- [✅] 로깅 추가 (log.debug)

**주의사항**:
- readyPayment()는 DB 저장 X (메모리 임시)
- approvePayment()는 트랜잭션 필수
- POST /payments는 public API (인증 필수)

**참고**:
- docs/conventions/api/x2bee-convention.md (3. 컨트롤러 작성)

---

### Task B-8: 단위 테스트 작성

**설명**: PaymentService 레이어 단위 테스트

**산출물**:
- src/test/java/com/payment/api/app/service/payment/PaymentServiceTest.java

**작업 항목**:
- [ ] PaymentServiceTest 클래스 작성
  - @ExtendWith(MockitoExtension.class)
  - @Mock: PaymentMapper, PaymentRefundHistoryMapper, PaymentPgConfigMapper, PointsMapper, ProductMapper, OrderService
  - @InjectMocks: PaymentServiceImpl

- [ ] TC-1: 결제 준비 (카드만)
  - paymentMethod='CARD', pointAmount=0
  - PG사 자동 선택 확인
  - PaymentReadyResponse 반환 확인
  - payment_status='PENDING' 확인
  - DB 저장 X 확인

- [ ] TC-2: 결제 준비 (포인트만)
  - paymentMethod='POINT', paymentAmount=100000
  - pgCompany=null 확인
  - PaymentReadyResponse 반환 확인

- [ ] TC-3: 결제 준비 (혼합)
  - paymentMethod='CARD+POINT'
  - pointAmount > 0, paymentAmount > 0
  - PaymentReadyResponse 반환 확인

- [ ] TC-4: 결제 승인 (카드만)
  - OrderService.createOrderWithItems() 호출 확인
  - payments INSERT (payment_method='CARD') 확인
  - PointsService 호출 안 됨 확인
  - PaymentApproveResponse (orderId 포함) 확인

- [ ] TC-5: 결제 승인 (포인트만)
  - payments INSERT (payment_method='POINT') 확인
  - PointsService.deductPoints() 호출 확인
  - 카드 결제 처리 안 됨 확인

- [ ] TC-6: 결제 승인 (혼합 결제)
  - payments INSERT 2개 (CARD + POINT) 확인
  - PointsService.deductPoints() 호출 확인
  - 순서: 포인트 먼저, 카드 나중

- [ ] TC-7: 결제 승인 실패 - 금액 불일치
  - totalAmount ≠ pointAmount + paymentAmount
  - assertThrows(IllegalArgumentException.class)

- [ ] TC-8: 결제 승인 실패 - 포인트 부족
  - pointAmount > 사용가능포인트
  - assertThrows(IllegalArgumentException.class)

- [ ] TC-9: 결제 환불 (카드+포인트 혼합)
  - 원 결제: 카드 70,000 + 포인트 30,000
  - 환불액: 50,000
  - 카드 환불: 50,000, 포인트 환불: 0
  - payment_refund_history 저장 확인

- [ ] TC-10: 결제 환불 (포인트까지 환불)
  - 원 결제: 카드 70,000 + 포인트 30,000
  - 환불액: 100,000
  - 카드 환불: 70,000, 포인트 환불: 30,000
  - PointsService.refundPoints(30000) 호출 확인

- [ ] TC-11: 최소 결제액 검증
  - paymentAmount < 100
  - assertThrows(IllegalArgumentException.class)

- [ ] TC-12: 가중치 기반 PG 선택
  - PaymentGatewayFactory.selectPG()
  - 이니시스 가중치 50, 토스페이 50
  - 확률 검증 (여러 번 호출 시 대략적 비율)

- [ ] given-when-then 패턴 사용
- [ ] assertEquals, assertThrows, verify 검증

**참고**:
- docs/api-guide.md (테스트 코드 섹션)

---

### Task B-9: 통합 테스트 (Optional)

**설명**: Payment + Order + Points 통합 테스트

**산출물**:
- src/test/java/com/payment/api/app/integration/PaymentIntegrationTest.java

**작업 항목**:
- [ ] 통합 테스트 시나리오
  - 주문 생성 → 결제 준비 → 결제 승인 → 주문 완성
  - 포인트 차감 확인
  - 재고 차감 확인
  - payments 데이터 (혼합 결제 시 2 rows) 확인

---

## 🎯 Frontend 개발 작업

### Task F-1: 결제 위젯 통합 (Inicis 공식 SDK)

**설명**: 주문서 페이지에 Inicis 공식 SDK 기반 Form 결제 위젯 추가

**산출물**:
- app/checkout/page.tsx (수정) - ✅ **완료**
- app/components/checkout/PaymentMethodSelect.tsx
- app/components/checkout/OrderSummary.tsx
- app/lib/api/payment.ts (API 클라이언트)
- app/layout.tsx (Inicis SDK 스크립트 로드)

**작업 항목**:
- [✅] Inicis 공식 SDK 로드
  - app/layout.tsx에 `<script src="https://stdpay.inicis.com/stdjs/INIStdPay.js"></script>` 추가

- [✅] checkout/page.tsx 수정
  - POST /api/payments/ready 호출 → 결제 준비 정보 수신
  - 동적 HTML Form 생성 (mid, oid, price, signature, verification, mKey, timestamp 등)
  - INIStdPay.pay('FormName') 호출 → 이니시스 인증 창 오픈
  - sessionStorage에 결제 데이터 저장 (orderSheet 포함)

- [✅] PaymentMethodSelect 컴포넌트
  - 포인트 결제 / 신용카드 결제 / 혼합 선택

- [✅] OrderSummary 컴포넌트
  - 총액, 포인트 사용액, 최종 결제액 표시

---

### Task F-2: 이니시스 콜백 처리

**설명**: Inicis 인증 후 콜백 처리

**산출물**:
- app/api/payments/inicis-callback/route.ts (✅ **완료**)
- app/order-complete/[id]/page.tsx (✅ **완료**)

**작업 항목**:
- [✅] FO API 라우트: POST /api/payments/inicis-callback
  - Inicis POST 응답 수신 (resultCode, authToken, authUrl)
  - sessionStorage에 응답 저장
  - /order-complete/[id]?resultCode=...&authToken=...&authUrl=... 으로 리다이렉트

- [✅] order-complete 페이지
  - 쿼리 파라미터에서 이니시스 응답 추출
  - sessionStorage에서 결제 데이터 복원
  - 중복 승인 방지 (sessionStorage 플래그)
  - POST /api/payments/approve 호출 (authToken, authUrl, orderSheet 포함)
  - 주문 완료 시 깔끔한 URL로 자동 리다이렉트 (/order-complete/{orderId})

---

### Task F-3: 결제 내역 페이지

**설명**: 마이페이지에 결제 내역 추가

**산출물**:
- app/mypage/page.tsx (수정)
- app/components/mypage/PaymentHistory.tsx

**작업 항목**:
- [ ] 결제 내역 섹션 추가
  - GET /api/payments (페이징)
  - 결제 목록 표시
  - 결제 상세 보기

---

## ✅ 통합 테스트 체크리스트

- [ ] 포인트 결제만 (포인트 충분)
- [ ] 신용카드 결제만 (여러 PG사로 테스트)
- [ ] 혼합 결제 (포인트+카드)
- [ ] 결제 실패 처리
- [ ] 부분취소 → 환불 (카드먼저, 포인트나중)
- [ ] 전체취소 → 환불
- [ ] payments 테이블 데이터 (혼합 시 2 rows) 확인
- [ ] PointHistory 기록 (USE, REFUND) 확인
- [ ] PaymentRefundHistory 기록 확인
- [ ] 최소 결제액 검증 (100원 이하 불가)
- [ ] 포인트 초과 사용 방지
- [ ] PG사 선택 확률 (가중치) 검증

---

---

## 📝 구현 완료 요약 (2025-10-30)

### ✅ Backend 구현 완료
- Entity, DTO, Mapper, Service, Controller 모두 구현
- InicisPG: 공식 SDK 기반 승인 API 구현
  - NVP 형식 해시 생성 (SHA256 Hex)
  - 동적 authUrl 사용
- PaymentServiceImpl: UUID 기반 결제 ID 생성 (중복 방지)
- orderSheet 데이터 처리로 주문 생성 완료

### ✅ Frontend 구현 완료
- Inicis 공식 SDK 기반 Form 결제 통합
- sessionStorage를 통한 상태 관리
- 중복 승인 방지 메커니즘
- orderSheet 데이터 포함 및 주문 생성
- 깔끔한 URL 리다이렉트 (/order-complete/{orderId})

### 🔧 최근 수정사항
1. **결제 ID**: 시퀀스 기반 → UUID 12자리 (충돌 방지)
2. **orderSheet**: 승인 요청에 필수 포함 (주문 생성에 필요)
3. **중복 승인 방지**: sessionStorage 플래그 사용
4. **리다이렉트**: 쿼리 파라미터 제거 후 주문 완료 페이지로 이동

---

**최종 수정일**: 2025-10-30
**버전**: 1.2 (KG이니시스 공식 SDK 통합 완료)

