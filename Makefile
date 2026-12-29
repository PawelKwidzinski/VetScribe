.PHONY: dev dev-build dev-down dev-restart dev-logs css-build san-generate lexicons-generate test test-unit test-integration lint format compile clean help

dev: ## Start development environment
	docker compose up

dev-build: ## Rebuild and start development environment
	docker compose up --build

dev-down: ## Stop development environment
	docker compose down

dev-restart: ## Restart development containers
	docker compose restart

dev-logs: ## Show development application logs
	docker compose logs -f app

css-build: ## Build static CSS with the Tailwind standalone CLI
	bash scripts/build-css.sh

san-generate: ## Generate or update the PKCS12 keystore using $SAN
	bash scripts/generate-san.sh

lexicons-generate: ## Regenerate lexicon YAML from the terminology asset
	python3 scripts/generate-lexicons.py

test: ## Run all tests
	mvn --batch-mode --no-transfer-progress test

test-unit: ## Run unit tests
	mvn --batch-mode --no-transfer-progress test

test-integration: ## Run integration tests
	mvn --batch-mode --no-transfer-progress verify

lint: ## Run compile/static lint check
	mvn --batch-mode --no-transfer-progress compile

format: ## Format code via Spotless (configured in implementation phase)
	mvn --batch-mode spotless:apply

compile: ## Compile application
	mvn --batch-mode --no-transfer-progress compile

clean: ## Clean build artifacts and containers
	mvn --batch-mode clean
	docker compose down -v

help: ## Show this help
	@grep -E "^[a-zA-Z_-]+:.*?## .*$$" $(MAKEFILE_LIST) | sort

.DEFAULT_GOAL := help
