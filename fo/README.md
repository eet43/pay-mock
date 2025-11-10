# Payment Frontend (FO)

Next.js 14.2.x 기반의 결제 시스템 프론트엔드입니다.

## 기술 스택

- **Framework**: Next.js 14.2.x
- **React**: 18.3.x
- **Language**: TypeScript
- **Styling**: Tailwind CSS 3.4.x
- **State Management**: Zustand
- **Validation**: Zod
- **HTTP Client**: Axios
- **Package Manager**: npm/yarn

## 프로젝트 구조

```
fo/
├── app/
│   ├── (auth)/
│   │   ├── signup/page.tsx (회원가입 페이지)
│   │   └── login/page.tsx (로그인 페이지)
│   ├── mypage/
│   │   └── page.tsx (마이페이지)
│   ├── components/
│   │   ├── auth/ (인증 관련 컴포넌트)
│   │   ├── layout/ (레이아웃 컴포넌트)
│   │   └── mypage/ (마이페이지 컴포넌트)
│   ├── lib/
│   │   ├── api/ (API 클라이언트)
│   │   ├── store/ (Zustand 스토어)
│   │   └── validations/ (Zod 스키마)
│   ├── layout.tsx (루트 레이아웃)
│   ├── page.tsx (홈 페이지)
│   └── globals.css (글로벌 스타일)
├── public/
│   └── (정적 파일)
├── package.json (의존성)
├── tsconfig.json (TypeScript 설정)
├── next.config.js (Next.js 설정)
├── tailwind.config.ts (Tailwind 설정)
├── postcss.config.js (PostCSS 설정)
├── README.md (이 파일)
└── .gitignore
```

## 개발 가이드

자세한 개발 가이드는 `/docs/fo-guide.md`를 참조하세요.

### 주요 개발 원칙

1. **Component First**: 재사용 가능하고 구성 가능한 UI 컴포넌트 중심
2. **Mobile First**: 모바일 우선 반응형 설계
3. **Performance**: 3초 미만의 로드 시간 목표
4. **Accessibility**: WCAG 준수, ARIA 라벨, 키보드 네비게이션
5. **Type Safety**: TypeScript를 활용한 타입 안정성
6. **컨벤션 준수**: docs/conventions/fo/fo-convention.md 참조

## 설정

### 환경 변수

`.env.local` 파일을 생성하고 다음을 추가하세요:

```env
NEXT_PUBLIC_API_BASE_URL=http://localhost:8080/api
```

### 의존성 설치

```bash
# npm 사용
npm install

# yarn 사용
yarn install
```

## 실행

### 개발 모드

```bash
npm run dev
# 또는
yarn dev
```

애플리케이션은 [http://localhost:3000](http://localhost:3000)에서 실행됩니다.

### 프로덕션 빌드

```bash
npm run build
npm start
```

### 타입 체크

```bash
npm run type-check
# 또는
yarn type-check
```

## 주요 기능

### 회원 관리
- **회원가입**: 이메일, 비밀번호, 개인 정보 입력
- **로그인**: 이메일, 비밀번호 인증
- **마이페이지**: 회원 정보 조회 및 수정
- **로그아웃**: 세션 종료

### 상태 관리
Zustand를 사용한 전역 상태 관리:
- 로그인 상태
- 사용자 정보
- 에러 메시지

### API 통신
Axios를 사용한 REST API 통신:
- 자동 요청/응답 변환
- 에러 처리
- 인터셉터를 통한 전역 설정

### 폼 유효성 검증
Zod를 사용한 클라이언트 사이드 검증:
- 이메일 형식 검증
- 비밀번호 강도 검증
- 필드 필수 여부 검증

## 페이지 구조

### 공개 페이지
- `/` - 홈페이지
- `/signup` - 회원가입
- `/login` - 로그인

### 보호된 페이지
- `/mypage` - 마이페이지 (로그인 필수)

## 컴포넌트 가이드

### 컴포넌트 작성 규칙

1. **Props 인터페이스 정의**
```typescript
interface ComponentProps {
  title: string;
  onClick: () => void;
}
```

2. **'use client' 선언** (클라이언트 컴포넌트)
```typescript
'use client'

export default function Component({ title }: ComponentProps) {
  return <div>{title}</div>
}
```

3. **Zustand 스토어 사용**
```typescript
'use client'

import { useAuthStore } from '@/lib/store/authStore'

export default function Component() {
  const { user, logout } = useAuthStore()
  // ...
}
```

## API 통신

### API 클라이언트 생성

`lib/api/auth.ts`:
```typescript
import axios from 'axios'

const api = axios.create({
  baseURL: process.env.NEXT_PUBLIC_API_BASE_URL,
})

export const signup = (data: SignupRequest) => api.post('/auth/signup', data)
export const login = (data: LoginRequest) => api.post('/auth/login', data)
export const logout = () => api.post('/auth/logout')
export const getMember = () => api.get('/members')
export const updateMember = (data: MemberRequest) => api.put('/members', data)
```

### API 호출

```typescript
'use client'

import { signup } from '@/lib/api/auth'

export default function SignupForm() {
  const handleSubmit = async (formData: SignupRequest) => {
    try {
      const response = await signup(formData)
      // 성공 처리
    } catch (error) {
      // 에러 처리
    }
  }
}
```

## 스타일링

### Tailwind CSS 사용

```tsx
<button className="px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600 transition">
  Click me
</button>
```

### 글로벌 스타일

`app/globals.css`에서 전역 스타일을 정의합니다.

## 배포

### Vercel에 배포

```bash
# Vercel CLI 설치
npm i -g vercel

# 배포
vercel
```

### Docker를 통한 배포

```bash
# Dockerfile 생성 (별도 준비 필요)
docker build -t payment-fo .
docker run -p 3000:3000 payment-fo
```

## 문제 해결

### 포트가 이미 사용 중인 경우

```bash
# 다른 포트 사용
npm run dev -- -p 3001
```

### 환경 변수가 로드되지 않는 경우

1. `.env.local` 파일이 프로젝트 루트에 있는지 확인
2. 파일 내용을 확인
3. 개발 서버를 재시작

### 타입 에러

```bash
npm run type-check
```

## 라이선스

MIT License

## 연락처

개발 관련 문의는 개발팀에 연락하세요.
