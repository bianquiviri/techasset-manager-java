# ADR 0001 — Modular monolith
Status: proposed, owner approval required. Use one Spring Boot deployment with feature-oriented hexagonal modules. Alternatives: microservices, layered CRUD. Benefits: simpler transactions and deployment while learning boundaries. Tradeoff: shared process and database; enforce module contracts with tests.
