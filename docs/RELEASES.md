# Releases and versioning

SemVer: developer prereleases `v0.1.0-alpha.1`, `v0.1.0-beta.1`, `v0.1.0-rc.1`; main stable `v0.1.0`. Tags are repository-wide refs; verify commit ancestry and CI before tagging. Tags are immutable, annotated, and restricted to authorized release automation. Never move or reuse tags.

Release Please proposes stable version and changelog changes via PR. Reconcile release metadata into developer via PR. Separate prerelease workflow uses authorized manual dispatch; stable release automation verifies main and the approved candidate. Explicitly orchestrate publish/deploy rather than relying on events suppressed by GITHUB_TOKEN.

GHCR images carry exact commit SHA, release version and OCI labels. Multiarch images support ARM64 and AMD64. Deploy by immutable digest, never mutable latest/developer tags. Record deployment and rollback evidence. Version/build metadata visible in Vaadin footer; do not expose private infrastructure.

Implementation: JAVA-046 through JAVA-052. No tag or release is created by bootstrap.
