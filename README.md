# Minha Vez

> **It's your turn, what can you actually do right now, and what does each option cost and deal?**
> A player's turn assistant for tabletop RPGs. Build your character; on your turn, see your
> legal options grouped by action economy, each with its resource cost and pre-computed damage.

<!-- badges: CI / coverage / license -->
![CI](https://img.shields.io/badge/CI-pending-lightgrey)
![coverage](https://img.shields.io/badge/coverage-pending-lightgrey)
![license](https://img.shields.io/badge/SRD%20content-CC--BY--4.0%20%2F%20OGL%201.0a-blue)

---

## The problem

In D&D 5e, the slowest part of combat isn't the dice, it's the moment your turn starts and you
freeze. A mid-level character juggles an **Action**, maybe a **Bonus Action**, a **Reaction**,
**Movement**, a spell list gated by remaining slots, class resources (Ki, Rage, Sorcery Points,
Channel Divinity), and on-hit riders (Sneak Attack, Divine Smite) that interact with all of the
above. The rules that bind them together (*"if you cast a bonus-action spell you can only cast a
cantrip with your action," "Sneak Attack is once per turn, not per attack," "you can concentrate
on only one spell"*) are exactly the ones people forget. So a 6-second turn becomes four minutes
of scrolling a PDF.

**Minha Vez answers one question well:** given your character's current state, it shows you,
digested, every **legal** move this turn, grouped by action economy, each with its **cost** and
its **pre-computed effect**. It does the action-economy bookkeeping so you can just play.

It's **free** and intentionally **narrower** than D&D Beyond: a turn assistant, not a store or a
full rules encyclopedia.

## Screenshot

<!-- TODO: replace with the real turn-board screenshot once the frontend ships (milestone 14/16) -->
> _Screenshot placeholder, the **Turn Board**: Action / Bonus Action / Reaction / Movement
> columns, each option showing resource cost and damage expression (e.g. `1d8 + 4 + 3d6`,
> avg 18.5), with greyed-out illegal options annotated with the reason._

## What it does (v1)

- **Build or import** a character: class, level, abilities, chosen features, known/prepared
  spells, current resources.
- Render a **turn board**: legal options grouped by **Action / Bonus Action / Reaction /
  Movement / Free**, each with **resource cost** and **pre-computed damage** (dice + modifiers +
  riders like Sneak Attack / Rage / Divine Smite).
- **Filter spells** by remaining slots (with upcasting and Pact Magic) and flag
  **concentration conflicts**.
- **Track limited-use resources** and **recharge** them correctly on short/long rests.
- Support **all 12 base classes** via a **data-driven engine**, a class is *data*, not code.

## Why these choices (the short version)

- **A pure, framework-free rules engine.** All the game logic lives in `com.minhavez.engine`, a
  pure Java module with **zero Spring imports**, deterministic, exhaustively unit-testable with
  JUnit 5, and portable. The engine's Maven module declares no Spring dependency, so the boundary
  is enforced by the build itself. ([ADR-0001](docs/adr/0001-stack.md))
- **No realtime, on purpose.** This is a single-player turn assistant with no shared state, so
  there are **no websockets/async**, adding them would be tech-for-tech.
  ([ADR-0002](docs/adr/0002-right-sizing-no-realtime.md))
- **A clean seam for other systems.** 5e is implemented as one `RuleSystem` interface
  implementation; Call of Cthulhu / Tormenta are *documented future*, not v1 scope.
  ([ADR-0003](docs/adr/0003-multi-system-abstraction.md))
- **Classes as data.** All 12 classes are declarative records (Java `record`s seeded from JSON)
  over a generic interpreter, adding a class is a data edit. SRD content (CC-BY-4.0 / OGL) ships;
  private PHB data stays local. ([ADR-0004](docs/adr/0004-data-driven-class-modeling.md))

## Tech stack

- **Backend:** Java 21 + Spring Boot (Spring Data JPA, Bean Validation, springdoc/OpenAPI).
- **Domain engine:** a pure Java module, no Spring, plain `record`s / `enum`s / `sealed interface`s.
- **Frontend:** React + TypeScript (Vite).
- **Database:** PostgreSQL with Flyway migrations.
- **Tests:** JUnit 5 + Mockito + Testcontainers (backend), Vitest + React Testing Library (front).
- **Build:** Maven (multi-module). **CI:** GitHub Actions (build, test, coverage, lint).
- **Containers:** Docker + docker-compose (app + Postgres).

## Architecture (overview)

Three layers, dependencies pointing inward toward the pure core:

```
React + TypeScript frontend  (render-only projection of the TurnBoard)
      |  JSON over REST (OpenAPI via springdoc)
Spring Boot  (thin @RestControllers, @Services, Spring Data JPA, PostgreSQL)
      |  plain Java calls (records in, records out)
com.minhavez.engine  (PURE Java, ZERO Spring, action-economy, constraints,
                      resource ledger, damage model, RuleSystem interpreter)
```

The engine takes a `TurnContext` (character state + resources + budget) and returns a
`TurnBoard` (legal, costed, pre-computed options). The frontend contains **no rules logic**; it
draws what the engine computes. See [`docs/SPEC.md`](docs/SPEC.md) sections 5 to 7 for the full
design.

## Quickstart

> Prerequisites: JDK 21, Maven, Node 20+, and Docker (for Postgres).

```bash
git clone https://github.com/<you>/minha-vez.git
cd minha-vez

# 1. Start Postgres (and the app) via Docker:
docker compose up -d db        # or `docker compose up` for the full stack

# 2. Run the backend (Spring Boot) against Postgres:
mvn -pl backend spring-boot:run

# 3. Run the frontend (Vite dev server):
cd frontend && npm install && npm run dev

# Run the full test suite (engine unit tests + Spring Boot integration tests):
mvn verify                     # Testcontainers spins up Postgres for integration tests
```

- API: http://localhost:8080 (OpenAPI UI at `/swagger-ui.html`, schema at `/v3/api-docs`)
- Frontend: http://localhost:5173

_(SRD data is seeded automatically; private PHB data, if present, loads from a git-ignored local
file, see [ADR-0004](docs/adr/0004-data-driven-class-modeling.md).)_

## Documentation

- **[`docs/SPEC.md`](docs/SPEC.md)**: full technical spec, problem & validation, scope,
  the core engine, domain model (in Java terms), architecture, quality/TDD plan, roadmap, risks.
- **ADRs** (decision log with trade-offs):
  - [0001, Stack: Java 21 + Spring Boot + React/TS + PostgreSQL](docs/adr/0001-stack.md)
  - [0002, Right-sizing: no websockets/async](docs/adr/0002-right-sizing-no-realtime.md)
  - [0003, Multi-system abstraction (`RuleSystem` seam)](docs/adr/0003-multi-system-abstraction.md)
  - [0004, Data-driven class modeling](docs/adr/0004-data-driven-class-modeling.md)

## Testing & quality

- **TDD**: the engine is built test-first with JUnit 5; each rule is a failing test quoting the
  rulebook, then the minimal generic code to pass it. Pure + deterministic, so no mocks, no DB,
  no network for engine tests.
- **CI** (GitHub Actions, every push): full `mvn verify` (engine unit + Spring Boot integration
  tests on Postgres via Testcontainers), coverage gate (**>= 85% on the engine**, JaCoCo),
  **engine-purity gate** (fails if a Spring/Jakarta import appears in the engine module),
  Spotless + Checkstyle (Java) and ESLint + Prettier (frontend), OpenAPI schema validation.
- See [`docs/SPEC.md`](docs/SPEC.md) section 8 for the test strategy and concrete engine test
  cases.

## Limitations & non-goals (v1)

No realtime/multiplayer, no DM tooling, no maps/positioning, **no dice rolling** (it computes the
expression + average; you roll), no non-5e systems as shipped content, no full rules
encyclopedia. These are deliberate, see [`docs/SPEC.md`](docs/SPEC.md) section 3.2 and the ADRs.

## What's next (post-v1)

A second `RuleSystem` implementation (Call of Cthulhu d100) to prove the seam, broader
subclass/feat coverage, turn-to-turn diffs, and an optional read-only DM view (still no realtime).
See [`docs/SPEC.md`](docs/SPEC.md) section 12.

## Licensing & attribution

SRD 5.1 content is used under **OGL 1.0a** / **CC-BY-4.0** and is the only game content shipped in
this repository. _Player's Handbook_-specific content is **not** included; it loads from a private,
git-ignored local file for owners of the book. This is not an official Wizards of the Coast product.

## Contributing

Issues and PRs welcome, the design is laid out in `docs/` precisely so the reasoning is open to
critique. If you disagree with a decision, the relevant ADR is the place to argue it.
