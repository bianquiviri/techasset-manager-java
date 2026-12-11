# Deployment plan

Local: Docker Compose on macOS ARM64 or Linux AMD64. Staging: developer trusted builds at proposed `https://techasset-dev.josebianco.dev` (restricted access). Production: approved stable main release at proposed `https://techasset.josebianco.dev`. Both on Omen via Cloudflare Tunnel; separate Compose projects, networks, volumes, DBs and secrets. PostgreSQL never exposed publicly. Only synthetic demo data.

GitHub-hosted CI for untrusted PRs; never run them on the Omen. Trusted release deployment uses least-privilege credentials and approved environment or manual operator gate. Bind application origin privately, validate HTTPS, session behavior and health. Back up DB before incompatible migrations; record previous digest and test restore. DNS, tunnel and deployment are not provisioned by bootstrap.
