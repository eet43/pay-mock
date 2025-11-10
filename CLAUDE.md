# 프로젝트 개발 가이드

## 기술 스택 및 버전

- **Frontend**: Next.js 14.2.x, React 18.3.x
- **Backend**: Spring Boot 3.3.1, Java 21
- **Database**: PostgreSQL
- **ORM**: MyBatis

---

## 개발 가이드 문서

각 영역별 상세 가이드는 아래 파일을 참조하세요.
**해당 영역의 작업이 처음 언급될 때 한 번만 읽고, 이후에는 처음 읽은 내용을 기반으로 작업합니다.**

### 기능 개발 시작 가이드
- 경로: `/docs/FEATURE_GUIDE.md`
- **새로운 기능 개발 시 필독**
- 기능 개발 순서, 문서 읽기 순서, 작업 흐름 명시
- 기능별 PRD, TASK, GUIDE 문서 사용 방법 설명

### PRD
- 경로: '/docs/PRD.md'
- 프로젝트 요구사항 및 기능 명세서
- 첫 세션 시작시 반드시 참조, 이후 변경사항이 있을 때마다 업데이트 필요
- 기능별 PRD: `/docs/features/{번호}_{기능}/PRD.md`
  - 각 기능의 상세 요구사항, API 명세, DB 스키마, 에러 케이스 정의

### 기능 작업 목록
- 경로: `/docs/features/{번호}_{기능}/TASK.md`
- 각 기능별 구현 작업 항목 및 순서
- Backend, Frontend 작업 체크리스트
- 첫 읽음: 해당 기능 개발 시작 시 (최초 1회)

### Frontend (FO)
- 경로: `/docs/prd/fo-guide.md`
- Next.js, React 개발 시 반드시 준수
- 컨벤션: `/docs/conventions/fo/fo-convention.md`

### Backend (API)
- 경로: `/docs/api-guide.md`
- Spring Boot API 개발 시 반드시 준수
- **MyBatis XML 매퍼에서 SQL 작성 시에는 Database 가이드도 함께 참조**
- 컨벤션: `/docs/conventions/api/general-convention.md`, `/docs/conventions/api/x2bee-convention.md`

### Database (SQL)
- 경로: `/docs/sql-guide.md`
- PostgreSQL 쿼리 작성 시 반드시 준수
- **MyBatis XML 매퍼의 SQL 작성 시에도 반드시 준수**
- 컨벤션: `/docs/conventions/sql/sql-convention.md`

---

## 작업 방식

### 새로운 기능 개발 시
1. **FEATURE_GUIDE.md 읽기** (최초 1회)
   - 기능 개발 순서와 전체 워크플로우 파악

2. **기능별 PRD 읽기** (해당 기능 개발 시)
   - 예: `/docs/features/01_member/PRD.md`
   - 기능의 상세 요구사항과 API 명세 이해

3. **기능별 TASK 읽기** (해당 기능 개발 시)
   - 예: `/docs/features/01_member/TASK.md`
   - 구현할 작업 항목과 순서 파악

4. **영역별 GUIDE 읽기** (필요에 따라)
   - Backend: `/docs/api-guide.md` + `/docs/conventions/api/x2bee-convention.md` (최초 1회)
   - Frontend: `/docs/fo-guide.md` + `/docs/conventions/fo/fo-convention.md` (최초 1회)
   - Database: `/docs/sql-guide.md` + `/docs/conventions/sql/sql-convention.md` (최초 1회)

5. **개발 시작**
   - Backend: Entity → DTO → Mapper/SQL → Service → Controller → Test
   - Frontend: Component 설계 → UI 구현 → API 연동 → 상태 관리

### 영역별 작업 진행 중
1. **Frontend 작업**이 언급되면 → `/docs/fo-guide.md` + `/docs/conventions/fo/fo-convention.md` 읽기 (최초 1회)
2. **Backend 작업**이 언급되면 → `/docs/api-guide.md` + `/docs/conventions/api/x2bee-convention.md` 읽기 (최초 1회)
3. **Database 작업 또는 MyBatis 쿼리 작성**이 언급되면 → `/docs/sql-guide.md` + `/docs/conventions/sql/sql-convention.md` 읽기 (최초 1회)
4. **Backend 작업 중 MyBatis XML 작성 시** → API 가이드 + Database 가이드 모두 참조
5. 이후 동일 영역 작업은 처음 읽은 가이드를 기반으로 진행

---

## 주의사항

### 코드 수정/생성/삭제 시 필수 원칙

**소스 코드를 생성, 수정, 삭제할 때는 반드시 다른 소스와의 연관사항을 생각해야 합니다.**

1. **생성 전 확인 사항**
   - 기존 코드에서 해당 클래스/패키지를 import하고 있는지 확인
   - 해당 클래스가 다른 파일에서 어떻게 사용되는지 파악
   - 생성할 클래스의 메서드 시그니처가 기존 코드와 일치하는지 확인
   - 필요한 라이브러리나 의존성이 pom.xml에 있는지 확인

