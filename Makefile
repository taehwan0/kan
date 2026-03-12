.PHONY: all build test test-unit test-int lint check clean run help

## 기본 타겟
all: check build

## ─── 빌드 ───────────────────────────────────────────────

build: ## 전체 빌드 (컴파일 + 테스트 + lint)
	./gradlew build

run: ## 서버 실행
	./gradlew bootRun

## ─── 테스트 ─────────────────────────────────────────────

test: ## 전체 테스트 실행
	./gradlew test

test-unit: ## 단위 테스트만 실행
	./gradlew test -PtestType=unit

test-int: ## 통합 테스트만 실행
	./gradlew test -PtestType=integration

## ─── 코드 품질 ──────────────────────────────────────────

lint: ## ktlint + detekt 실행
	./gradlew ktlintCheck detekt

check: lint test ## lint + 전체 테스트

## ─── 정리 ───────────────────────────────────────────────

clean: ## 빌드 산출물 제거
	./gradlew clean

## ─── 도움말 ─────────────────────────────────────────────

help: ## 사용 가능한 명령어 목록 출력
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) \
		| awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-15s\033[0m %s\n", $$1, $$2}'
