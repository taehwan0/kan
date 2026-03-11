# kan

로컬 환경에서 동작하는 칸반 보드 관리 도구입니다. CLI를 통해 보드, 티켓, 마일스톤을 관리하며, AI 에이전트가 도구로 활용하는 것을 주요 목적으로 설계되었습니다.

- **오프라인 우선:** 모든 데이터는 로컬 SQLite에 저장됩니다.
- **AI 에이전트 친화적:** JSON 기본 출력, 명확한 종료 코드, 구조화된 에러 응답
- **단일 바이너리:** 의존성 없이 단일 실행 파일로 동작합니다.

전체 기술 명세는 [SPEC.md](./SPEC.md)를 참고하세요.

---

## 설치

### 소스에서 빌드

```bash
git clone https://github.com/yourname/kan.git
cd kan
make build
# bin/kan 에 바이너리가 생성됩니다
```

### PATH에 추가

```bash
cp bin/kan /usr/local/bin/kan
```

---

## 빠른 시작

```bash
# 보드 생성 후 기본 보드로 설정
kan board create --name 개발
kan board use 개발

# 마일스톤 생성
kan milestone create --title "v0.1.0" --due-date 2026-04-30

# 티켓 생성
kan ticket create --title "티켓 API 구현" --priority high --milestone 1

# 티켓 목록 조회
kan ticket list

# 티켓을 WIP으로 이동
kan ticket move 1 --column WIP

# 검색
kan search --query "API 구현"
```

---

## CLI 명령어

출력 포맷은 `--format` 플래그로 지정합니다: `json`(기본), `table`, `plain`

### 보드

```bash
kan board create  --name <이름> [--description <설명>] [--auto-archive-days <일수>]
kan board list
kan board show    <보드>
kan board update  <보드> [--name <이름>] [--description <설명>] [--auto-archive-days <일수>]
kan board delete  <보드> --force
kan board use     <보드>          # 기본 보드 설정
```

### 컬럼

```bash
kan column list    [--board <보드>]
kan column create  --name <이름> --position <위치> [--board <보드>]
kan column show    <컬럼ID>
kan column delete  <컬럼ID> [--move-to <컬럼ID>]
```

> 고정 컬럼(`TODO`, `WIP`, `DONE`, `ARCHIVED`)은 삭제하거나 이름을 변경할 수 없습니다.

### 마일스톤

```bash
kan milestone create  --title <제목> [--description <내용>] [--due-date <날짜>] [--board <보드>]
kan milestone list    [--board <보드>]
kan milestone show    <마일스톤ID>
kan milestone update  <마일스톤ID> [--title <제목>] [--description <내용>] [--due-date <날짜>]
kan milestone delete  <마일스톤ID>
```

### 티켓

```bash
kan ticket create   --title <제목> [--body <내용>] [--priority low|medium|high]
                    [--column <컬럼>] [--milestone <마일스톤ID>] [--parent <티켓ID>]
                    [--label <라벨>]... [--due-date <날짜>] [--board <보드>]

kan ticket list     [--board <보드>] [--column <컬럼>] [--milestone <마일스톤ID>]
                    [--priority <우선도>] [--label <라벨>]...
                    [--due-date-before <날짜>] [--due-date-after <날짜>]
                    [--include-deleted] [--limit <N>] [--offset <N>]

kan ticket show     <티켓ID> [--include-children] [--include-comments]
kan ticket update   <티켓ID> [--title <제목>] [--body <내용>] [--priority <우선도>]
                             [--due-date <날짜>] [--milestone <마일스톤ID>] [--parent <티켓ID>]
kan ticket move     <티켓ID> --column <컬럼>
kan ticket delete   <티켓ID> [--hard]    # 기본은 소프트 삭제
kan ticket restore  <티켓ID>
kan ticket archive  <티켓ID>
```

### 라벨

```bash
kan label create  --name <이름> [--color <hex>] [--board <보드>]
kan label list    [--board <보드>]
kan label update  <라벨ID> [--name <이름>] [--color <hex>]
kan label delete  <라벨ID>
kan label attach  --ticket <티켓ID> <라벨ID>
kan label detach  --ticket <티켓ID> <라벨ID>
```

### 댓글

```bash
kan comment create  --ticket <티켓ID> --body <내용>
kan comment list    --ticket <티켓ID>
kan comment update  <댓글ID> --body <내용>
kan comment delete  <댓글ID>
```

### 히스토리

```bash
kan history list  --ticket <티켓ID> [--action <액션>] [--limit <N>] [--offset <N>]
kan history show  <히스토리ID>
```

### 검색

```bash
kan search --query <검색어> [--board <보드>] [--column <컬럼>] [--milestone <마일스톤ID>]
           [--priority <우선도>] [--label <라벨>]...
           [--due-date-before <날짜>] [--due-date-after <날짜>]
           [--limit <N>] [--offset <N>]
```

FTS5 문법을 지원합니다: `"정확한 구문"`, `단어1 OR 단어2`, `접두*`

### 설정

```bash
kan config get    <키>
kan config set    <키> <값>
kan config list
kan config reset  <키>
```

### 초기화

```bash
kan init [--db <경로>]    # DB 초기화 (첫 실행 시 자동 수행)
```

---

## 종료 코드

| 코드 | 의미 |
|------|------|
| 0 | 성공 |
| 1 | 내부 오류 |
| 2 | 잘못된 인수 |
| 3 | 리소스 없음 |
| 4 | 제약 조건 위반 |

---

## 설정 파일

`~/.kan/config.json`

```json
{
  "default_board": "개발",
  "db_path": "~/.kan/kan.db",
  "default_format": "json",
  "auto_archive_on_startup": true
}
```

환경 변수로도 설정 가능합니다: `KAN_DB_PATH`, `KAN_BOARD`, `KAN_FORMAT`

---

## 개발 참여

브랜치 전략, 커밋 규칙, TDD 가이드는 [AGENT.md](./AGENT.md)를 참고하세요.

```bash
make test    # 전체 테스트 실행
make lint    # 린트 검사
make build   # 바이너리 빌드
```
