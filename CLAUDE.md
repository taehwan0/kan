# kan — 에이전트 및 개발 가이드

이 문서는 `kan` 프로젝트에 기여하는 모든 참여자(인간 개발자 및 AI 에이전트)가 따라야 할
브랜치 전략, 커밋 규칙, 개발 원칙을 정의합니다.

---

## 브랜치 전략

### 브랜치 구조

```
master          ← 릴리즈 가능한 안정 코드
  └── develop   ← 통합 브랜치 (기능 머지 대상)
        ├── feat/ticket-api
        ├── fix/archive-auto-trigger
        └── chore/update-deps
```

| 브랜치 | 용도 | 직접 커밋 |
|--------|------|-----------|
| `master` | 프로덕션 릴리즈 | 금지 |
| `develop` | 기능 통합 | 최대한 지양 |
| `{header}/{description}` | 실제 작업 | 허용 |

### 브랜치 명명 규칙

```
{header}/{branch-description}
```

- `branch-description`은 소문자 영문과 하이픈(`-`)만 사용
- 예시: `feat/ticket-api`, `fix/fulltext-search-filter`, `chore/update-deps`

### 브랜치 생명주기

1. `develop`에서 브랜치를 생성한다.
2. 작업 단위로 작게 커밋한다.
3. 작업 완료 후 `develop`에 머지한다.
4. 머지 완료된 브랜치는 삭제한다.
5. 릴리즈 준비가 되면 `develop`을 `master`에 머지한다.

---

## 커밋 규칙

### 커밋 메시지 형식

```
{header}: {설명}

{본문 — 선택 사항}

Co-Authored-By: {에이전트 또는 작성자 이름} <{이메일}>
```

- **언어:** 한국어
- **설명:** 현재형 동사로 시작 (예: "추가", "수정", "제거")
- **Co-Authored-By:** 작업을 수행한 에이전트 또는 개발자를 반드시 명시

### 커밋 예시

```
feat: 티켓 도메인 객체 및 저장소 인터페이스 추가

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>
```

```
fix: 소프트 삭제된 티켓이 전문 검색 결과에 포함되는 버그 수정

SearchRepository에서 is_deleted=false 조건이 FULLTEXT 쿼리 시
WHERE 절에 포함되지 않던 문제였음. 구조적 필터를 항상 적용하도록 수정.

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>
```

### 커밋 단위

- 하나의 커밋은 하나의 논리적 변경만 포함한다.
- 테스트 코드와 구현 코드는 함께 커밋한다 (TDD 흐름 유지).
- 리뷰/디버그/임시 코드를 커밋에 포함하지 않는다.

---

## 허용 Header 목록

| Header | 용도 | README 업데이트 |
|--------|------|----------------|
| `feat` | 새로운 기능 추가 | API 엔드포인트/파라미터 변경 시 필수 |
| `fix` | 버그 수정 | API 인터페이스 변경 시 필수 |
| `refactor` | 기능 변경 없는 내부 코드 개선 | 불필요 |
| `chore` | 빌드, 의존성, 설정 등 비기능적 변경 | 불필요 |
| `docs` | 문서 변경 (SPEC.md, README.md 등) | 해당 없음 |
| `test` | 테스트 코드 추가 또는 수정 | 불필요 |
| `perf` | 성능 개선 (동작 결과 동일) | 불필요 |
| `style` | 코드 포맷, 세미콜론 등 스타일 변경 | 불필요 |

### Header 추가 절차

새로운 header가 필요하면:

1. 위 표에 항목을 추가한다.
2. AGENT.md와 CLAUDE.md 양쪽에 동일하게 반영한다.
3. `docs: {header명} header 정의 추가` 커밋으로 기록한다.

> **중요:** AGENT.md와 CLAUDE.md는 항상 동일한 내용을 유지해야 한다.
> 한쪽을 수정하면 반드시 다른 쪽도 동일하게 수정한다.

---

## README 업데이트 기준

| 변경 유형 | README 업데이트 |
|-----------|----------------|
| API 엔드포인트 추가 | 필수 |
| API 요청/응답 파라미터 추가/변경/제거 | 필수 |
| HTTP 상태 코드 또는 에러 형식 변경 | 필수 |
| 내부 알고리즘 변경 (동일 인터페이스) | 불필요 |
| 버그 수정 (동일 인터페이스) | 불필요 |
| 의존성 업데이트 | 불필요 |

---

## 개발 원칙: TDD

모든 핵심 비즈니스 로직은 TDD(Test-Driven Development) 방식으로 개발한다.

### Red-Green-Refactor 사이클

```
1. Red    — 실패하는 테스트를 먼저 작성한다.
2. Green  — 테스트를 통과하는 최소한의 코드를 구현한다.
3. Refactor — 동작을 유지하면서 코드를 개선한다.
```

### 테스트 범위

- **단위 테스트 (unit):** application service layer의 모든 비즈니스 로직 (mock repository 사용)
- **통합 테스트 (integration):** JOOQ 어댑터와 실제 MySQL을 사용하는 persistence 테스트 (Testcontainers 사용)
- 커버리지 수치 목표는 없으나, 가능한 모든 케이스(정상/에러/경계값)를 작성하여
  side effect를 사전에 방지하는 것을 목표로 한다.

### 테스트 실행

```bash
./gradlew test                         # 전체 테스트 실행
./gradlew test -PtestType=unit         # 단위 테스트만 실행
./gradlew test -PtestType=integration  # 통합 테스트만 실행
```

---

## 코드 품질

커밋 전 다음을 확인한다:

```bash
./gradlew ktlintCheck    # Kotlin 코드 스타일 검사
./gradlew detekt         # 정적 분석 (코드 품질, 복잡도)
./gradlew build          # 빌드 + 전체 테스트
```

---

## 아키텍처 원칙

이 프로젝트는 **Port & Adapter (Hexagonal) 아키텍처**를 사용한다.

### 레이어 의존성 규칙

```
REST Controller (adapter/in/web)
    → Use Case Interface (application/port/in)
        ← Application Service (application/service)
            → Repository Interface (application/port/out)
                ← JOOQ Adapter (adapter/out/persistence)
                    → MySQL
```

- **Domain** (`domain/`): 순수 Kotlin 클래스. 프레임워크 의존 없음.
- **Application** (`application/`): 비즈니스 로직. Spring에 의존하지 않음.
- **Adapter** (`adapter/`): Spring MVC, JOOQ 등 외부 기술과의 연결.
- **Infrastructure** (`infrastructure/`): Spring 설정, 필터, 예외 처리.

### 의존성 방향 금지 사항

- `domain`이 `application`, `adapter`, `infrastructure`에 의존하는 것 금지
- `application`이 `adapter`, `infrastructure`에 의존하는 것 금지
- Repository 구현체(`adapter/out/`)를 Application Service에 직접 주입하는 것 금지
  (반드시 Repository 인터페이스를 통해 주입)

---

## 빠른 참조

```bash
# 환경 시작
docker compose up -d
./gradlew bootRun

# 새 기능 작업 시작
git checkout develop
git checkout -b feat/ticket-move-api

# 작업 후 커밋
git add src/main/kotlin/.../TicketService.kt \
        src/test/kotlin/.../TicketServiceTest.kt
git commit -m "feat: 티켓 컬럼 이동 기능 및 히스토리 기록 추가

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"

# 작업 완료 후 develop에 머지
git checkout develop
git merge feat/ticket-move-api
git branch -d feat/ticket-move-api
```
