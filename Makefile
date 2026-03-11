.PHONY: all build test test-unit test-int lint vet fmt check clean help

BINARY     := kan
BUILD_DIR  := bin
CMD_PATH   := ./cmd/kan
GO         := go

## 기본 타겟
all: check build

## ─── 빌드 ───────────────────────────────────────────────

build: ## 바이너리 빌드 → bin/kan
	@mkdir -p $(BUILD_DIR)
	$(GO) build -o $(BUILD_DIR)/$(BINARY) $(CMD_PATH)

install: build ## 시스템 PATH에 설치 (/usr/local/bin)
	cp $(BUILD_DIR)/$(BINARY) /usr/local/bin/$(BINARY)

## ─── 테스트 ─────────────────────────────────────────────

test: ## 전체 테스트 실행 (race detector 포함)
	$(GO) test ./... -v -race -count=1

test-unit: ## 단위 테스트만 실행 (integration 태그 제외)
	$(GO) test ./... -v -race -count=1 -short

test-int: ## 통합 테스트만 실행
	$(GO) test ./... -v -race -count=1 -run Integration

## ─── 코드 품질 ──────────────────────────────────────────

lint: ## golangci-lint 실행
	golangci-lint run ./...

vet: ## go vet 실행
	$(GO) vet ./...

fmt: ## gofmt 포맷 검사 (수정하지 않음)
	@diff=$$(gofmt -l .); \
	if [ -n "$$diff" ]; then \
		echo "포맷이 맞지 않는 파일:"; \
		echo "$$diff"; \
		exit 1; \
	fi

fmt-fix: ## gofmt 포맷 자동 수정
	gofmt -w .

check: fmt vet lint ## 포맷 + vet + lint 한 번에 실행

## ─── 정리 ───────────────────────────────────────────────

clean: ## 빌드 산출물 제거
	rm -rf $(BUILD_DIR)

## ─── 도움말 ─────────────────────────────────────────────

help: ## 사용 가능한 명령어 목록 출력
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) \
		| awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-15s\033[0m %s\n", $$1, $$2}'
