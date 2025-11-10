# 적립금 관리 기능 개발 TASK

## 📋 개요

회원의 적립금을 효율적으로 관리하고, 조회/사용/환불 기능을 제공합니다.
회원 가입 시 자동으로 100,000,000원의 초기 적립금이 지급됩니다.

**선행 작업**: 회원 관리 완료 ✅
**참고 문서**:
- docs/CLAUDE.md
- docs/features/05_points/PRD.md
- docs/api-guide.md
- docs/conventions/api/x2bee-convention.md
- docs/conventions/sql/sql-convention.md
- docs/fo-guide.md

---

## 🎯 Backend 개발 작업

### Task B-1: 데이터베이스 스키마 확인 및 인덱스 추가

**설명**: points, point_history 테이블 확인 및 인덱스 최적화

**산출물**:
- src/main/resources/db/init_points.sql (확인/추가 스크립트)

**작업 항목**:
- [ ] points 테이블 확인
  - `point_id` BIGSERIAL PK
  - `member_id` BIGINT NOT NULL UNIQUE FK → members
  - `balance` BIGINT NOT NULL DEFAULT 0 (CHECK balance >= 0)
  - `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP

- [ ] point_history 테이블 확인
  - `history_id` BIGSERIAL PK
  - `member_id` BIGINT NOT NULL FK → members
  - `amount` BIGINT NOT NULL
  - `type` VARCHAR(20) NOT NULL (EARN, USE, REFUND)
  - `description` VARCHAR(255)
  - `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP

- [ ] 인덱스 생성 (존재하지 않을 경우)
  - points: idx_points_member_id (member_id)
  - point_history: idx_point_history_member_id (member_id)
  - point_history: idx_point_history_created_at (created_at DESC)

- [ ] SQL 컨벤션 준수

**참고**:
- docs/conventions/sql/sql-convention.md

---

### Task B-2: Entity 클래스 작성

**설명**: Points, PointHistory 엔티티 작성

**산출물**:
- src/main/java/com/payment/api/app/entity/Points.java
- src/main/java/com/payment/api/app/entity/PointHistory.java

**작업 항목**:
- [ ] Points Entity 작성 (회원 가입 시 이미 생성됨)
  - @Alias("Points"), @Getter, @Builder, @NoArgsConstructor, @AllArgsConstructor
  - serialVersionUID = 1L
  - Fields: pointId, memberId, balance, updatedAt

- [ ] PointHistory Entity 작성 (회원 가입 시 이미 생성됨)
  - @Alias("PointHistory"), @Getter, @Builder, @NoArgsConstructor, @AllArgsConstructor
  - serialVersionUID = 1L
  - Fields: historyId, memberId, amount, type, description, createdAt
  - type: EARN, USE, REFUND (Enum으로 관리 추천)

- [ ] Validation 어노테이션 추가 (필요 시)

**참고**:
- docs/api-guide.md (Lombok & Builder 패턴)
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-3: Request/Response DTO 작성

**설명**: 적립금 관련 Request/Response DTO 작성

**산출물**:
- src/main/java/com/payment/api/app/dto/response/points/PointsResponse.java
- src/main/java/com/payment/api/app/dto/response/points/PointHistoryResponse.java
- src/main/java/com/payment/api/app/dto/response/points/PointHistoryListResponse.java

**작업 항목**:
- [ ] PointsResponse DTO 작성 (잔액 조회)
  - `Long memberId`
  - `Long balance` (현재 보유 적립금)
  - `LocalDateTime updatedAt`
  - @Builder, serialVersionUID = 1L

- [ ] PointHistoryResponse DTO 작성 (이력 단일 항목)
  - `Long historyId`
  - `Long memberId`
  - `Long amount` (금액 변동)
  - `String type` (EARN, USE, REFUND)
  - `String description`
  - `LocalDateTime createdAt`
  - @Builder, @Alias, serialVersionUID = 1L

