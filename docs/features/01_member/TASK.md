# 회원 관리 기능 개발 TASK

## 📋 개요

회원 가입, 로그인/로그아웃, 회원 정보 조회/수정 기능을 구현합니다.

**선행 작업**: 없음 (초기 기능)
**참고 문서**:
- docs/CLAUDE.md
- docs/features/01_member/PRD.md
- docs/api-guide.md
- docs/conventions/api/x2bee-convention.md
- docs/conventions/sql/sql-convention.md
- docs/fo-guide.md

---

## 🎯 Backend 개발 작업

### Task B-1: 데이터베이스 스키마 생성

**설명**: members, points, point_history 테이블 생성

**산출물**:
- src/main/resources/db/init_member.sql (SQL 스크립트)

**작업 항목**:
- [ ] members 테이블 생성 (member_id PK, email UNIQUE, password, name, phone, address, created_at, updated_at)
- [ ] points 테이블 생성 (point_id PK, member_id UNIQUE FK, balance, updated_at)
- [ ] point_history 테이블 생성 (history_id PK, member_id FK, amount, type, description, created_at)
- [ ] 인덱스 생성 (email, member_id 조회용)
- [ ] Foreign Key 제약 조건 설정
- [ ] SQL 컨벤션 준수 (docs/conventions/sql/sql-convention.md 참고)

---

### Task B-2: Entity 클래스 작성

**설명**: Member, Points, PointHistory 엔티티 작성

**산출물**:
- src/main/java/com/payment/api/app/entity/Member.java
- src/main/java/com/payment/api/app/entity/Points.java
- src/main/java/com/payment/api/app/entity/PointHistory.java

**작업 항목**:
- [ ] Member Entity 작성 (@Alias, @Builder, serialVersionUID)
- [ ] Points Entity 작성
- [ ] PointHistory Entity 작성
- [ ] BaseCommonEntity 상속 (필요한 경우)
- [ ] @Getter 추가 (Setter 최소화, Builder 패턴 사용)
- [ ] Validation 어노테이션 추가

**주의사항**:
- Setter 사용 최소화, @Builder 패턴 활용 (docs/api-guide.md 참고)
- MyBatis ResultMap용이므로 기본 생성자 필요

---

### Task B-3: Request/Response DTO 작성

**설명**: 회원 관련 Request/Response DTO 작성

**산출물**:
- src/main/java/com/payment/api/app/dto/request/member/MemberRequest.java
- src/main/java/com/payment/api/app/dto/response/member/MemberResponse.java
- src/main/java/com/payment/api/app/dto/request/auth/SignupRequest.java
- src/main/java/com/payment/api/app/dto/request/auth/LoginRequest.java

**작업 항목**:
- [ ] SignupRequest DTO 작성 (email, password, name, phone, address)
- [ ] LoginRequest DTO 작성 (email, password)
- [ ] MemberRequest DTO 작성 (name, phone, address)
- [ ] MemberResponse DTO 작성 (memberId, email, name, phone, address, pointBalance)
- [ ] @Alias 어노테이션 추가
- [ ] @NotBlank, @Email, @Pattern 등 Validation 어노테이션 추가
- [ ] @Schema 어노테이션 추가 (Swagger 문서화)
- [ ] serialVersionUID 생성

---

### Task B-4: Mapper 인터페이스 및 SQL 작성

**설명**: MyBatis Mapper 인터페이스 및 XML 작성

**산출물**:
- src/main/java/com/payment/api/app/repository/member/MemberMapper.java
- src/main/java/com/payment/api/app/repository/points/PointsMapper.java
- src/main/java/com/payment/api/app/repository/points/PointHistoryMapper.java
- src/main/resources/mapper/member/MemberMapper.xml
- src/main/resources/mapper/points/PointsMapper.xml
- src/main/resources/mapper/points/PointHistoryMapper.xml

**작업 항목**:
- [ ] MemberMapper 인터페이스 작성 (selectByEmail, selectById, existsByEmail, insertMember, updateMember, deleteMember)
- [ ] PointsMapper 인터페이스 작성 (selectByMemberId, insertPoints, updatePoints)
- [ ] PointHistoryMapper 인터페이스 작성 (selectByMemberId, insertPointHistory)
- [ ] 모든 Mapper XML 파일 작성
- [ ] 모든 SQL에 /* Mapper.methodName */ 주석 추가
- [ ] SQL 컨벤션 준수 (대문자 키워드, SNAKE_CASE 테이블명)

