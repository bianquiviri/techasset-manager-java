.PHONY: help context map deploy-config
help:
	@echo 'make context ISSUE=123 | make map | make deploy-config ENV=development'
context:
	python3 .agent/scripts/prepare-context.py "$(ISSUE)"
map:
	python3 .agent/scripts/generate-map.py
deploy-config:
	@case "$(ENV)" in development|production) ;; *) echo 'ENV must be development or production'; exit 1;; esac
	docker compose --env-file deploy/$(ENV)/.env -f deploy/compose.yaml config --quiet