- [ ] PointHistoryListResponse DTO 작성 (이력 목록)
  - `List<PointHistoryResponse> histories`
  - `Long totalCount`
  - `Integer page`
  - `Integer size`
  - `Integer totalPages`
  - @Builder, serialVersionUID = 1L

- [ ] @Schema 어노테이션 추가 (Swagger)

**참고**:
- docs/conventions/api/x2bee-convention.md (6. DTO/Entity 작성)

---

### Task B-4: Mapper 인터페이스 및 SQL 작성

**설명**: MyBatis Mapper 인터페이스 및 XML 작성

**산출물**:
- src/main/java/com/payment/api/app/repository/points/PointsMapper.java
- src/main/java/com/payment/api/app/repository/points/PointHistoryMapper.java
- src/main/resources/mapper/points/PointsMapper.xml
- src/main/resources/mapper/points/PointHistoryMapper.xml

**작업 항목**:
- [ ] PointsMapper 인터페이스 작성
  - `Points selectByMemberId(Long memberId)` (조회)
  - `void insertPoints(Points points)` (초기화)
  - `void updateBalance(Long memberId, Long newBalance)` (잔액 업데이트)

- [ ] PointHistoryMapper 인터페이스 작성
  - `void insertHistory(PointHistory history)` (이력 기록)
  - `List<PointHistory> selectByMemberId(Long memberId, int offset, int limit, String type)` (이력 조회)
  - `Long countByMemberId(Long memberId, String type)` (이력 개수)

- [ ] PointsMapper.xml 작성
  - selectByMemberId: SELECT * FROM points WHERE member_id = ?
  - insertPoints: INSERT INTO points (member_id, balance) VALUES (?, ?)
  - updateBalance: UPDATE points SET balance = ?, updated_at = CURRENT_TIMESTAMP WHERE member_id = ?
  - /* Mapper.methodName */ 주석 추가
  - SQL 컨벤션 준수

- [ ] PointHistoryMapper.xml 작성
  - insertHistory: INSERT INTO point_history (member_id, amount, type, description) VALUES (?, ?, ?, ?)
  - selectByMemberId: 페이징 + 유형 필터
    - type = 'ALL' 또는 null이면 전체 조회
    - 그 외 지정된 type만 조회
  - countByMemberId: 페이징 + 유형 필터
  - /* Mapper.methodName */ 주석 추가

**주의사항**:
- selectByMemberId (PointHistory)에서 type='ALL'일 때는 WHERE 절 제거 필요
- offset = (page) * size (0부터 시작)
- ORDER BY created_at DESC (최신순)

**참고**:
- docs/conventions/api/x2bee-convention.md (5. Mapper 작성)
- docs/conventions/sql/sql-convention.md

---

### Task B-5: Service 인터페이스 및 구현 작성

**설명**: 적립금 비즈니스 로직 구현

**산출물**:
- src/main/java/com/payment/api/app/service/points/PointsService.java (인터페이스)
- src/main/java/com/payment/api/app/service/points/PointsServiceImpl.java (구현)

**작업 항목**:
- [ ] PointsService 인터페이스 정의
  - `void initializePoints(Long memberId, Long initialAmount)` (적립금 초기화)
  - `PointsResponse getBalance(Long memberId)` (잔액 조회)
  - `Long getAvailableAmount(Long memberId)` (사용 가능 적립금)
  - `void deductPoints(Long memberId, Long amount, String description)` (차감)
  - `void refundPoints(Long memberId, Long amount, String description)` (환불)
  - `PointHistoryListResponse getHistory(Long memberId, int page, int size, String type)` (이력 조회)

- [ ] PointsServiceImpl 구현 클래스 작성
  - @Service, @Slf4j, @RequiredArgsConstructor
  - PointsMapper, PointHistoryMapper 의존성 주입

