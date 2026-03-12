# kan

로컬 환경에서 동작하는 칸반 보드 관리 REST API 서버입니다. HTTP API를 통해 보드, 티켓, 마일스톤을 관리하며, AI 에이전트가 도구로 활용하는 것을 주요 목적으로 설계되었습니다.

- **오프라인 우선:** 모든 데이터는 로컬 MySQL(Docker)에 저장됩니다.
- **AI 에이전트 친화적:** JSON 기본 출력, 명확한 HTTP 상태 코드, 구조화된 에러 응답
- **Port & Adapter 아키텍처:** 도메인과 애플리케이션 코어가 프레임워크에 독립적

전체 기술 명세는 [SPEC.md](./SPEC.md)를 참고하세요.

---

## 기술 스택

| 항목 | 기술 |
|------|------|
| 언어 | Kotlin |
| 프레임워크 | Spring Boot 3.x |
| 데이터베이스 | MySQL 8.0 (Docker) |
| ORM / Query | JOOQ |
| 스키마 관리 | Flyway |
| 테스트 | JUnit 5 + Testcontainers |
| 아키텍처 | Port & Adapter (Hexagonal) |

---

## 빠른 시작

### 1. MySQL 시작 (Docker)

```bash
docker compose up -d
```

### 2. 서버 실행

```bash
./gradlew bootRun
```

서버가 `http://localhost:8080`에서 실행됩니다.
Flyway가 자동으로 스키마를 초기화합니다.

---

## API 사용 예시

`X-User-Id` 헤더로 사용자를 식별합니다. 쓰기 작업에서 생성자(`created_by`) 기록에 사용됩니다.

```bash
# 보드 생성
curl -X POST http://localhost:8080/api/boards \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" \
  -d '{"name": "개발", "description": "개발 작업 보드"}'

# 마일스톤 생성
curl -X POST http://localhost:8080/api/boards/1/milestones \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" \
  -d '{"title": "v0.1.0", "dueDate": "2026-04-30"}'

# 티켓 생성
curl -X POST http://localhost:8080/api/boards/1/tickets \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" \
  -d '{"title": "티켓 API 구현", "priority": "HIGH", "milestoneId": 1}'

# 티켓 목록 조회 (인덱스 쿼리, FTS 없음)
curl http://localhost:8080/api/boards/1/tickets?priority=HIGH

# 티켓을 WIP으로 이동
curl -X PATCH http://localhost:8080/api/tickets/1/move \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" \
  -d '{"columnId": 2}'

# 전문 검색 (q 파라미터가 있을 때만 FULLTEXT 실행)
curl "http://localhost:8080/api/search?q=API+구현&priority=HIGH"

# 작성자별 검색 (FTS 없음, created_by 인덱스 사용)
curl "http://localhost:8080/api/search?author=alice&priority=HIGH"
```

---

## REST API

### 보드

```
POST   /api/boards                           보드 생성
GET    /api/boards                           보드 목록
GET    /api/boards/{boardId}                 보드 조회
PUT    /api/boards/{boardId}                 보드 수정
DELETE /api/boards/{boardId}?force=true      보드 삭제
```

### 컬럼

```
GET    /api/boards/{boardId}/columns         컬럼 목록
POST   /api/boards/{boardId}/columns         커스텀 컬럼 생성
GET    /api/columns/{columnId}               컬럼 조회
DELETE /api/columns/{columnId}               커스텀 컬럼 삭제
       ?moveTo={columnId}                     삭제 시 티켓 이동 대상 (선택)
```

> 시스템 컬럼(`TODO`, `WIP`, `DONE`, `ARCHIVED`)은 삭제하거나 이름을 변경할 수 없습니다.

### 마일스톤

```
POST   /api/boards/{boardId}/milestones      마일스톤 생성
GET    /api/boards/{boardId}/milestones      마일스톤 목록
GET    /api/milestones/{milestoneId}         마일스톤 조회
PUT    /api/milestones/{milestoneId}         마일스톤 수정
DELETE /api/milestones/{milestoneId}         마일스톤 삭제
```

### 티켓

