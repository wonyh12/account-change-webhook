# Account Change Webhook Server

---

## 1. 프로젝트 개요

본 프로젝트는 Account Change Webhook을 수신하고 처리하는 서버입니다.

### 주요 기능

- HMAC 기반 X-Signature 검증
- X-Event-Id 기반 Idempotency 보장
- 이벤트 상태 관리  
  (RECEIVED → PROCESSING → DONE / FAILED)
- 이벤트 저장 후 처리 (저장 없이 처리 금지)
- 전략 패턴 기반 EventTypeHandler 구조
- HTTP / Application / Domain / Persistence 레이어 분리
- SQLite3 기반 영속 저장
- 단위 테스트 및 통합 테스트 구성

---

## 2. 기술 스택

### Language & Runtime

- Kotlin 1.9.25
- Java 17

### Framework

- Spring Boot 3.3.5
- Spring Data JPA

### Database

- SQLite3
- SQLite JDBC: `org.xerial:sqlite-jdbc:3.45.3.0`
- Hibernate Dialect: `org.hibernate.orm:hibernate-community-dialects`

### Build Tool

- Gradle

### Test

- spring-boot-starter-test (JUnit Platform)
- MockK 1.13.10
- SpringMockK 4.0.2

---

## 3. 아키텍처 구조

```text
com.accountwebhook
├── adapter
│   ├── in
│   │   └── web
│   │       ├── WebhookController.kt
│   │       ├── AccountQueryController.kt
│   │       ├── InboxQueryController.kt
│   │       ├── WebhookExceptionHandler.kt
│   │       └── dto/
│   └── out
│       └── persistence
│           ├── WebhookEventEntity.kt
│           ├── WebhookEventRepository.kt
│           ├── WebhookEventStore.kt
│           ├── AccountEntity.kt
│           └── AccountRepository.kt
├── application
│   ├── service
│   ├── handler
│   └── port
├── domain
└── config
```

---

## 4. 이벤트 처리 흐름

1. Webhook 요청 수신
2. HMAC 서명 검증
3. 이벤트 DB 저장 (RECEIVED)
4. claim 처리 → PROCESSING 전이
5. EventTypeHandler 실행
6. 성공 시 DONE, 실패 시 FAILED 저장

---

## 5. 실행 방법

### 5.1 환경 변수 설정

#### Windows PowerShell

```powershell
$env:WEBHOOK_SECRET="test-secret"
```

---

### 5.2 서버 실행

```bash
./gradlew bootRun
```

또는

```bash
./gradlew build
java -jar build/libs/accountwebhook-0.0.1-SNAPSHOT.jar
```

기본 포트: `8080`

---

## 6. API 명세

### 6.1 Webhook 수신

```
POST /webhooks/account-changes
```

#### Headers

| Header        | 설명 |
|--------------|------|
| X-Event-Id   | 이벤트 고유 ID |
| X-Event-Type | 이벤트 타입 |
| X-Signature  | HMAC SHA256 Base64 |

#### Body 예시

```json
{
  "accountId": "acc-100"
}
```

---

### 6.2 이벤트 조회

```
GET /inbox/events/{eventId}
```

#### 응답 예시

```json
{
  "eventId": "evt-1",
  "eventType": "ACCOUNT_DELETED",
  "status": "DONE",
  "attemptCount": 1,
  "errorMessage": null
}
```

---

### 6.3 계정 조회

```
GET /accounts/{accountKey}
```

#### 응답 예시

```json
{
  "accountKey": "acc-100",
  "email": null,
  "status": "DELETED"
}
```

---

## 7. 검증 절차

### 7.1 정상 처리 확인

#### 1) Webhook 호출

```bash
curl -X POST http://localhost:8080/webhooks/account-changes \
 -H "Content-Type: application/json" \
 -H "X-Event-Id: evt-1" \
 -H "X-Event-Type: ACCOUNT_DELETED" \
 -H "X-Signature: <서명값>" \
 -d '{"accountId":"acc-100"}'
```