- [ ] initializePoints() 메서드 구현
  - Points 엔티티 생성 (memberId, balance=initialAmount)
  - PointsMapper.insertPoints() 호출
  - PointHistoryMapper.insertHistory() 호출 (type=EARN)
  - @Transactional 필수

- [ ] getBalance() 메서드 구현
  - memberId로 조회
  - Points 엔티티 → PointsResponse 변환
  - 조회 실패 시 IllegalArgumentException("회원을 찾을 수 없습니다.")

- [ ] getAvailableAmount() 메서드 구현
  - memberId로 Points 조회
  - balance 반환 (Long)
  - 간단한 조회 메서드

- [ ] deductPoints() 메서드 구현
  - 파라미터 유효성 검증
    - amount > 0
    - amount % 100 == 0 (100원 단위)
    - amount >= 100 (최소 100원)
  - 현재 balance 조회
  - balance >= amount 검증 (부족 시 IllegalArgumentException)
  - newBalance = balance - amount
  - PointsMapper.updateBalance() 호출
  - PointHistoryMapper.insertHistory() 호출 (type=USE, amount=-amount)
  - @Transactional 필수
  - 실패 시 IllegalArgumentException

- [ ] refundPoints() 메서드 구현
  - 파라미터 유효성 검증
    - amount > 0
    - amount % 100 == 0 (100원 단위)
  - 현재 balance 조회
  - newBalance = balance + amount
  - PointsMapper.updateBalance() 호출
  - PointHistoryMapper.insertHistory() 호출 (type=REFUND, amount=amount)
  - @Transactional 필수

- [ ] getHistory() 메서드 구현
  - 페이지 유효성 검증 (page >= 0, size > 0 && size <= 100)
  - offset 계산: (page) * size
  - type 검증 (ALL, EARN, USE, REFUND)
  - PointHistoryMapper.selectByMemberId() 호출
  - PointHistoryMapper.countByMemberId() 호출
  - totalPages 계산: (totalCount + size - 1) / size
  - PointHistoryListResponse 생성 및 반환

- [ ] 로깅 추가 (log.debug, log.info)
- [ ] Builder 패턴으로 객체 생성
- [ ] @Transactional 어노테이션 적용 (CUD 작업)

**주의사항**:
- getBalance(), getAvailableAmount()는 읽기 전용
- deductPoints(), refundPoints(), initializePoints()는 @Transactional 필수
- amount 검증: 100원 단위, 최소 100원 (deductPoints만)
- 동시성 처리: 낙관적 잠금 고려 (선택사항)

**참고**:
- docs/conventions/api/x2bee-convention.md (4. 서비스 작성)

---

### Task B-6: Controller 작성

**설명**: 적립금 HTTP API 엔드포인트 구현

**산출물**:
- src/main/java/com/payment/api/app/controller/points/PointsController.java

**작업 항목**:
- [ ] PointsController 작성
  - @RestController, @RequestMapping("/points"), @Slf4j, @RequiredArgsConstructor
  - @Tag(name = "적립금 관리", description = "적립금 조회 및 이력 관리 API")

- [ ] GET /api/points (적립금 잔액 조회)
  - 세션에서 memberId 추출
  - getBalance() 호출
  - PointsResponse 반환
  - 에러 처리: 404 Not Found (회원 없음)

- [ ] GET /api/points/available (사용 가능 적립금 조회)
  - 세션에서 memberId 추출
  - getAvailableAmount() 호출
  - availableAmount 반환
  - 에러 처리: 404 Not Found

- [ ] GET /api/points/history (적립금 이력 조회 - 마이페이지용)
  - @RequestParam int page (기본값: 0)
  - @RequestParam int size (기본값: 20)
  - @RequestParam String type (기본값: "ALL")
  - 세션에서 memberId 추출
  - getHistory() 호출
  - PointHistoryListResponse 반환
  - 에러 처리: 400 Bad Request (유효하지 않은 페이지)