```
POST   /api/boards/{boardId}/tickets         티켓 생성
GET    /api/boards/{boardId}/tickets         티켓 목록 (필터 지원)
GET    /api/tickets/{ticketId}               티켓 조회
       ?includeChildren=true
       ?includeComments=true
PUT    /api/tickets/{ticketId}               티켓 수정
PATCH  /api/tickets/{ticketId}/move          컬럼 이동 { "columnId": 2 }
DELETE /api/tickets/{ticketId}               소프트 삭제
DELETE /api/tickets/{ticketId}?hard=true     영구 삭제
POST   /api/tickets/{ticketId}/restore       삭제 복원
POST   /api/tickets/{ticketId}/archive       아카이브로 이동
```

**티켓 목록 필터:**

| 파라미터 | 설명 |
|----------|------|
| `column` | 컬럼명 또는 ID |
| `milestone` | 마일스톤명 또는 ID |
| `priority` | `LOW`, `MEDIUM`, `HIGH` |
| `label` | 라벨명 (반복 가능, AND) |
| `parent` | 부모 티켓 ID |
| `author` | 생성자 (`created_by`) |
| `dueDateBefore` | 마감일 이전 |
| `dueDateAfter` | 마감일 이후 |
| `includeDeleted` | 소프트 삭제 포함 여부 |
| `limit` / `offset` | 페이지네이션 |

### 라벨

```
POST   /api/boards/{boardId}/labels          라벨 생성
GET    /api/boards/{boardId}/labels          라벨 목록
GET    /api/labels/{labelId}                 라벨 조회
PUT    /api/labels/{labelId}                 라벨 수정
DELETE /api/labels/{labelId}                 라벨 삭제

POST   /api/tickets/{ticketId}/labels/{labelId}    라벨 연결
DELETE /api/tickets/{ticketId}/labels/{labelId}    라벨 해제
```

### 댓글

```
POST   /api/tickets/{ticketId}/comments      댓글 생성
GET    /api/tickets/{ticketId}/comments      댓글 목록
GET    /api/comments/{commentId}             댓글 조회
PUT    /api/comments/{commentId}             댓글 수정
DELETE /api/comments/{commentId}             댓글 삭제
```

### 히스토리

```
GET    /api/tickets/{ticketId}/history       히스토리 목록
       ?action={actionType}&limit={n}&offset={n}
GET    /api/history/{historyId}              히스토리 조회
```

### 검색

```
GET    /api/search?q=검색어&board=1&priority=HIGH&author=alice
```

- `q` 파라미터가 **있을 때만** MySQL FULLTEXT 검색 실행
- 나머지 파라미터는 항상 인덱스 기반 WHERE 조건으로 처리

---

## HTTP 상태 코드

| 코드 | 의미 |
|------|------|
| 200 | 성공 |
| 201 | 생성 완료 |
| 400 | 잘못된 요청 (유효성 오류) |
| 404 | 리소스 없음 |
| 409 | 중복 충돌 |
| 422 | 제약 조건 위반 |
| 500 | 내부 서버 오류 |

**에러 응답 형식:**

```json
{
  "error": {
    "code": "NOT_FOUND",
    "message": "ticket with id 42 not found",
    "details": {
      "entity": "ticket",
      "identifier": 42
    }
  }
}
```

---

## 사용자 식별 (X-User-Id)

모든 쓰기 요청에 `X-User-Id` 헤더를 포함하면, 생성된 엔티티에 `created_by` 필드로 기록됩니다.
헤더가 없을 경우 `"anonymous"`로 처리됩니다.

쓰기 작업(POST, PUT, PATCH, DELETE)은 자동으로 감사 로그(Audit Log)에 기록됩니다:

```
[AUDIT] userId=alice method=POST path=/api/boards/1/tickets status=201 duration=45ms
```

---

## 설정

```bash
# 환경 변수로 설정 가능
KAN_DB_URL=jdbc:mysql://localhost:3306/kan
KAN_DB_USER=kan
KAN_DB_PASSWORD=kan
KAN_AUTO_ARCHIVE=true
SERVER_PORT=8080
```

기본 설정 파일: `src/main/resources/application.yml`

---

## 개발

```bash
# MySQL 시작
docker compose up -d

# 전체 테스트 (Testcontainers 사용)
./gradlew test

# 단위 테스트만
./gradlew test -PtestType=unit

# 통합 테스트만
./gradlew test -PtestType=integration

# 빌드
./gradlew build

# 코드 품질 검사
./gradlew ktlintCheck detekt
```

브랜치 전략, 커밋 규칙, TDD 가이드는 [AGENT.md](./AGENT.md)를 참고하세요.
