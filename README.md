# 다중 결제수단 통합 결제 시스템

신용카드와 적립금을 조합하여 결제할 수 있는 전자상거래 결제 플랫폼입니다. 복수 PG사(이니시스, 토스페이)를 지원하는 확장 가능한 결제 시스템입니다.

## 📚 기술 스택

| 영역 | 기술 |
|------|------|
| **Frontend** | Next.js 14.2.x, React 18.3.x, TypeScript |
| **Backend** | Spring Boot 3.3.1, Java 21 |
| **Database** | PostgreSQL |
| **ORM** | MyBatis |
| **Session** | Spring Session + Redis |

## 🏗️ 프로젝트 구조

```
.
├── api/                    # Spring Boot Backend
│   ├── src/main/java/     # Java 소스 코드
│   ├── src/main/resources/ # SQL, yml 설정
│   ├── src/test/java/     # 단위 테스트
│   └── pom.xml            # Maven 의존성
├── fo/                     # Next.js Frontend
│   ├── app/               # 페이지 및 컴포넌트
│   ├── package.json       # npm 의존성
│   └── next.config.js     # Next.js 설정
└── docs/                  # 개발 문서
```

## 📖 핵심 문서 가이드

개발을 시작하기 전에 아래 문서들을 읽어주세요.

### 📋 프로젝트 개발 가이드
- **파일**: `CLAUDE.md`
- **내용**: 전체 개발 프로세스, 작업 방식, 주의사항
- **읽을 때**: 프로젝트 첫 시작 시

### 📋 기능 개발 프로세스
- **파일**: `docs/FEATURE_GUIDE.md`
- **내용**: 새로운 기능 개발 순서, 문서 읽기 순서, 작업 흐름
- **읽을 때**: 새 기능 개발 시작 시 (최초 1회)

### 📋 전체 요구사항 정의
- **파일**: `docs/PRD.md`
- **내용**: 프로젝트 전체 요구사항, 기술 아키텍처, 성공 지표
- **읽을 때**: 첫 세션 시작 시 필독, 이후 변경사항 발생 시

### 📋 기능별 상세 문서

| 기능 | PRD | TASK |
|------|-----|------|
| 회원 관리 | `docs/features/01_member/PRD.md` | `docs/features/01_member/TASK.md` |
| 상품 관리 | `docs/features/02_product/PRD.md` | `docs/features/02_product/TASK.md` |
| 장바구니 | `docs/features/03_cart/PRD.md` | `docs/features/03_cart/TASK.md` |
| 주문 관리 | `docs/features/04_order/PRD.md` | `docs/features/04_order/TASK.md` |
| 적립금 관리 | `docs/features/05_points/PRD.md` | `docs/features/05_points/TASK.md` |
| 결제 처리 | `docs/features/06_payment/PRD.md` | `docs/features/06_payment/TASK.md` |

### 💻 영역별 개발 가이드

#### Backend 개발
- **API 가이드**: `docs/api-guide.md` - Spring Boot 코딩 컨벤션
- **API 컨벤션**: `docs/conventions/api/general-convention.md`, `x2bee-convention.md`
- **읽을 때**: Backend 작업 시작 시 (최초 1회)

#### Frontend 개발
- **FO 가이드**: `docs/fo-guide.md` - Next.js 개발 가이드
- **FO 컨벤션**: `docs/conventions/fo/fo-convention.md`
- **읽을 때**: Frontend 작업 시작 시 (최초 1회)

#### Database 개발
- **SQL 가이드**: `docs/sql-guide.md` - PostgreSQL 코딩 컨벤션
- **SQL 컨벤션**: `docs/conventions/sql/sql-convention.md`
- **읽을 때**: Database/MyBatis 작업 시 (최초 1회)

## 🚀 시작하기

### 사전 요구사항
- Java 21
- Node.js 18+
- PostgreSQL
- Redis

### Backend 실행
```bash
cd api
mvn clean install
mvn spring-boot:run
```

### Frontend 실행
```bash
cd fo
npm install
npm run dev
```

## ✨ 주요 기능

### 1. 회원 관리
- 회원 가입/로그인
- 세션 기반 인증 (Spring Session + Redis)
- 회원 정보 조회 및 수정

### 2. 상품 및 장바구니
- 상품 목록 조회
- 장바구니 추가/수정/삭제
- 주문서 생성 (메모리 기반)

### 3. 주문 및 결제
- 주문 생성 및 조회
- 다중 결제수단 지원 (신용카드 + 적립금)
- PG사 연동 (이니시스, 토스페이)
- 부분 취소 지원

### 4. 적립금 관리
- 적립금 조회
- 결제 시 적립금 사용
- 취소 시 적립금 환불

## 📝 개발 워크플로우

```
1. 기능 개발 시작
   ↓
2. FEATURE_GUIDE.md 읽기
   ↓
3. 해당 기능의 PRD.md 읽기
   ↓
4. 해당 기능의 TASK.md 읽기
   ↓
5. 필요한 영역(Backend/Frontend/DB) 가이드 읽기
   ↓
6. 구현 시작 (체크리스트 항목 완료)
   ↓
7. 테스트 및 검증
```

## 🔐 중요 구현 사항

### 세션 아키텍처
- **저장소**: Redis (JSESSIONID 저장)
- **쿠키 설정**: HttpOnly, SameSite=Lax
- **Frontend**: `credentials: 'include'` 필수

### 결제 처리
- 신용카드 결제 → 적립금 결제 순서
- 취소 시 역순으로 환불
- 모든 결제 로그 저장

## 📌 주의사항

1. **코드 수정 시**: 다른 파일의 사용처를 항상 확인
2. **메서드 생성 시**: 모든 호출 패턴을 사전에 파악하여 오버로딩 구현
3. **문서 수정 시**: 코드와 문서의 일관성 유지
4. **Spring Boot 3.3.1+**: 람다식 기반 DSL 문법 필수 사용

## 📞 문의

프로젝트 관련 질문은 `CLAUDE.md`의 주의사항 섹션을 참조하거나, 각 영역별 가이드 문서를 확인해주세요.
