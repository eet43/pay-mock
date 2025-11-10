# 상품 관리 기능 개발 TASK

## 📋 개요

상품의 기본 정보를 관리하고 사용자가 상품을 조회할 수 있는 기능을 구현합니다.

**선행 작업**: 회원 관리 완료 ✅
**참고 문서**:
- docs/CLAUDE.md
- docs/features/02_product/PRD.md
- docs/api-guide.md
- docs/conventions/api/x2bee-convention.md
- docs/conventions/sql/sql-convention.md
- docs/fo-guide.md

---

## 🎯 Backend 개발 작업

### Task B-1: 데이터베이스 스키마 생성

**설명**: products 테이블 생성 및 인덱스 설정

**산출물**:
- src/main/resources/db/init_product.sql (SQL 스크립트)

**작업 항목**:
- [x] products 테이블 생성
  - `product_id` BIGSERIAL PK
  - `product_name` VARCHAR(200) NOT NULL
  - `price` BIGINT NOT NULL (>= 0 제약)
  - `stock` INT NOT NULL DEFAULT 0 (>= 0 제약)
  - `description` TEXT (NULL 허용)
  - `image_url` VARCHAR(500) (NULL 허용)
  - `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
- [x] CHECK 제약 조건 추가 (price >= 0, stock >= 0)
- [x] 인덱스 생성 (created_at DESC, price)
- [x] SQL 컨벤션 준수 (대문자 키워드, SNAKE_CASE 테이블/컬럼명)

**참고**:
- docs/conventions/sql/sql-convention.md

---

### Task B-2: Entity 클래스 작성

**설명**: Product 엔티티 작성

**산출물**:
- src/main/java/com/payment/api/app/entity/Product.java

**작업 항목**:
- [x] Product Entity 작성
  - @Alias 어노테이션 추가 (테이블명 매핑)
  - @Builder 패턴 구현
  - @Getter 추가 (Setter 최소화)
  - serialVersionUID 생성
  - 기본 생성자 필요 (MyBatis ResultMap용)
- [x] 필드:
  - `private Long productId`
  - `private String productName`
  - `private Long price`
  - `private Integer stock`
  - `private String description`
  - `private String imageUrl`
  - `private LocalDateTime createdAt`
- [x] Validation 어노테이션 추가 (필요 시)

**주의사항**:
- Setter 사용 최소화, @Builder 패턴 활용
- MyBatis ResultMap용이므로 기본 생성자 필수

**참고**:
- docs/api-guide.md (Lombok & Builder 패턴)
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-3: Request/Response DTO 작성

**설명**: 상품 관련 Request/Response DTO 작성

**산출물**:
- src/main/java/com/payment/api/app/dto/response/product/ProductResponse.java
- src/main/java/com/payment/api/app/dto/response/product/ProductListResponse.java

**작업 항목**:
- [x] ProductResponse DTO 작성 (상품 상세 정보)
  - `productId`, `productName`, `price`, `stock`, `description`, `imageUrl`, `createdAt`
  - @Builder 패턴
  - @Schema 어노테이션 추가 (Swagger 문서화)
  - serialVersionUID 생성

- [x] ProductListResponse DTO 작성 (상품 목록 응답)
  - `List<ProductResponse> products`
  - `Long totalCount`
  - `Integer page`
  - `Integer size`
  - `Integer totalPages`
  - @Builder 패턴
  - @Schema 어노테이션 추가

- [x] @Alias 어노테이션 추가 (MyBatis 매핑용)

**참고**:
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-4: Mapper 인터페이스 및 SQL 작성

**설명**: MyBatis Mapper 인터페이스 및 XML 작성

**산출물**:
- src/main/java/com/payment/api/app/repository/product/ProductMapper.java
- src/main/resources/mapper/product/ProductMapper.xml

**작업 항목**:
- [x] ProductMapper 인터페이스 작성
  - `List<Product> selectAll(int offset, int limit)` - 페이징 조회
  - `Product selectById(Long productId)` - 상품 상세 조회
  - `Long countAll()` - 전체 상품 개수

- [x] ProductMapper.xml 작성
  - `selectAll` - LIMIT, OFFSET으로 페이징 구현
  - `selectById` - WHERE product_id = ?
  - `countAll` - SELECT COUNT(*)
  - 모든 쿼리에 /* Mapper.methodName */ 주석 추가

- [x] SQL 컨벤션 준수
  - 대문자 키워드 (SELECT, FROM, WHERE, LIMIT, OFFSET)
  - SNAKE_CASE 테이블/컬럼명
  - 가독성 좋은 들여쓰기

**주의사항**:
- offset = (page - 1) * size 계산은 Service에서 수행
- ResultMap 구성 (snake_case ↔ camelCase 매핑)

**참고**:
- docs/conventions/api/x2bee-convention.md (5. Mapper 작성)
- docs/conventions/sql/sql-convention.md

---

### Task B-5: Service 인터페이스 및 구현 작성

**설명**: 상품 관련 비즈니스 로직 구현

**산출물**:
- src/main/java/com/payment/api/app/service/product/ProductService.java (인터페이스)
- src/main/java/com/payment/api/app/service/product/ProductServiceImpl.java (구현)

**작업 항목**:
- [x] ProductService 인터페이스 정의
  - `ProductListResponse getProducts(int page, int size)`
  - `ProductResponse getProductById(Long productId)`

- [x] ProductServiceImpl 구현 클래스 작성 (@Service, @Slf4j, @RequiredArgsConstructor)
  - ProductMapper 의존성 주입

- [x] getProducts() 메서드 구현
  - 페이지 유효성 검증 (page >= 0, size > 0 && size <= 100)
  - offset 계산: `(page) * size`
  - 상품 목록 조회 (Mapper)
  - 전체 상품 개수 조회 (Mapper)
  - totalPages 계산: `(totalCount + size - 1) / size`
  - ProductListResponse 생성 및 반환
  - 유효하지 않은 페이지: IllegalArgumentException("유효하지 않은 페이지 번호입니다.")

- [x] getProductById() 메서드 구현
  - productId 유효성 검증 (not null)
  - 상품 조회 (Mapper)
  - 상품 없음: IllegalArgumentException("상품을 찾을 수 없습니다.")
  - ProductResponse 변환 및 반환

- [x] 로깅 추가 (log.debug, log.info)
- [x] Builder 패턴으로 객체 생성
- [x] 비즈니스 로직은 읽기 전용 (트랜잭션 필요 없음)

**참고**:
- docs/conventions/api/x2bee-convention.md (4. 서비스 작성)

---

### Task B-6: Controller 작성

**설명**: 상품 관련 HTTP API 엔드포인트 구현

**산출물**:
- src/main/java/com/payment/api/app/controller/product/ProductController.java

**작업 항목**:
- [x] ProductController 작성
  - @RestController
  - @RequestMapping("/products")
  - @Slf4j
  - @RequiredArgsConstructor
  - @Tag(name = "상품 관리", description = "상품 조회 API")

- [x] GET /api/products (상품 목록 조회)
  - @GetMapping
  - @RequestParam(defaultValue = "0") int page
  - @RequestParam(defaultValue = "20") int size
  - @Operation, @ApiResponses 추가 (Swagger)
  - @Valid 검증 (필요 시)
  - ProductListResponse 반환
  - 에러 처리: IllegalArgumentException → 400 Bad Request

- [x] GET /api/products/{productId} (상품 상세 조회)
  - @GetMapping("/{productId}")
  - @PathVariable Long productId
  - @Operation, @ApiResponses 추가 (Swagger)
  - ProductResponse 반환
  - 에러 처리: IllegalArgumentException → 404 Not Found
  - 에러 처리: 그 외 → 500 Internal Server Error

- [x] Response<T> 객체로 응답 래핑
  - Response.success(message, data)
  - Response.error(message, errorCode)

- [x] 로깅 추가 (log.debug)

**참고**:
- docs/conventions/api/x2bee-convention.md (3. 컨트롤러 작성)

---

### Task B-7: 단위 테스트 작성

**설명**: ProductService 레이어 단위 테스트 (JUnit 5, Mockito)

**산출물**:
- src/test/java/com/payment/api/app/service/product/ProductServiceTest.java

**작업 항목**:
- [x] ProductServiceTest 클래스 작성
  - @ExtendWith(MockitoExtension.class)
  - @Mock ProductMapper
  - @InjectMocks ProductServiceImpl
  - 테스트 데이터 초기화 (@BeforeEach)

- [x] TC-1: 정상 상품 목록 조회 (첫 페이지)
  - page=0, size=20
  - 상품 20개 조회, totalCount=50
  - 검증: ProductListResponse, totalPages=3

- [x] TC-2: 상품 목록 조회 (마지막 페이지)
  - page=2, size=20
  - 상품 10개 조회, totalCount=50
  - 검증: 마지막 페이지 데이터 정확성

- [x] TC-3: 유효하지 않은 페이지 (음수)
  - page=-1, size=20
  - assertThrows(IllegalArgumentException.class)

- [x] TC-4: 유효하지 않은 페이지 (과도한 size)
  - page=0, size=101
  - assertThrows(IllegalArgumentException.class)

- [x] TC-5: 정상 상품 상세 조회
  - productId=1
  - 상품 정보 반환 확인

- [x] TC-6: 상품 찾을 수 없음
  - productId=999
  - assertThrows(IllegalArgumentException.class)
  - 에러 메시지 검증

- [x] given-when-then 패턴 사용
- [x] assertEquals, assertThrows, verify 사용으로 검증
- [x] doNothing() 체이닝으로 Void 메서드 모킹 (필요 시)

**참고**:
- docs/api-guide.md (테스트 코드 섹션)
- given/when/then 패턴 준수

---

## 🎯 Frontend 개발 작업

### Task F-1: 상품 목록 페이지 UI

**설명**: 상품 목록을 페이징과 함께 표시하는 페이지 구현

**산출물**:
- app/page.tsx (메인 페이지로 변경)
- app/components/product/ProductCard.tsx
- app/components/product/Pagination.tsx

**작업 항목**:
- [x] 메인 페이지(page.tsx) 작성
  - 'use client' 선언
  - 상품 목록 조회 (GET /api/products)
  - 페이지 상태 관리 (currentPage, pageSize)
  - 로딩/에러 상태 표시
  - useEffect로 상품 데이터 로드
  - 그리드 레이아웃 (4열)

- [x] ProductCard 컴포넌트 작성
  - 상품 정보 표시 (이미지, 이름, 가격, 재고)
  - 상품 상세 페이지로 이동 링크
  - 호버 효과 및 반응형 디자인

- [x] Pagination 컴포넌트 작성
  - 현재 페이지 표시 (파란색 강조)
  - 이전/다음 페이지 버튼
  - 페이지 번호 목록 (max 5개 표시)
  - 페이지 변경 시 자동 스크롤

- [x] 반응형 디자인 적용 (모바일/태블릿/데스크톱)

---

### Task F-2: 상품 상세 페이지 UI

**설명**: 특정 상품의 상세 정보를 표시하는 페이지 구현

**산출물**:
- app/products/[productId]/page.tsx

**작업 항목**:
- [x] ProductDetailPage 컴포넌트 작성
  - 'use client' 선언
  - URL 파라미터 productId 추출
  - 상품 상세 조회 (GET /api/products/{productId})
  - 로딩/에러 상태 표시
  - 404 처리 (상품 없음)

- [x] 상품 상세 정보 렌더링
  - 상품 이미지 표시 (폴백 SVG)
  - 상품명, 가격, 재고, 설명 표시
  - 수량 선택 (스핀 버튼으로 ±1)
  - 장바구니 추가 버튼 (준비 단계)
  - 바로 구매하기 버튼 (준비 단계)
  - 목록으로 돌아가기 링크

---

### Task F-3: API 클라이언트 확장

**설명**: 기존 API 클라이언트에 상품 API 추가

**산출물**:
- app/lib/api/product.ts
- app/lib/api/auth.ts (apiRequest 함수 export 추가)

**작업 항목**:
- [x] API 함수 작성
  - `getProducts(page: number, size: number)`: 상품 목록 조회
  - `getProductById(productId: number)`: 상품 상세 조회

- [x] Response 타입 정의
  - Product 인터페이스
  - ProductListResponse 인터페이스

- [x] apiRequest 함수 export 추가
  - auth.ts에서 apiRequest를 export하여 product.ts에서 사용 가능하도록 수정

- [x] 에러 처리
  - 서버 에러 응답 처리
  - 네트워크 에러 처리

---

## ✅ 통합 테스트 체크리스트

- [x] 상품 목록 페이지 로드 (첫 페이지)
- [x] 상품 목록 페이지네이션 동작
- [x] 상품 목록에서 상세 페이지로 이동
- [x] 상품 상세 페이지 로드
- [x] 상품 없음 (404) 페이지 처리
- [x] 페이지 새로고침 시 데이터 유지
- [x] 반응형 디자인 확인 (모바일/태블릿/데스크톱)

---

**최종 수정일**: 2025-10-28
**버전**: 1.1 (완료 항목 마크 추가)
