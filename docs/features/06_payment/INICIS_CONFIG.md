# 🔐 KG이니시스 결제 설정 및 키 정보

## 1. 이니시스 계정 정보

### 1.1 상점 정보

| 항목 | 값 |
|------|-----|
| **MID (Merchant ID)** | `INIpayTest` |
| **결제 요청 모듈** | `https://stdpay.inicis.com/stdjs/INIStdPay.js` |

---

## 2. 보안 키 정보

### 2.1 인증(결제창) 단계

| 키 이름 | 값 | 용도 |
|--------|-----|------|
| **signKey** | `SU5JTElURV9UUklQTEVERVNfS0VZU1RS` | SHA256 해시 생성 (verification 필드) |

**사용:**
- Auth Request 단계에서 `signature`, `verification`, `mKey` 생성 시 필요

### 2.2 승인(API) 단계

| 키 이름 | 값 | 용도 |
|--------|-----|------|
| **signKey** | `SU5JTElURV9UUklQTEVERVNfS0VZU1RS` | SHA256 해시 생성 (Access Request 시) |
| **iniApiKey** | `ItEQKi3rY7uvDS8l` | API 호출 시 인증 |
| **hashKey** | `3CB8183A4BE283555ACC8363C0360223` | API 보안 검증용 |

**사용:**
- Access Request (결제 승인)
- Net Cancel Request (망취소)

---

## 3. 토스페이 정보 (추후 개발)

### 3.1 클라이언트 키

| 키 이름 | 값 | 용도 |
|--------|-----|------|
| **clientKey** | `test_ck_DpexMgkW36PL5OnYYn7drGbR5ozO` | PG 인증 (Frontend) |

### 3.2 서버 키

| 키 이름 | 값 | 용도 |
|--------|-----|------|
| **secretKey** | `test_sk_P9BRQmyarY56W4lPgbnNrJ07KzLN` | 승인 (Backend) |

---

## 4. 환경 변수 설정

### 4.1 application.yml 또는 application.properties

```yaml
payment:
  inicis:
    mid: INIpayTest
    sign-key: SU5JTElURV9UUklQTEVERVNfS0VZU1RS
    ini-api-key: ItEQKi3rY7uvDS8l
    hash-key: 3CB8183A4BE283555ACC8363C0360223
    auth-request-js: https://stdpay.inicis.com/stdjs/INIStdPay.js
    api-endpoint: https://api.inicis.com  # 테스트 환경은 테스트 엔드포인트 사용

  toss:
    client-key: test_ck_DpexMgkW36PL5OnYYn7drGbR5ozO
    secret-key: test_sk_P9BRQmyarY56W4lPgbnNrJ07KzLN
```

---

## 5. 주요 파라미터 생성 로직

### 5.1 SHA256 해시 생성

```java
// 1. Auth Request 단계
signature = SHA256("oid" + "price" + "timestamp")
verification = SHA256("oid" + "price" + "SU5JTElURV9UUklQTEVERVNfS0VZU1RS" + "timestamp")
mKey = SHA256("INIpayTest" + "SU5JTElURV9UUklQTEVERVNfS0VZU1RS")

// 2. Access Request 단계 (승인)
signature = SHA256("authToken" + "timestamp")
verification = SHA256("authToken" + "SU5JTElURV9UUklQTEVERVNfS0VZU1RS" + "timestamp")

// 3. Net Cancel Request 단계
signature = SHA256("authToken" + "timestamp")
verification = SHA256("authToken" + "SU5JTElURV9UUklQTEVERVNfS0VZU1RS" + "timestamp")
```

---

## 6. API 엔드포인트

### 6.1 인증 요청

- **모듈 로드**: `https://stdpay.inicis.com/stdjs/INIStdPay.js`
- **방식**: Frontend Form POST (JavaScript 모듈)
- **반환**: `authToken`, `authUrl`, `netCancelUrl` (returnUrl에 POST)

### 6.2 승인 요청

- **URL**: 인증 결과의 `authUrl` 사용 (동적)
- **방식**: HTTP-Client POST (Server-to-Server)
- **Content-Type**: `application/x-www-form-urlencoded`
- **응답 형식**: JSON, XML, NVP 중 선택

### 6.3 망취소

- **URL**: 인증 결과의 `netCancelUrl` 사용 (동적)
- **방식**: HTTP-Client POST (Server-to-Server)
- **유효 시간**: 인증 결과 후 10분 이내

---

**최종 업데이트**: 2025-10-29
**버전**: 1.0