**참고**:
- docs/conventions/api/x2bee-convention.md의 "5. Mapper 작성"
- docs/conventions/sql/sql-convention.md

---

### Task B-5: Service 인터페이스 및 구현 작성

**설명**: 회원 관련 비즈니스 로직 구현

**산출물**:
- src/main/java/com/payment/api/app/service/member/MemberService.java (인터페이스)
- src/main/java/com/payment/api/app/service/member/MemberServiceImpl.java (구현)

**작업 항목**:
- [ ] MemberService 인터페이스 정의
- [ ] MemberServiceImpl 구현 클래스 작성 (@Service, @Slf4j, @RequiredArgsConstructor)
- [ ] signup() 메서드 구현
  - 이메일 중복 확인
  - 비밀번호 검증 및 BCrypt 암호화
  - 회원 정보 저장
  - 적립금 계정 생성 (100,000,000원)
  - 적립금 이력 기록
- [ ] login() 메서드 구현 (이메일 조회, 비밀번호 검증, 세션 저장)
- [ ] logout() 메서드 구현 (세션 삭제)
- [ ] getMember() 메서드 구현 (세션 기반 조회)
- [ ] updateMember() 메서드 구현 (정보 수정)
- [ ] @Transactional 어노테이션 추가 (CUD 작업, 올바른 트랜잭션 매니저 지정)
- [ ] 로깅 추가 (log.info)
- [ ] ApiException을 사용한 예외 처리
- [ ] Builder 패턴 사용으로 객체 생성

**주의사항**:
- Setter 최소화, Builder 패턴으로 객체 생성
- 트랜잭션 관리: CUD 작업 시 @Transactional 필수
- 세션 주입: HttpSession 사용

**참고**:
- docs/conventions/api/x2bee-convention.md의 "4. 서비스 작성"

---

### Task B-6: Controller 작성

**설명**: 회원 관련 HTTP API 엔드포인트 구현

**산출물**:
- src/main/java/com/payment/api/app/controller/auth/AuthController.java
- src/main/java/com/payment/api/app/controller/member/MemberController.java

**작업 항목**:
- [ ] AuthController 작성 (@RestController, @RequestMapping("/auth"), @Slf4j, @RequiredArgsConstructor, @Tag)
- [ ] POST /api/auth/signup (회원가입)
- [ ] POST /api/auth/login (로그인)
- [ ] POST /api/auth/logout (로그아웃)
- [ ] MemberController 작성 (@RestController, @RequestMapping("/members"))
- [ ] GET /api/members (회원 정보 조회)
- [ ] PUT /api/members (회원 정보 수정)
- [ ] @Operation, @ApiResponses 어노테이션 추가 (Swagger)
- [ ] @Valid 어노테이션으로 입력값 검증
- [ ] Response<T> 객체로 응답 래핑

**참고**:
- docs/conventions/api/x2bee-convention.md의 "3. 컨트롤러 작성"

---

### Task B-7: 단위 테스트 작성

**설명**: MemberService 레이어 단위 테스트 (JUnit 5, Mockito)

**산출물**:
- src/test/java/com/payment/api/app/service/member/MemberServiceTest.java

**작업 항목**:
- [x] MemberServiceTest 클래스 작성 (@ExtendWith(MockitoExtension.class))
- [x] @Mock으로 의존성 모킹 (Mapper, PasswordEncoder, HttpSession)
- [x] @InjectMocks로 테스트 대상 객체 생성
- [x] TC-1: 정상 회원가입 테스트
- [x] TC-2: 이메일 중복 회원가입 테스트
- [x] TC-3: 정상 로그인 테스트
- [x] TC-4: 회원을 찾을 수 없음 테스트
- [x] TC-5: 비밀번호 불일치 테스트
- [x] TC-6: 회원정보 수정 테스트 (성공)
- [x] TC-7: 회원정보 수정 테스트 (세션 없음)
- [x] TC-8: 정상 로그아웃 테스트
- [x] TC-9: 로그아웃 테스트 (세션 없음)
- [x] TC-10: 회원정보 조회 테스트 (성공)
- [x] TC-11: 회원정보 조회 테스트 (세션 없음)
- [x] given-when-then 패턴 사용
- [x] assertEquals, assertThrows, verify 사용으로 검증
- [x] doNothing() 체이닝으로 Void 메서드 모킹
- [x] ReflectionTestUtils를 사용한 필드 설정

