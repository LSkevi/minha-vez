# ADR 0003: Multi-system abstraction, the `RuleSystem` seam

- Status: Accepted
- Date: 2026-06-17
- Deciders: Lucas Stankevicius

## Context

v1 implements **D&D 5e**. But the *idea* of Minha Vez ("on your turn, show your legal, costed,
pre-computed options") is not specific to 5e. Other systems (Call of Cthulhu's d100, Tormenta)
have their own action economies, resources, and resolution math. We want the architecture to
leave a **clean seam** for other systems **without** building any of them in v1 (that would be
premature generality, a red flag). The question is: how much abstraction, and where?

## Decision

Introduce a thin **`RuleSystem` Java interface** that the generic engine programs against, with
**exactly one concrete implementation in v1: `Dnd5eRuleSystem`.** A `RuleSystem` is the bundle of
system-specific definitions the generic interpreter consults:

```java
public interface RuleSystem {
    RuleSystemId id();
    ActionEconomy actionEconomy();          // which budgets exist and their reset cadence
    RechargeSemantics rechargeSemantics();  // what each recharge class means
    PredicateVocabulary predicates();       // what `requires` clauses can test
    DamageModel damageModel();              // how an effect's numbers are computed
}
```

The generic engine code (budget tracker, ledger, constraint evaluator, board assembler) depends
only on this **interface** and on the data records; it is handed a `RuleSystem` and character
data and produces a `TurnBoard`. The 5e specifics live entirely in `Dnd5eRuleSystem`. Other
systems are **documented future**, reachable by adding a new class that `implements RuleSystem`
plus its data, not by editing the engine core.

## Rationale

- **Java interfaces and polymorphism make this seam free.** The engine already needs to be
  data-driven (ADR-0004 makes *classes* data); making the *system* a strategy behind an interface
  is the standard, idiomatic Java way to keep the core open for extension and closed for
  modification. There is no framework, no plugin loader, no DSL, just an interface and one
  implementation. Selecting a system is `Map<RuleSystemId, RuleSystem>` lookup (and in the Spring
  layer, the single `Dnd5eRuleSystem` is just a `@Component`; the engine itself stays
  Spring-free and receives the interface as a constructor argument).
- **It strengthens the v1 design, not just the future.** Forcing 5e to be "just one `RuleSystem`
  implementation" prevents 5e assumptions from leaking into the generic engine, which keeps the
  core honest and the purity boundary sharp. The compiler enforces that the engine touches 5e
  only through the interface.
- **It is an architectural story, not a feature.** A clean seam for extension that is *documented*
  and *deliberately not implemented* is the right level of foresight. Building CoC now would be
  scope creep; pretending 5e is the only possible world would be short-sighted. This is the
  middle path.

## What is explicitly NOT in v1

- No Call of Cthulhu implementation, no Tormenta implementation, no second data set.
- No plugin/registry loading mechanism beyond selecting the one built-in implementation by id.
- No abstraction over anything we do not already have two concrete reasons to abstract.

## Alternatives considered

- **Hard-code 5e throughout the engine.** Rejected: 5e concepts would contaminate the core,
  making the "generic interpreter" claim false and a future system a rewrite.
- **Build a full plugin system / rules DSL now.** Rejected: textbook premature generality with
  one implementation; high cost, speculative payoff, exactly the over-engineering the evaluator
  dislikes.
- **A general "rules engine framework."** Rejected: we are building a product, not a framework;
  the interface is the minimum that keeps v1 clean and the door open.
- **An abstract base class instead of an interface.** Rejected: there is no shared implementation
  to inherit (the generic behavior lives in the engine, the variation lives in the strategy), so
  an interface is the cleaner contract and leaves room for a future system to compose differently.

## Consequences

- (+) 5e is forced to be a clean, swappable strategy behind an interface, giving a sharper, more
  honest core.
- (+) A documented, low-cost extension point that proves architectural foresight without scope creep.
- (+) A second system later is *additive* (a new `implements RuleSystem` + data), not a refactor.
- (-) A small indirection cost in v1 (the engine talks to the `RuleSystem` interface, not to 5e
  directly), accepted because it costs little and buys the boundary.
- (-) Risk that the interface is subtly 5e-shaped. **Mitigated** by keeping it minimal and
  revisiting it the first time a genuinely different system (d100) is attempted, which is the
  listed next step in SPEC section 12, not a v1 deliverable.