#### 2) 이벤트 상태 확인

```bash
curl http://localhost:8080/inbox/events/evt-1
```

→ status: DONE 확인

#### 3) 계정 상태 확인

```bash
curl http://localhost:8080/accounts/acc-100
```

→ status: DELETED 확인

---

### 7.2 Idempotency 검증

동일한 eventId로 두 번 호출합니다.

결과:

- 비즈니스 로직은 1회만 실행
- 이벤트는 1건만 저장
- 상태는 DONE 유지

---

### 7.3 실패 처리 검증

핸들러에서 예외 발생 시:

- 이벤트 상태 → FAILED
- errorMessage 저장

확인:

```bash
curl http://localhost:8080/inbox/events/{eventId}
```

---

## 8. Idempotency 전략

- event_id Unique Constraint
- claim UPDATE 기반 원자적 상태 전이
- PROCESSING / DONE 상태 재처리 방지
- SQLite write-lock 대응 트랜잭션 분리 설계

---

## 9. 확장성

전략 패턴 기반 구조입니다.

새 이벤트 타입 추가 방법:

1. EventType enum 추가
2. EventTypeHandler 구현체 작성
3. HandlerRegistry 자동 등록

if-else 수정 없이 확장 가능합니다.

---

## 10. 테스트 실행

```bash
./gradlew test
```

### 테스트 항목

- 서명 성공 / 실패
- Idempotency 검증
- ACCOUNT_DELETED 처리
- FAILED 상태 기록
- 이벤트 조회 API
- 계정 조회 API

---

## 11. 데이터베이스

- SQLite3 사용
- 프로젝트 내부 DB 파일 생성
- 테스트 시 별도 DB 사용

---

## 12. 브라우저 테스트 페이지 (webhook-test.html)

브라우저에서 직접 Webhook을 테스트할 수 있도록  
정적 테스트 페이지를 제공합니다.

파일 위치:

```
src/main/resources/static/webhook-test.html
```

서버 실행 후 아래 주소로 접속합니다:

```
http://localhost:8080/webhook-test.html
```

---

## 12.1 기능

- HMAC SHA256 서명 자동 생성
- X-Event-Id / X-Event-Type 헤더 자동 설정
- Webhook 호출
- 동일 eventId 2회 전송 (Idempotency 검증)
- 응답 상태 및 결과 확인

---

## 12.2 테스트 방법

### 1) 서버 실행

```
./gradlew bootRun
```

### 2) 브라우저 접속

```
http://localhost:8080/webhook-test.html
```

### 3) 입력값 설정

- Event ID: evt-browser-1
- Event Type: ACCOUNT_DELETED
- Account ID: acc-300
- Secret: test-secret

### 4) Send Webhook 클릭

---

## 12.3 정상 처리 확인

Webhook 전송 후:

이벤트 조회:

```
http://localhost:8080/inbox/events/evt-browser-1
```

계정 상태 조회:

```
http://localhost:8080/accounts/acc-300
```

정상일 경우:

- 이벤트 상태: DONE
- 계정 상태: DELETED

---

## 12.4 Idempotency 확인

"Send Twice" 버튼 클릭 시:

- 동일 eventId로 2회 요청
- 비즈니스 로직은 1회만 실행
- DB에는 이벤트 1건만 존재
- 상태는 DONE 유지

---

## 12.5 서명 실패 테스트

Secret 값을 일부러 다르게 입력 후 전송하면:

- HTTP 401 응답
- 이벤트 저장되지 않음

---

## 12.6 DB 확인 (SQLite)

SQLite CLI로 직접 확인 가능:

```
sqlite3.exe "local-db/account-webhook.db"
```

이벤트 조회:

```
SELECT id, event_id, event_type, status
FROM webhook_event
ORDER BY id DESC;
```

계정 조회:

```
SELECT * FROM account;
```

---