- [ ] Response<T> 객체로 응답 래핑
- [ ] @Operation, @ApiResponses 어노테이션 추가 (Swagger)
- [ ] 로깅 추가 (log.debug)

**주의사항**:
- deductPoints(), refundPoints()는 Controller 노출 금지 (내부 서비스만)
- 모든 API는 세션 기반 (memberId 자동 추출)

**참고**:
- docs/conventions/api/x2bee-convention.md (3. 컨트롤러 작성)

---

### Task B-7: 단위 테스트 작성

**설명**: PointsService 레이어 단위 테스트

**산출물**:
- src/test/java/com/payment/api/app/service/points/PointsServiceTest.java

**작업 항목**:
- [ ] PointsServiceTest 클래스 작성
  - @ExtendWith(MockitoExtension.class)
  - @Mock PointsMapper, PointHistoryMapper
  - @InjectMocks PointsServiceImpl
  - 테스트 데이터 초기화 (@BeforeEach)

- [ ] TC-1: 적립금 초기화
  - initializePoints(memberId=1, amount=100000000)
  - Points 생성 확인
  - PointHistory (EARN) 기록 확인

- [ ] TC-2: 적립금 잔액 조회
  - getBalance(memberId=1)
  - PointsResponse 반환 확인
  - balance=100000000 확인

- [ ] TC-3: 사용 가능 적립금 조회
  - getAvailableAmount(memberId=1)
  - balance 값 정확히 반환 확인

- [ ] TC-4: 적립금 정상 차감
  - deductPoints(memberId=1, amount=50000, description="결제")
  - balance = 100000000 - 50000 = 99950000 확인
  - PointHistory (USE) 기록 확인
  - amount=-50000 확인

- [ ] TC-5: 적립금 차감 실패 - 잔액 부족
  - balance=100000, deductPoints(amount=200000)
  - assertThrows(IllegalArgumentException.class)
  - "보유 적립금을 초과할 수 없습니다." 메시지 확인

- [ ] TC-6: 적립금 차감 실패 - 100원 단위 아님
  - deductPoints(amount=50000) (50원 * 1000)
  - assertThrows(IllegalArgumentException.class)
  - "100원 단위로만 사용 가능합니다." 메시지 확인

- [ ] TC-7: 적립금 차감 실패 - 최소 금액 미만
  - deductPoints(amount=50)
  - assertThrows(IllegalArgumentException.class)
  - "최소 100원 이상 사용 가능합니다." 메시지 확인

- [ ] TC-8: 적립금 정상 환불
  - refundPoints(memberId=1, amount=50000, description="취소")
  - balance = 100000000 + 50000 = 100050000 확인
  - PointHistory (REFUND) 기록 확인

- [ ] TC-9: 적립금 이력 조회 (페이징)
  - getHistory(memberId=1, page=0, size=20, type="ALL")
  - PointHistoryListResponse 반환 확인
  - totalPages 계산 정확성

- [ ] TC-10: 적립금 이력 조회 (유형 필터)
  - type="EARN", type="USE", type="REFUND"
  - 각각의 필터링 결과 확인

- [ ] given-when-then 패턴 사용
- [ ] assertEquals, assertThrows, verify 검증

**참고**:
- docs/api-guide.md (테스트 코드 섹션)

---

## 🎯 Frontend 개발 작업

### Task F-1: 마이페이지 - 적립금 잔액 표시

**설명**: 마이페이지에서 현재 적립금 잔액 표시

**산출물**:
- app/mypage/page.tsx (수정)

**작업 항목**:
- [ ] useEffect에서 GET /api/points 호출
  - 적립금 잔액 조회
  - 로딩/에러 상태 관리

- [ ] 적립금 섹션 렌더링
  - "보유 적립금: 100,000,000원" 표시 (BOLD)
  - 마지막 업데이트 시간 표시 (선택)
  - "적립금 내역 보기" 링크