2. **수정 시 확인 사항**
   - 메서드 시그니처 변경 시 호출하는 모든 코드 확인
   - 필드명 또는 패키지 변경 시 import 문 영향 범위 확인
   - 반환 타입 변경 시 사용처에서 호환 가능한지 확인

3. **삭제 시 확인 사항**
   - 해당 클래스를 참조하는 모든 코드 확인
   - 사용처가 있는 경우 먼저 리팩토링 후 삭제

4. **예시 (반드시 적용)**
   ```
   ❌ 잘못된 방법:
   - common 패키지에 Response 클래스 생성
   - AuthController에서 import 하고 있지만 확인 안 함

   ✅ 올바른 방법:
   - 먼저 AuthController.java 확인
   - Response<T>의 사용 패턴 파악
   - Response 클래스 구조 설계 (메서드, 필드)
   - 모든 사용처 확인 후 생성
   ```

### 5. **메서드 오버로딩 설계**

   **같은 이름의 메서드도 다양한 호출 패턴을 모두 지원해야 합니다.**

   ```java
   // 예시: Response 클래스
   // 2개 파라미터 호출 지원
   public static <T> Response<T> error(String message, String code)

   // 3개 파라미터 호출도 지원
   public static <T> Response<T> error(String message, String code, T data)

   // 1개 파라미터 호출도 지원
   public static <T> Response<T> error(String message)
   ```

   - AuthController: `error(message, code)` 호출
   - GlobalExceptionHandler: `error(message, code, data)` 호출
   - **모든 호출 패턴을 사전에 파악**하고 메서드 오버로딩 구현

### 6. **문서와 코드의 일관성**

   - 의존성 제거 시 (예: Flyway): pom.xml 변경 + 관련 문서 경로 수정
   - 아키텍처 변경 시 (예: ro/rw 분리 제거): 문서의 패키지 구조와 Mapper 분리 패턴도 함께 수정
   - **문서와 실제 구현이 불일치하면 다음 개발자가 혼란**

### 7. **정책 변경 시 문서화**

   - 로깅 정책 변경: `/docs/api-guide.md`에 새로운 로깅 정책 명시
   - 구조 변경: `/docs/conventions/api/x2bee-convention.md`에 반영
   - **정책 변경을 CLAUDE.md에 기록** → 모든 세션의 개발자가 일관된 방식으로 개발

### 8. **코드 생성 시 최적 순서**

   ```
   1단계: grep으로 사용처 검색
      $ grep -r "Response" --include="*.java"

   2단계: 모든 호출 파일 확인
      - AuthController.java: error(message, code)
      - GlobalExceptionHandler.java: error(message, code, data)
      - ... 등 모든 호출 방식 파악

   3단계: 의존성 확인
      - pom.xml에서 필요한 라이브러리 확인
      - 다른 클래스들과의 관계 파악

   4단계: 필요한 메서드 시그니처 모두 설계
      - success() 메서드들
      - error() 메서드 오버로딩
      - 필드와 생성자

   5단계: 코드 생성
   ```

### 9. **다시는 하지 않을 것**

   - ❌ 에러 메시지만 보고 빨리 코드 생성
   - ❌ 사용처 확인 없이 메서드 시그니처 임의로 설계
   - ❌ 한 파일만 수정하고 연관 파일은 무시
   - ❌ 문서 업데이트는 하면서 코드 구현과 불일치
   - ❌ 새로운 개발 정책을 CLAUDE.md에 기록하지 않음

### 기본 원칙
- 각 가이드는 해당 영역의 코딩 컨벤션과 필수 규칙을 담고 있으므로 반드시 준수
- **MyBatis XML 매퍼 작성 시**: Java 코드는 API 가이드, SQL 쿼리는 Database 가이드 준수
- 가이드에 없는 내용은 일반적인 Best Practice 적용
- 가이드 내용과 충돌 시 가이드 우선

---

## 라이브러리 버전별 주의사항

### Spring Security 6.3+ (Spring Boot 3.3.1)

**변경된 메서드 (Deprecated):**
- ❌ `csrf().disable()` → ✅ `csrf(csrf -> csrf.disable())`
- ❌ `httpBasic().disable()` → ✅ `httpBasic(httpBasic -> httpBasic.disable())`
- ❌ `formLogin().disable()` → ✅ `formLogin(formLogin -> formLogin.disable())`

**적용 파일:**
- `api/src/main/java/com/payment/api/app/config/SecurityConfig.java`

**규칙:**
- 코드 생성/수정 시 항상 pom.xml에서 라이브러리 버전 확인
- Spring Boot 3.3.1+ 사용 시 람다식 기반의 DSL 문법 사용 필수

---

## 세션 관리 및 인증 (2025-10-30 추가)

### 세션 아키텍처
- **Backend**: Spring Session + Redis (JSESSIONID 저장)
- **Frontend**: 쿠키 기반 자동 전송 (credentials: 'include')
- **유지성**: 새로고침 시 AuthProvider가 getMember() 호출로 세션 복구

