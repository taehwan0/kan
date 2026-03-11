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
        ├── fix/archive-trigger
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
- 예시: `feat/ticket-api`, `fix/soft-delete-fts-sync`, `chore/update-deps`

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
fix: 소프트 삭제된 티켓이 FTS 인덱스에서 제거되지 않는 버그 수정

FTS5 트리거가 is_deleted 플래그 변경을 감지하지 못하는 문제였음.
UPDATE 트리거에 is_deleted 변경 케이스를 추가하여 해결.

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
| `feat` | 새로운 기능 추가 | 인터페이스 변경 시 필수 |
| `fix` | 버그 수정 | 인터페이스 변경 시 필수 |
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
| CLI 명령어 추가 | 필수 |
| 명령어 플래그 추가/변경/제거 | 필수 |
| 출력 포맷 변경 | 필수 |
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

- **단위 테스트 (unit):** service layer의 모든 비즈니스 로직
- **통합 테스트 (integration):** SQLite 어댑터와 실제 DB를 사용하는 repository 테스트
- 커버리지 수치 목표는 없으나, 가능한 모든 케이스(정상/에러/경계값)를 작성하여
  side effect를 사전에 방지하는 것을 목표로 한다.

### 테스트 실행

```bash
make test        # 전체 테스트 실행
make test-unit   # 단위 테스트만 실행
make test-int    # 통합 테스트만 실행
```

---

## 코드 품질

커밋 전 다음을 확인한다:

```bash
make lint    # golangci-lint 실행
make vet     # go vet 실행
make fmt     # gofmt 포맷 확인
```

`make check` 로 위 세 가지를 한 번에 실행할 수 있다.

---

## 빠른 참조

```bash
# 새 기능 작업 시작
git checkout develop
git checkout -b feat/my-feature

# 작업 후 커밋
git add internal/service/ticket.go internal/service/ticket_test.go
git commit -m "feat: 티켓 우선도 변경 기능 및 테스트 추가

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"

# 작업 완료 후 develop에 머지
git checkout develop
git merge feat/my-feature
git branch -d feat/my-feature
```
