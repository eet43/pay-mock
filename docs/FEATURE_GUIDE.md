# 기능별 개발 가이드

## 📖 개발 절차

각 기능을 개발하기 전에 **다음 순서대로** 문서를 읽어야 합니다:

```
1. CLAUDE.md 읽기
   └─ 프로젝트 기본 설정 및 컨벤션 확인

2. 기능별 PRD 읽기 (docs/features/{번호}_{기능}/PRD.md)
   └─ 해당 기능의 요구사항 및 API 명세 확인

3. 기능별 TASK 읽기 (docs/features/{번호}_{기능}/TASK.md)
   └─ 구현할 작업 항목 및 순서 파악

4. 영역별 GUIDE 문서 읽기
   ├─ Backend: docs/api-guide.md + docs/conventions/api/x2bee-convention.md
   ├─ Frontend: docs/fo-guide.md + docs/conventions/fo/fo-convention.md
   └─ Database: docs/sql-guide.md + docs/conventions/sql/sql-convention.md

5. 개발 시작
   └─ Backend: Entity → DTO → Mapper/SQL → Service → Controller → Test
   └─ Frontend: Component 설계 → UI 구현 → API 연동 → 상태 관리
```

---

## 🎯 기능별 개발 순서

| # | 기능 | 문서 | 선행 작업 | 예상 기간 |
|---|------|------|---------|---------|
| 1 | 회원 관리 | [docs/features/01_member/](docs/features/01_member/) | 없음 | 3-4일 |
| 2 | 상품 관리 | docs/features/02_product/ | 회원 관리 | 2-3일 |
| 3 | 장바구니 관리 | docs/features/03_cart/ | 상품 관리 | 2-3일 |
| 4 | 적립금 관리 | docs/features/05_points/ | 회원 관리 | 2-3일 |
| 5 | 주문 관리 | docs/features/04_order/ | 장바구니, 적립금 | 3-4일 |
| 6 | 결제 처리 | docs/features/06_payment/ | 주문 관리 | 5-7일 |

---

## 📁 기능별 문서 구조

```
docs/features/
├── 01_member/                    # 회원 관리
│   ├── PRD.md                   # 상세 요구사항
│   └── TASK.md                  # 개발 작업 리스트
│
├── 02_product/                   # 상품 관리
│   ├── PRD.md
│   └── TASK.md
│
├── 03_cart/                      # 장바구니 관리
│   ├── PRD.md
│   └── TASK.md
│
├── 04_order/                     # 주문 관리
│   ├── PRD.md
│   └── TASK.md
│
├── 05_points/                    # 적립금 관리
│   ├── PRD.md
│   └── TASK.md
│
└── 06_payment/                   # 결제 처리
    ├── PRD.md
    └── TASK.md
```

---

## 💡 GUIDE 문서 사용 방법

### Backend 개발 시 참고할 문서

1. **docs/api-guide.md**
   - 프로젝트 개발 원칙
   - 레이어 아키텍처
   - 테스트 코드 작성
   - **Lombok & Builder 패턴 활용** (Setter 최소화)

2. **docs/conventions/api/general-convention.md**
   - 소스 파일 작성 규칙
   - 네이밍 컨벤션
   - 주석 작성 규칙

3. **docs/conventions/api/x2bee-convention.md**
   - 패키지 구조
   - 컨트롤러 작성
   - 서비스 작성
   - Mapper 작성
   - DTO/Entity 작성
   - 오류 처리

### Frontend 개발 시 참고할 문서

1. **docs/fo-guide.md**
   - 프로젝트 개발 원칙
   - 기술 스택 및 필수 패키지 (Zod, Zustand)

2. **docs/conventions/fo/fo-convention.md**
   - 코딩 규칙
   - 컴포넌트화 (필수)
   - 에러 핸들링
   - 데이터 페칭
   - 상태 관리 (Zustand)
   - 파일 및 폴더 구조
   - TypeScript 규칙

### Database 개발 시 참고할 문서

1. **docs/sql-guide.md**
   - 복잡한 쿼리 및 최적화

2. **docs/conventions/sql/sql-convention.md**
   - SQL 작성 기준
   - 쿼리 최적화
   - PostgreSQL 특화 함수

---

## 🔍 PRD vs TASK vs GUIDE 역할

### PRD (Product Requirements Document)
- **목적**: 기능의 "무엇을" 정의
- **내용**:
  - 기능 개요
  - 요구사항 명세
  - API 명세 (Request/Response)
  - 데이터베이스 스키마
  - 에러 케이스
- **사용 시점**: 기능 개발 시작 전, 요구사항 이해

### TASK (Task List)
- **목적**: 기능의 "어떻게" 구현할지 정의
- **내용**:
  - 순차적 개발 작업
  - Backend 작업 (DB, Entity, DTO, Mapper, Service, Controller, Test)
  - Frontend 작업 (UI Component, API Client, State Management)
  - 각 작업의 산출물
  - 체크리스트
- **사용 시점**: 개발 중 진행 상황 추적, 작업 우선순위 파악

### GUIDE (Development Guide)
- **목적**: 개발 "방법 및 규칙" 제시
- **내용**:
  - 코딩 컨벤션
  - 코드 작성 예시
  - 디자인 패턴
  - 테스트 작성 방법
  - 성능 최적화 팁
