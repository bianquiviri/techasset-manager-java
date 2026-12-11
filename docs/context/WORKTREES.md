# Parallel local work
From the repository root, after checking dependencies and fetching origin:
```bash
git fetch origin
git worktree add ../techasset-issue-12 -b feature/12-asset-domain origin/developer
cd ../techasset-issue-12
```
Example issue number only; use the actual GitHub issue. One worktree and branch per issue; do not share uncommitted changes. Coordinate shared contracts and Flyway migration names. Use a unique Compose project name per worktree (`docker compose -p techasset-12 ...`) and distinct host ports when running simultaneously; never share database volumes. On the other machine fetch the branch from origin, rather than copying the worktree. Push only the temporary branch and open a PR to developer. Remove worktrees after merge and clean status; do not delete data volumes blindly.