### 구현 파일
| 파일 | 역할 | 수정 항목 |
|------|------|---------|
| `api/src/main/resources/application.yml` | 쿠키 설정 | HttpOnly, SameSite=Lax, Path=/api |
| `api/src/main/java/.../util/SessionUtils.java` | 세션 추출 유틸 | getMemberId(), getMemberIdRequired(), getEmail() |
| `fo/app/components/provider/AuthProvider.tsx` | 세션 동기화 | useEffect에서 getMember() 호출, credentials: 'include' |
| `fo/app/layout.tsx` | 레이아웃 통합 | AuthProvider로 모든 페이지 래핑 |
| `api/src/main/java/.../controller/order/OrderController.java` | 세션 활용 | SessionUtils.getMemberIdRequired() 사용 |

### 동작 흐름
```
1. 사용자 로그인
   → 로그인 API 호출 (POST /auth/login)
   → Backend: JSESSIONID 쿠키 발급 + Redis 세션 저장
   → 쿠키 자동 저장 (credentials: 'include')

2. 페이지 새로고침
   → 브라우저: 저장된 JSESSIONID 쿠키 자동 포함
   → AuthProvider.useEffect() 실행
   → getMember() 호출 (쿠키 자동 전송)
   → Backend: 세션 검증 후 회원정보 반환
   → authStore 동기화 → UI 업데이트

3. 세션 만료
   → Redis에서 JSESSIONID 제거
   → getMember() 호출 시 401 Unauthorized
   → AuthProvider: 에러 무시, setMember(null)
   → UI: 로그인 상태 초기화, 로그인 페이지로 이동
```

### Controller에서 memberId 추출 방식
```java
// ❌ 이전 방식 (하드코딩)
Long memberId = 1L;

// ✅ 현재 방식 (SessionUtils 사용)
Long memberId = SessionUtils.getMemberIdRequired();
```

### SessionUtils 메서드
| 메서드 | 반환값 | 설명 |
|--------|------|------|
| `getMemberId()` | Long 또는 null | 세션에서 memberId 추출 (없으면 null) |
| `getMemberIdRequired()` | Long | 세션에서 memberId 추출 (없으면 예외) |
| `getEmail()` | String 또는 null | 세션에서 email 추출 |

### 주의사항
- **jakarta.servlet 사용**: Spring Boot 3.3.1+는 javax → jakarta로 변경
- **HttpOnly 쿠키**: JavaScript에서 접근 불가 (XSS 방지)
- **SameSite=Lax**: CSRF 공격 방지
- **credentials: 'include'**: fetch에서 필수 설정 (쿠키 자동 포함)
- **readOnly 트랜잭션**: getMember()는 @Transactional(readOnly=true) 권장

### 테스트 검증 항목
- [ ] 새로고침 후 로그인 상태 유지 (AuthProvider 로그 확인)
- [ ] 로그아웃 후 getMember() 호출 시 401 에러
- [ ] SessionUtils.getMemberIdRequired() - 미로그인 시 IllegalArgumentException 발생
- [ ] 쿠키 개발자도구 확인 (Name: JSESSIONID, HttpOnly: true)

---

## 주문 관리 기능 (2025-10-30 추가)

### 구현 상태
**완료**: Backend Service, Controller, Frontend Components, AuthProvider

### 핵심 기능
1. **주문서 생성** (조회만, DB 저장 X)
   - POST /api/orders/sheet
   - 장바구니 또는 상품상세에서 호출
   - OrderSheetResponse 반환 (메모리에만 존재)

2. **주문 목록 조회** (마이페이지)
   - GET /api/orders?page=0&size=10
   - OrderListResponse 반환 (totalCount, totalPages 포함)
   - Frontend에서 페이징 계산

3. **부분취소** (상품별)
   - POST /api/orders/{orderId}/cancel-items
   - OrderItem 상태 업데이트 (item_status='CANCELLED')
   - PaymentService.refundPayment() 호출
     - 카드 환불 우선
     - 적립금 환불 (남은 금액)

### API 명세
| 메서드 | 엔드포인트 | 요청 | 응답 |
|--------|-----------|------|------|
| POST | /api/orders/sheet | CreateOrderSheetRequest | OrderSheetResponse |
| GET | /api/orders/{orderId} | - | OrderResponse |
| GET | /api/orders?page=0&size=10 | - | OrderListResponse |
| POST | /api/orders/{orderId}/cancel-items | CancelOrderItemRequest | Response<Void> |

### Frontend 컴포넌트
- `AuthProvider.tsx`: 세션 동기화 (모든 페이지 래핑)
- `OrderList.tsx`: 주문 목록 + 페이징 (마이페이지)
- `OrderItemCancelModal.tsx`: 부분취소 모달
- `mypage/page.tsx`: 마이페이지 통합

### 다음 세션 작업
- 단위 테스트 (OrderServiceTest)
- 통합 테스트 (API, AuthProvider, DB)
- E2E 테스트 (Playwright)
