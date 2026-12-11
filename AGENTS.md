# Engineering agents

Human Tech Lead owns scope, architecture decisions, integration and merge approval. Agents are roles, not autonomous GitHub identities. Read the issue and dependencies before editing; do not start implementation on blocked tasks. Work in a dedicated branch/worktree (`agent/<role>/<issue-number>`). Never commit directly to main during implementation. Do not edit another role's files without coordination. Keep PRs small, link the issue, describe tests and assumptions, and request human review. No credentials, real customer data or internal network details in public files, logs or screenshots. Never deploy from an untrusted pull request. Stop and report conflicts, failing checks and security findings; never conceal them.

## Roles
- **Lead**: product scope, contracts, architecture, reviews and final merge/deploy approval.
- **Backend**: domain, application ports, services, JPA adapters, Flyway migrations, seeders; owns `src/main/java/**/domain`, `application`, `persistence` and `db/migration` (coordinate migration names).
- **Frontend**: Vaadin views, forms, Binder, accessibility and navigation; owns `src/main/java/**/ui` and themes. Uses application ports and DTOs, not repositories.
- **QA**: independent test plans, unit/integration/browser tests and evidence; coordinates test paths with implementers. Cannot waive failing tests.
- **SRE**: Docker, Compose, CI, health, deployment, backup and rollback. No public SSH or DB. Deployment secrets remain on host or protected GitHub environment.
- **Security**: threat model, Spring Security, authorization and abuse prevention, dependency/secret scanning. Reviews all public deployment gates.

Role-specific instructions: `docs/agents/`. All agents follow the same quality gate: build/tests pass, no committed secrets, documented behavior, human review. No self-approval. Only synthetic demo data. Human approval required for changes to public exposure and infrastructure.
