# Git Flow (simplified)

Permanent branches: `main` (production), `developer` (integration). All changes after the initial repository commit go through PRs. No direct pushes, including documentation and configuration. Temporary branches use `feature/<issue>-slug`, `bugfix/`, `hotfix/`, `refactor/`, `docs/`, `test/`, or `chore/`.

Create temporary branches from developer; use separate worktrees and one issue per branch. Squash feature PRs into developer with Conventional Commit titles. Release PRs from developer to main use merge commits to preserve ancestry; do not delete developer. Hotfix branches start from main, merge via PR into main, then reconcile main into developer via PR. No force pushes or deletion of permanent branches.

Require passing CI and resolved conversations on both permanent branches. Protect tags separately. Owner authorizes merges; independent human approval is optional until a second collaborator exists. No agent may merge or bypass policies on its own. Enable rulesets in JAVA-035 and validate in JAVA-045. Bootstrap cannot claim rulesets are active until verified.

```bash
git fetch origin
git switch developer
git pull --ff-only origin developer
git switch -c feature/12-asset-domain
# edit, test and commit
git push -u origin HEAD
gh pr create --base developer --fill
```
