.PHONY: dev dev-build dev-down dev-restart dev-logs css-build san-generate lexicons-generate test test-unit test-integration lint format compile clean help probe probe-config profile-rtx-hybrid profile-solo-vulkan profile-rtx compose-config offline-bundle offline-install

dev: dev-build ## Start the first delivery profile (rtx-hybrid)

dev-build: ## Build the runner image and start development environment
	docker build --target runner -t "$${VETASSISTANT_IMAGE:-vetassistant:v1.0}" -f Dockerfile .
	docker compose -f compose.rtx-hybrid.yml up -d

dev-down: ## Stop development environment
	docker compose -f compose.rtx-hybrid.yml down

dev-restart: ## Restart development containers
	docker compose -f compose.rtx-hybrid.yml restart

dev-logs: ## Show development application logs
	docker compose -f compose.rtx-hybrid.yml logs -f app

css-build: ## Build static CSS with the Tailwind standalone CLI
	bash scripts/build-css.sh

san-generate: ## Generate or update the PKCS12 keystore using $SAN
	bash scripts/generate-san.sh

lexicons-generate: ## Regenerate lexicon YAML from the terminology asset
	python3 scripts/generate-lexicons.py

probe: ## Select a profile and check Compose plus available hardware
	bash scripts/profile-probe.sh

probe-config: ## Validate profile selection without requiring GPU hardware
	bash scripts/profile-probe.sh --config-only

profile-rtx-hybrid: ## Deliver profile 1: AMD iGPU Vulkan + RTX LLM
	bash scripts/profile-probe.sh --profile rtx-hybrid
	docker compose -f compose.rtx-hybrid.yml -f compose.prod.yml up -d --no-build

profile-solo-vulkan: ## Deliver profile 2: one-engine sequential Vulkan swap
	bash scripts/profile-probe.sh --profile solo-vulkan
	docker compose --profile solo-vulkan-whisper -f compose.yml -f compose.prod.yml up -d --no-build

profile-rtx: ## Deliver profile 3: resident RTX Whisper + LLM, FIFO parallel 1
	bash scripts/profile-probe.sh --profile rtx-cuda
	docker compose -f compose.rtx.yml -f compose.prod.yml up -d --no-build

compose-config: ## Validate all hardware presets with the no-build production override
	docker compose -f compose.rtx-hybrid.yml -f compose.prod.yml config --quiet
	docker compose -f compose.yml -f compose.prod.yml config --quiet
	docker compose -f compose.rtx.yml -f compose.prod.yml config --quiet

offline-bundle: ## Build a prebuilt image USB bundle on a connected builder
	bash scripts/build-offline-bundle.sh "$(BUNDLE_DIR)"

offline-install: ## Install from a USB bundle using only Docker and --no-build
	bash scripts/install-offline-bundle.sh "$(PROFILE)"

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
	docker compose -f compose.rtx-hybrid.yml down -v

help: ## Show this help
	@grep -E "^[a-zA-Z_-]+:.*?## .*$$" $(MAKEFILE_LIST) | sort

.DEFAULT_GOAL := help