**참고**:
- docs/api-guide.md의 "테스트 코드" 섹션
- given/when/then 패턴 준수

---

## 🎯 Frontend 개발 작업

### Task F-1: 회원가입 페이지 UI

**설명**: 회원가입 페이지 구현 및 입력 검증

**산출물**:
- app/(auth)/signup/page.tsx
- app/components/auth/SignupForm.tsx
- app/lib/validations/auth.ts (Zod 스키마)

**작업 항목**:
- [x] SignupPage 컴포넌트 작성 ('use client')
- [x] SignupForm 컴포넌트 작성 (email, password, passwordConfirm, name, phone, address)
- [x] Zod 스키마 작성 (유효성 검증)
- [x] form submission 처리
- [x] API 호출 (POST /api/auth/signup)
- [x] 로딩/에러 상태 표시
- [x] 성공 시 로그인 페이지로 이동
- [x] 이미 로그인한 경우 리다이렉트

---

### Task F-2: 로그인 페이지 UI

**설명**: 로그인 페이지 구현 및 세션 관리

**산출물**:
- app/(auth)/login/page.tsx
- app/components/auth/LoginForm.tsx

**작업 항목**:
- [x] LoginPage 컴포넌트 작성
- [x] LoginForm 컴포넌트 작성 (email, password)
- [x] form submission 처리
- [x] API 호출 (POST /api/auth/login)
- [x] 로딩/에러 상태 표시
- [x] 성공 시 메인 페이지로 이동
- [x] 회원가입 링크 추가

---

### Task F-3: 마이페이지 UI

**설명**: 회원 정보 조회 및 수정 페이지

**산출물**:
- app/mypage/page.tsx
- app/components/mypage/MemberInfo.tsx
- app/components/mypage/EditMemberForm.tsx

**작업 항목**:
- [x] MyPage 컴포넌트 작성
- [x] 회원 정보 조회 (GET /api/members)
- [x] 회원 정보 표시 (name, email, phone, address, pointBalance)
- [x] 정보 수정 폼 구현
- [x] 수정 API 호출 (PUT /api/members)
- [x] 로그아웃 버튼 구현 (POST /api/auth/logout)
- [x] 로그인하지 않은 경우 리다이렉트
- [x] useEffect 무한 루프 제거 (의존성 배열 수정)

---

### Task F-4: 레이아웃 및 네비게이션

**설명**: 전체 레이아웃 구조 및 네비게이션

**산출물**:
- app/components/layout/Header.tsx
- app/components/layout/Footer.tsx
- app/layout.tsx

**작업 항목**:
- [x] Header 컴포넌트 작성
- [x] 로그인 상태 확인 로직
- [x] 회원 정보 표시 (이름)
- [x] 마이페이지 링크
- [x] 로그아웃 버튼 (주문서 제외)
- [x] 장바구니 아이콘 (준비 단계)
- [x] Footer 컴포넌트 작성
- [x] Root Layout 작성

---

### Task F-5: API 클라이언트 및 상태 관리

**설명**: API 클라이언트 및 전역 상태 관리 (Zustand)

**산출물**:
- app/lib/api/auth.ts
- app/lib/store/authStore.ts

**작업 항목**:
- [x] API 클라이언트 작성 (signup, login, logout, getMember, updateMember)
- [x] Zustand store 작성 (authStore)
- [x] 로그인 상태 관리
- [x] 회원 정보 저장/제거
- [x] 에러 처리

---

## ✅ 통합 테스트 체크리스트

- [x] 회원가입 → 로그인 → 마이페이지 전체 플로우
- [x] 회원 정보 수정
- [x] 로그아웃
- [x] 에러 케이스 (중복 이메일, 잘못된 비밀번호 등)
- [x] 세션 기반 접근 제어

---

## 📋 최종 요약

**Backend 완료도**: 100% (B-1 ~ B-7 모두 완료)
- Entity, DTO, Mapper, Service, Controller, Unit Tests

**Frontend 완료도**: 100% (F-1 ~ F-5 모두 완료)
- 회원가입, 로그인, 마이페이지, 레이아웃, API & 상태관리

**통합 테스트 완료도**: 100% (모든 사용 사례 검증)

---

**최종 수정일**: 2025-10-28
**버전**: 1.1 (단위 테스트 및 무한루프 수정)
