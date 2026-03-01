# used_prompts.md

본 문서는 Account Change Webhook 과제 구현 과정에서
AI Assistant를 활용하여 설계, 구현, 테스트 전략을 정리한 프롬프트 기록입니다.

AI는 설계 검토, 트랜잭션 전략 수립, 상태 전이 구조 정의,
핵심 로직 예시 도출 및 테스트 전략 수립에 활용하였습니다.

---

# 1. 전체 아키텍처 설계

다음 요구사항을 만족하는 Webhook 서버의 아키텍처를 설계해줘.

요구사항:
- HMAC 기반 X-Signature 검증
- X-Event-Id 기반 Idempotency 보장
- 이벤트 상태 관리 (RECEIVED → PROCESSING → DONE / FAILED)
- 이벤트 저장 후 처리 (저장 없이 처리 금지)
- EMAIL_FORWARDING_CHANGED / ACCOUNT_DELETED / APPLE_ACCOUNT_DELETED 처리
- GET /accounts/{accountKey}
- GET /inbox/events/{eventId}
- HTTP / Application / Domain / Persistence 레이어 분리
- 전략 패턴 기반 EventTypeHandler 구조

레이어 구조와 패키지 구조를 제안해줘.
상태 전이 흐름도 함께 설명해줘.

---

# 2. Idempotency 및 동시성 설계

SQLite + Spring Data JPA 환경에서
X-Event-Id 기반 Idempotency를 안전하게 구현하는 전략을 제안해줘.

반드시 포함:
- DB Unique Constraint(event_id)
- 상태 기반 재처리 방지
- claim 방식 원자적 상태 전이
- 동일 eventId 동시 요청 처리 방식
- 처리 중 재전송 시 동작 방식

출력:
1) 권장 설계 요약
2) 상태 전이 허용/거부 규칙
3) 동시성 시나리오별 동작 설명

---

# 3. Idempotency 핵심 로직 예시

위 설계를 기반으로 다음의 최소 예시 코드를 제안해줘.

1) event insert 시 UniqueConstraint 예외 처리 흐름
2) RECEIVED → PROCESSING claim UPDATE 방식
3) DONE 상태 재처리 방지 로직

Spring Boot + Kotlin + JPA 기준으로
핵심 메서드 중심으로 작성해줘.

---

# 4. HMAC 서명 검증 설계

다음 조건을 만족하는 서명 검증 설계를 정리해줘.

- Header 형식: "sha256=<BASE64>"
- HmacSHA256 사용
- constant-time 비교
- signature 누락/형식 오류/불일치 처리 정책
- 실패 시 DB 저장 여부

핵심 검증 코드 예시도 포함해줘.

---

# 5. 이벤트 상태 전이 트랜잭션 전략

이벤트 상태를 안전하게 전이시키는 트랜잭션 전략을 제안해줘.

- RECEIVED → PROCESSING
- PROCESSING → DONE
- PROCESSING → FAILED
- 예외 발생 시 롤백 처리
- FAILED 상태 기록 전략

SQLite 환경에서의 write lock 고려사항도 설명해줘.

---

# 6. 전략 패턴 기반 이벤트 처리

EventTypeHandler 인터페이스와
구현체 분리 구조를 전략 패턴 기반으로 설계해줘.

조건:
- if-else 제거
- 새로운 이벤트 추가 시 기존 코드 수정 최소화
- HandlerRegistry 자동 매핑 구조

핵심 예시 코드 포함.

---

# 7. 이벤트 타입별 처리 정의

다음 이벤트 처리 시 도메인 변화 규칙을 정의해줘.

- EMAIL_FORWARDING_CHANGED
- ACCOUNT_DELETED
- APPLE_ACCOUNT_DELETED

포함:
- 입력 payload 필드 정의
- Account 상태 변경 규칙
- 멱등성 보장 방식

각 이벤트 핸들러의 핵심 로직 예시도 포함해줘.

---

# 8. Webhook 수신 API 설계

POST /webhooks/account-changes API 설계를 정리해줘.

포함:
- 서명 검증 실패 시 처리
- eventId 중복 처리 시 응답 정책
- 처리 중 재전송 시 응답 정책
- 신규 이벤트 정상 처리 응답
- 핸들러 실패 시 응답 정책

HTTP Status 코드 선택 근거 포함.

---

# 9. 조회 API 설계

다음 API 설계를 정리해줘.

- GET /accounts/{accountKey}
- GET /inbox/events/{eventId}

포함:
- 응답 DTO 필드
- 404 처리 기준
- 예외 처리 전략

---

# 10. 테스트 전략 수립

Webhook 시스템에서 80% 이상 커버리지를 확보하기 위한
테스트 전략을 제안해줘.

포함:
- 단위 테스트 대상
- 통합 테스트 대상
- 다음 시나리오 포함

    - 서명 성공/실패
    - 동일 eventId 재전송
    - EMAIL_FORWARDING_CHANGED 처리
    - ACCOUNT_DELETED 처리
    - FAILED 상태 기록

SQLite 테스트 DB 분리 전략 포함.

---

# 11. 통합 테스트 핵심 예시

다음 테스트의 최소 예시 코드를 제안해줘.

- signature invalid → 401 + DB 저장 안됨
- same eventId resend → handler 1회만 실행
- handler 실패 → status FAILED 저장

SpringBootTest + MockMvc + MockK 기준.

---

# 12. SQLite 설정

Spring Boot 3.x + Hibernate 6 + SQLite 설정 방법 정리해줘.

포함:
- jdbc:sqlite 경로 설정
- community dialect 설정
- 프로젝트 내부 DB 파일 생성 방식
- 테스트 DB 분리 방식

---

# 13. 최종 검증 체크리스트

현재 프로젝트가 요구사항을 충족하는지 점검하기 위한
최종 체크리스트를 작성해줘.

포함:
- 서명 검증
- Idempotency
- 상태 전이
- 이벤트 3종 처리
- API 3개 정상 동작
- 테스트 실행 및 통과
- SQLite DB 확인 방법