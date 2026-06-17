# ADR 0002: Right-sizing, no websockets, no async (deliberate)

- Status: Accepted
- Date: 2026-06-17
- Deciders: Lucas Stankevicius

## Context

"Turn assistant for a tabletop game played live at a table" pattern-matches, for many engineers,
to *real-time multiplayer*: websockets, shared session state, push updates, an async event loop,
maybe a message broker. It would be easy, and resume-flattering, to build that. This ADR exists
to record, **before any code**, that we are deliberately **not** doing it, and why.

## Decision

Minha Vez v1 is a **synchronous request/response** application. **No websockets, no async event
loop, no real-time shared state, no background workers, no message broker.** A player's client
asks the API for their turn board and posts their choices; that is the entire interaction model.

## Rationale

- **The product is single-player by nature.** Minha Vez assists *one player* with *their own*
  turn: it reads their character state and returns *their* legal options. Nothing about that
  needs another participant's input in real time. The DM and other players are out of scope
  (SPEC sections 3 and 4.2).
- **There is no shared mutable state to synchronize.** Each character's resource ledger is owned
  by one user and changes only when that user acts. Without shared state, websockets solve a
  problem we do not have.
- **Turn cadence is human-slow.** A turn is a deliberate decision a person makes over seconds;
  a request/response round-trip is far faster than needed. Latency is a non-issue.
- **Right-sizing is the discipline.** Reaching for real-time on a problem that does not need it is
  tech for its own sake. The mature move is to *justify the absence* of the fancy option rather
  than add it to look sophisticated.
- **Synchronous lets the engine stay pure.** A pure, deterministic, side-effect-free engine
  (SPEC section 5.3) is trivially called inside a normal Spring MVC request handler. Async or
  event-driven plumbing would add concurrency concerns around state with no domain benefit.
- **Cheaper, simpler ops.** No persistent connections, no broker, no worker fleet, so the app
  fits free/low tiers (SPEC section 9) and is easy to reason about, deploy, and debug.

## Alternatives considered

- **Websocket-based live board.** Rejected: solves multi-user real-time sync that this
  single-player tool does not have. Pure cost, no benefit.
- **Reactive/async Spring (WebFlux) everywhere.** Rejected for v1: no I/O-bound fan-out or
  long-lived connections to justify it; standard blocking Spring MVC over a small Postgres is
  simpler, and reactive plumbing would complicate the pure-engine call path for nothing.
- **Background task queue (a job runner, message queue, etc.) for "recompute".** Rejected: the
  engine is fast and pure; recomputation is just a synchronous method call inside the request.

## Consequences

- (+) Simpler architecture, simpler tests, cheaper hosting, a clearer story.
- (+) The pure engine plugs straight into ordinary Spring MVC request handlers.
- (+) A documented, defensible "we chose *not* to", a maturity signal, not a gap.
- (-) If a genuinely real-time feature ever appears (e.g. a live DM-shared board), it would need
  new infrastructure. **Accepted:** that is a different product; if needed it can be served by
  polling/refresh first, and only escalated to push if a measured need appears.
- This decision is revisited only when there is a concrete, validated requirement for shared
  real-time state, not before.
