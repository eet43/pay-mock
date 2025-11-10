# Payment API (Backend)

Spring Boot 3.3.1 기반의 결제 시스템 백엔드 API입니다.

## 기술 스택

- **Java**: 21
- **Framework**: Spring Boot 3.3.1
- **Database**: PostgreSQL
- **ORM**: MyBatis 3.0.3
- **Build Tool**: Maven
- **Authentication**: Spring Security + BCrypt
- **Database Migration**: Flyway
- **API Documentation**: SpringDoc OpenAPI (Swagger)

## 프로젝트 구조

```
api/
├── src/
│   ├── main/
│   │   ├── java/com/payment/api/
│   │   │   ├── PaymentApiApplication.java (진입점)
│   │   │   └── app/
│   │   │       ├── config/ (설정)
│   │   │       ├── controller/ (API 엔드포인트)
│   │   │       ├── service/ (비즈니스 로직)
│   │   │       ├── repository/ (데이터 접근)
│   │   │       ├── entity/ (도메인 모델)
│   │   │       ├── dto/ (데이터 전송 객체)
│   │   │       ├── exception/ (예외 처리)
│   │   │       └── common/ (공통 클래스)
│   │   └── resources/
│   │       ├── application.yml (설정 파일)
│   │       ├── mapper/ (MyBatis XML)
│   │       │   ├── rodb/ (읽기 데이터베이스)
│   │       │   └── rwdb/ (쓰기 데이터베이스)
│   │       └── db/migration/ (Flyway 마이그레이션)
│   └── test/
│       └── java/com/payment/api/
│           └── app/service/ (테스트 코드)
├── pom.xml (의존성)
├── README.md (이 파일)
└── .gitignore
```

## 개발 가이드

자세한 개발 가이드는 `/docs/api-guide.md`를 참조하세요.

### 주요 개발 원칙

1. **Clean Code**: 명확한 명명 규칙, 적절한 추상화 수준
2. **Design Patterns**: 전략, 팩토리, 리포지토리, 빌더 패턴 활용
3. **Lombok & Builder**: Setter 최소화, Builder 패턴으로 객체 생성
4. **성능 & 가독성**: 쿼리 최적화, 캐싱, 페이지네이션
5. **유지보수성**: 메서드 간결성 (20줄 이하), SOLID 원칙
6. **컨벤션 준수**: docs/conventions/api/* 파일 참조

## 설정

### 데이터베이스 설정

PostgreSQL 데이터베이스를 설정하고 `application.yml`에서 다음을 수정하세요:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/payment_db
    username: postgres
    password: your_password
```

### 환경 변수

필요한 환경 변수를 설정하세요:

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=payment_db
export DB_USERNAME=postgres
export DB_PASSWORD=your_password
```

## 실행

### 개발 환경

```bash
# Maven으로 빌드
mvn clean install

# 애플리케이션 실행
mvn spring-boot:run
```

### 프로덕션 환경

```bash
# JAR 파일 빌드
mvn clean package

# JAR 파일 실행
java -jar target/api-1.0.0.jar
```

## API 문서

Swagger UI를 통해 API 문서를 확인할 수 있습니다:

```
http://localhost:8080/api/swagger-ui.html
```

## 테스트

### 단위 테스트 실행

```bash
mvn test
```

### 특정 테스트 클래스만 실행

```bash
mvn test -Dtest=MemberServiceTest
```

## 컨벤션

코드 작성 시 다음 컨벤션을 반드시 준수하세요:

- **패키지 구조**: docs/conventions/api/x2bee-convention.md
- **코딩 규칙**: docs/conventions/api/general-convention.md
- **SQL 작성**: docs/conventions/sql/sql-convention.md

## 문제 해결

### MyBatis 매퍼를 찾을 수 없는 경우

`PaymentApiApplication`에서 `@MapperScan`을 확인하세요:

```java
@MapperScan("com.payment.api.app.repository")
```

### 포트가 이미 사용 중인 경우

```bash
# 8080 포트를 사용하는 프로세스 확인 (Windows)
netstat -ano | findstr :8080

# application.yml에서 포트 변경
server:
  port: 8081
```

## 라이선스

MIT License

## 연락처

개발 관련 문의는 개발팀에 연락하세요.