- [ ] 반응형 디자인

---

### Task F-2: 마이페이지 - 적립금 내역 페이지

**설명**: 적립금 변동 이력 조회 페이지

**산출물**:
- app/mypage/points-history/page.tsx
- app/components/mypage/PointHistoryTable.tsx
- app/components/mypage/PointHistoryFilter.tsx

**작업 항목**:
- [ ] PointsHistoryPage 컴포넌트 작성
  - 'use client' 선언
  - useEffect로 이력 조회 (GET /api/points/history)
  - 페이지 상태 관리 (currentPage, pageSize, filterType)
  - 로딩/에러 상태 표시

- [ ] PointHistoryFilter 컴포넌트 작성
  - 유형 필터 드롭다운 (ALL, EARN, USE, REFUND)
  - 필터 변경 시 페이지 1로 리셋
  - API 재호출

- [ ] PointHistoryTable 컴포넌트 작성
  - 테이블 형식 또는 카드 레이아웃
  - 컬럼: 일시, 유형, 금액, 설명
  - 유형별 색상 구분 (적립: 파란색, 사용: 빨간색, 환불: 초록색)

- [ ] 페이징 컴포넌트
  - 현재 페이지 표시
  - 이전/다음 버튼
  - 페이지 번호 목록

- [ ] 반응형 디자인

---

### Task F-3: 주문서 페이지 - 적립금 사용

**설명**: 주문서에서 적립금 사용 입력

**산출물**:
- app/components/checkout/PointsInput.tsx (새로 작성)
- app/checkout/page.tsx (수정)

**작업 항목**:
- [ ] PointsInput 컴포넌트 작성
  - "보유 적립금: 100,000,000원" 표시 (GET /api/points/available)
  - "사용할 적립금" input field
  - "사용하지 않음" 버튼

- [ ] 실시간 유효성 검증
  - 입력 시 즉시 검증
  - 보유 금액 초과 불가
  - 100원 단위만 가능
  - 최소 100원
  - 유효성 에러 메시지 표시

- [ ] 상태 관리
  - checkoutStore에서 pointAmount 관리
  - 최종 결제액 실시간 계산 (상품액 - 적립금)

- [ ] 최종 결제액 표시
  - "최종 결제액: 2,950,000원" (자동 계산)
  - 결제액 < 100원이면 경고: "최소 결제액은 100원 이상입니다."

---

### Task F-4: API 클라이언트 작성

**설명**: 적립금 관련 API 클라이언트 작성

**산출물**:
- app/lib/api/points.ts (새로 작성)

**작업 항목**:
- [ ] API 함수 작성
  - `getBalance()`: 적립금 잔액 조회
  - `getAvailableAmount()`: 사용 가능 적립금 조회
  - `getPointHistory(page, size, type)`: 적립금 이력 조회

- [ ] Response 타입 정의
  - Points, PointHistory, PointHistoryList 인터페이스

- [ ] 에러 처리
  - 서버 에러 응답 처리
  - 네트워크 에러 처리

---

## ✅ 통합 테스트 체크리스트

- [ ] 회원 가입 → 적립금 100,000,000원 생성 확인
- [ ] 마이페이지에서 적립금 잔액 조회 표시
- [ ] 마이페이지 → 적립금 내역 페이지 이동
- [ ] 적립금 내역 페이지에서 이력 조회 (페이징)
- [ ] 적립금 내역 페이지에서 유형 필터링 (EARN, USE, REFUND)
- [ ] 주문서 페이지에서 사용 가능 적립금 표시
- [ ] 주문서 페이지에서 적립금 입력 (100원 단위 검증)
- [ ] 주문서 페이지에서 최종 결제액 실시간 계산
- [ ] 최소 결제액 검증 (100원 이하 불가)
- [ ] 적립금 초과 사용 방지

---

**최종 수정일**: 2025-10-29
**버전**: 1.0