- **사용 시점**: 실제 코드 작성 시 참고

---

## 🚀 개발 워크플로우 예시

### 회원 관리 기능 개발 예시

```
1️⃣ CLAUDE.md 읽기
   └─ 프로젝트 기술 스택, 컨벤션 확인

2️⃣ docs/features/01_member/PRD.md 읽기
   └─ 회원가입, 로그인, 마이페이지 요구사항 파악
   └─ API 명세: POST /api/auth/signup, GET /api/members 등

3️⃣ docs/features/01_member/TASK.md 읽기
   └─ B-1: DB 스키마 생성
   └─ B-2: Entity 작성
   └─ B-3: DTO 작성
   └─ B-4: Mapper/SQL 작성
   └─ B-5: Service 작성
   └─ B-6: Controller 작성
   └─ B-7: 단위 테스트 작성
   └─ F-1~5: Frontend UI 개발

4️⃣ Backend 개발 시작

   B-1: DB 스키마
   └─ docs/conventions/sql/sql-convention.md 읽기
   └─ SQL 작성 (members, points, point_history 테이블)

   B-2: Entity 작성
   └─ docs/api-guide.md 읽기 (Lombok & Builder 패턴)
   └─ docs/conventions/api/x2bee-convention.md의 "6. DTO/Entity 작성" 읽기
   └─ Member, Points, PointHistory Entity 작성
   └─ @Alias, @Builder 추가

   B-3: DTO 작성
   └─ docs/conventions/api/x2bee-convention.md의 "6. DTO/Entity 작성" 읽기
   └─ SignupRequest, LoginRequest, MemberRequest, MemberResponse 작성

   B-4: Mapper/SQL 작성
   └─ docs/conventions/api/x2bee-convention.md의 "5. Mapper 작성" 읽기
   └─ MemberMapper, MemberTrxMapper 인터페이스 작성
   └─ Mapper XML 작성 (SQL 컨벤션 준수)

   B-5: Service 작성
   └─ docs/conventions/api/x2bee-convention.md의 "4. 서비스 작성" 읽기
   └─ MemberService 인터페이스, MemberServiceImpl 구현
   └─ signup(), login(), logout(), getMember(), updateMember() 구현
   └─ Builder 패턴으로 객체 생성

   B-6: Controller 작성
   └─ docs/conventions/api/x2bee-convention.md의 "3. 컨트롤러 작성" 읽기
   └─ AuthController, MemberController 작성
   └─ 모든 endpoint 구현

   B-7: 테스트 작성
   └─ docs/api-guide.md의 "테스트 코드" 섹션 읽기
   └─ MemberServiceTest 작성 (given-when-then 패턴)

5️⃣ Frontend 개발 시작

   F-1: 회원가입 페이지
   └─ docs/fo-guide.md 읽기
   └─ docs/conventions/fo/fo-convention.md 읽기
   └─ SignupPage, SignupForm 컴포넌트 작성
   └─ Zod 스키마로 검증

   F-2: 로그인 페이지
   └─ LoginPage, LoginForm 컴포넌트 작성

   F-3: 마이페이지
   └─ MyPage, MemberInfo, EditMemberForm 컴포넌트 작성

   F-4: 레이아웃
   └─ Header, Footer, Layout 컴포넌트 작성

   F-5: API 클라이언트 & 상태 관리
   └─ API 클라이언트 (lib/api/auth.ts)
   └─ Zustand store (lib/store/authStore.ts)

6️⃣ 통합 테스트
   └─ 회원가입 → 로그인 → 마이페이지 → 정보 수정 → 로그아웃 전체 플로우 테스트

7️⃣ 다음 기능으로 이동
   └─ 02_product (상품 관리)
```

---

## ✅ 체크리스트

### Backend 개발 완료 기준
- [ ] 모든 Entity/DTO 작성 완료
- [ ] 모든 Mapper/SQL 작성 완료
- [ ] Service 인터페이스 및 구현 완료
- [ ] Controller 작성 완료
- [ ] 단위 테스트 작성 및 모두 통과
- [ ] Swagger 자동 문서 생성 확인
- [ ] 코드 리뷰 및 컨벤션 준수 확인

### Frontend 개발 완료 기준
- [ ] 모든 UI 컴포넌트 작성 완료
- [ ] 라우팅 설정 완료
- [ ] API 클라이언트 작성 완료
- [ ] 상태 관리 (Zustand) 작성 완료
- [ ] 모든 페이지 렌더링 확인
- [ ] 실제 API 연동 테스트 완료
- [ ] 에러 핸들링 구현 완료

### 통합 테스트 완료 기준
- [ ] Backend & Frontend 통합 테스트 완료
- [ ] 모든 에러 시나리오 테스트 완료
- [ ] 성능 요구사항 확인
- [ ] 보안 요구사항 확인

---

## 📞 참고 링크

- [전체 PRD](docs/prd/PRD.md)
- [API 개발 가이드](docs/api-guide.md)
- [Frontend 개발 가이드](docs/fo-guide.md)
- [SQL 개발 가이드](docs/sql-guide.md)

---

**최종 수정일**: 2025-10-27
**버전**: 1.0
