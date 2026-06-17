# ADR 0001: Stack, Java 21 + Spring Boot + React/TypeScript + PostgreSQL

- Status: Accepted
- Date: 2026-06-17
- Deciders: Lucas Stankevicius

## Context

Minha Vez needs: (1) a place for the **pure rules engine** to live and be tested in isolation;
(2) a small **transactional API** with real write operations (build a character, spend a
resource, take a rest); (3) **persistence** of character state and resource ledgers; (4) a
**client** that renders the turn board and posts player choices. It must be cheap to host, easy
to set up with one command, and legible to an evaluator who values right-sized, boring
technology and principles over specific tools.

The problem shape is a synchronous request/response domain service over a relational model,
*not* a real-time system (see ADR-0002) and *not* a read-only aggregator.

A note on the evaluator: Ferreri does not require a specific stack and values principles
(product-first, specification before code, TDD, clean architecture, right-sizing, granular
commits) over any particular framework. The stack below is chosen to demonstrate those
principles on the technologies the author is strongest in.

## Decision

- **Backend: Java 21 + Spring Boot.** The rules engine is a **separate pure Java module**
  (`engine/`, package `com.minhavez.engine`) with **zero Spring or framework imports**; Spring
  Boot is only the adapter/persistence/HTTP layer around it (`backend/` module).
- **Frontend: React + TypeScript (Vite).** A render-only SPA that draws the `TurnBoard` JSON and
  posts choices, with types mirroring the engine records.
- **Database: PostgreSQL.** Relational model for characters, owned features, spellbook entries,
  and resource ledgers, with real migrations via **Flyway**.
- **Persistence: Spring Data JPA** over Postgres.
- **Build: Maven** (multi-module: parent + `engine/` + `backend/`). **Gradle** is a viable
  alternative and is noted as such; Maven is chosen for ubiquity and the simplest possible
  reproducible build for an evaluator to run.
- **Tests: JUnit 5 + Mockito** on the backend (with **Testcontainers** for Postgres integration
  tests, **JaCoCo** for coverage); **Vitest + React Testing Library** on the frontend.
- **Packaging: Docker + docker-compose** for one-command local run and identical CI/prod images
  (multi-stage build: Maven build, then a slim JRE runtime).

## Rationale

- **The candidate's real strengths are Java and TypeScript.** The point of this project is to
  show strong engineering judgment, not to learn a stack on the job. Java 21 + Spring Boot and
  React + TypeScript are exactly where the author can demonstrate clean architecture, TDD, and
  maintainability without fighting the tools.
- **Java's strong, static type system fits a rules engine.** The engine is a bounded vocabulary
  of budgets, resources, predicates, and effects. Modeling these as `record`s, `enum`s, and
  `sealed interface`s makes illegal states unrepresentable and makes the compiler enforce
  exhaustive handling of every effect/predicate kind (an unhandled case is a compile error).
  This is precisely the kind of correctness the engine needs, and it reads as deliberate
  architecture rather than defensive runtime checks.
- **A pure Java engine module is the core architectural claim.** Keeping the engine framework-free
  means the business logic is exhaustively unit-testable with JUnit 5 alone (no Spring context,
  no DB, no HTTP), deterministic, and portable to other rule systems (ADR-0003). The Maven module
  declares no Spring dependency, so the boundary is enforced by the dependency graph, not just by
  convention. Spring earns its place only where a framework genuinely helps: persistence, HTTP,
  validation, serialization, dependency injection, not in the domain.
- **Spring Boot is right-sized for a small transactional API with a relational model.** It gives
  Spring Data JPA repositories, Bean Validation at the boundary, Jackson serialization, and
  springdoc for an OpenAPI schema, all batteries the project actually uses. It is boring and
  proven, which is the point.
- **PostgreSQL over an embedded DB:** the back-end role we are demonstrating values real DB
  modeling + migrations + integration tests; Postgres is the production target and has a free
  serverless tier (Neon). The data is genuinely relational (a character owns features and ledger
  rows). Flyway gives versioned, reviewable schema history.
- **React + TypeScript over server-rendered templates:** the turn board is an interactive,
  stateful client surface (resource tracker, option selection) and a clean API boundary lets the
  frontend be a pure projection of the engine's output. TypeScript keeps the client types honest
  against the OpenAPI contract. The split also demonstrates API design as a skill.

## Alternatives considered

- **Node + NestJS (TypeScript) for the backend.** Genuinely tempting: one language across the
  stack, and the author knows TypeScript well. Rejected for v1 because Java's static type system
  and sealed/exhaustive types express the rules engine's bounded vocabulary more rigorously, and
  because demonstrating strong Java backend architecture is more differentiating for this role.
  The architectural seam (pure core, thin adapters) would be identical in Nest; the choice is
  about which language showcases the engine's correctness story best.
- **Quarkus or Micronaut instead of Spring Boot.** Lighter and faster to start, but Spring Boot's
  ecosystem (Spring Data JPA, validation, springdoc, Testcontainers integration) is the most
  boring, best-documented option and maps exactly to this CRUD-plus-domain shape. Reaching for a
  newer framework here would be resume-driven, not requirement-driven.
- **Plain Spring (no Boot) or a micro-framework (Javalin/Spark).** Viable and minimal, but we
  would reassemble auto-configuration, validation, and migration wiring by hand. Spring Boot
  gives those out of the box with less code to own, while we keep the domain core framework-free
  anyway.
- **A single Next.js full-stack app.** Tempting for one deploy, but it would blur the clean
  domain/adapter/presentation seam this project is built to showcase, and push rules logic toward
  the client. The strict pure-Java-core boundary is more valuable than one fewer service.
- **An embedded DB only (H2/SQLite).** Fine for fast local engine iteration, but skips the
  DB-modeling/migrations/integration ground the back-end role explicitly values; we keep an
  embedded DB available for quick local runs but ship and test on Postgres (via Testcontainers).

## Consequences

- (+) Pure, framework-free Java engine module gives fast deterministic tests, portability, and
  auditability; the dependency graph enforces the boundary.
- (+) Boring, well-understood stack with first-class migrations (Flyway), JPA, OpenAPI
  (springdoc), and free hosting.
- (+) Strong static typing (records, enums, sealed interfaces) encodes the rules vocabulary so
  illegal states are unrepresentable and effect handling is exhaustively checked at compile time.
- (+) Clear three-layer seam (core, adapters, presentation) that reads as deliberate.
- (-) Two deployables (Spring Boot API + React SPA) instead of one, accepted for the
  architectural clarity it buys.
- (-) Spring Boot is "heavy" for a small API, accepted because we use its batteries and keep it
  out of the domain core.
- (-) JVM start time / image size is larger than a Node service, accepted: a multi-stage Docker
  build with a slim JRE keeps it modest and there is no realtime/scale pressure (ADR-0002).
- The engine module's `pom.xml` declares no Spring dependency, and a CI gate additionally greps
  the engine package for framework imports (`org.springframework`, `jakarta.persistence`) and
  fails the build if any appear, enforcing the boundary mechanically rather than by convention.
