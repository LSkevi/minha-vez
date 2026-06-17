# ADR 0004: Data-driven class modeling (all 12 classes as data)

- Status: Accepted
- Date: 2026-06-17
- Deciders: Lucas Stankevicius

## Context

v1 must support **all 12 D&D 5e base classes** (Barbarian, Bard, Cleric, Druid, Fighter, Monk,
Paladin, Ranger, Rogue, Sorcerer, Warlock, Wizard) across levels 1 to 20. These classes differ
wildly: Pact Magic recovers on a short rest while other casters recover on a long rest; Rage is a
toggle; Ki and Sorcery Points are point pools; Sneak Attack is a once-per-*turn* rider; Divine
Smite is an on-hit slot expenditure; Channel Divinity and Bardic Inspiration have their own caps
and recharges. Modeling each class in code (`if (classId.equals("Monk")) ...`) would be a branch
jungle, untestable in general, and would make "support all 12" a 12-feature backlog instead of
content.

We also must respect content licensing: SRD content is freely redistributable; PHB-specific
content is the owner's private property and must not be committed to a public repo.

## Decision

Model **classes, subclasses, features, spells, and resources as declarative data records**
(authored as JSON, deserialized into immutable Java `record`s, and seeded into Postgres as JPA
entities) interpreted by a single **generic engine**. The engine contains *only*: the
action-economy budget tracker, the constraint-rule evaluator, the generic `ResourcePool` ledger,
the on-hit rider/trigger system, the damage-expression composer, and the board assembler.
**A class is a data record. Adding a 13th class or a new subclass is a data edit, no engine code
changes, and there are no per-class branches anywhere.**

Every record carries `source` (a Java `enum`: `SRD | PHB | HOMEBREW`). **SRD-tagged data is
shippable** (committed to the public repo as JSON seed files). **PHB-tagged data is private**
(loaded from a git-ignored local file, never committed).

### Core records (Java types; see SPEC section 6 for full shapes)
- **`ResourcePool`**: a generic `record` with `recharge` (an `enum`: `LONG | SHORT | ENCOUNTER |
  PER_TURN | PER_ROUND | DAILY_N | TOGGLE`), `rechargeAmount`, and `convertibleTo`. One type
  expresses Rage, Ki, slots, Channel Divinity, Bardic Inspiration, Sorcery Points, Lay on Hands,
  Wild Shape, Arcane Recovery.
- **`Feature` / `Option`**: a `record` for anything doable on a turn: `activation` (an `enum`
  budget), `cost` (pool draws), `usageLimit` (per `TURN | ROUND | REST`), `requires`
  (a list of `Predicate`s, a `sealed interface`), `grants` (a list of `Effect`s, a `sealed
  interface` of `DamageEffect | HealEffect | ConditionEffect | MovementEffect`),
  `concentration`, `tags`, `source`.
- **`Spell`**: a `Feature`-composing `record` with `level`, `castingTime`, `concentration`,
  `slotScaling`.
- **`ClassDefinition`**: pure data `record`: `hitDie`, `spellcasting` (an `enum`:
  `FULL | HALF | PACT | NONE`), `pools`, `featuresByLevel`, `subclasses`.
- **Level scaling as data**: slot tables, Rage count, Ki = level, Bardic die size expressed as
  level-to-value tables / formula strings the interpreter evaluates.

The use of `record`s (immutable value objects), `enum`s (the fixed budget/recharge/source sets),
and `sealed interface`s (the bounded predicate and effect vocabularies) is what makes "classes as
data" both ergonomic and compiler-checked in Java: an unhandled effect or predicate kind is a
compile error, and the data shapes are validated on deserialization rather than trusted.

## Rationale

- **"Support all 12 classes" becomes content, not code.** The hard part, the cross-class
  action-economy constraints and recharge semantics, is authored *once* generically and proven by
  tests that drive multiple classes through the *same* code paths (SPEC section 8.2). The
  architecture, not brute force, is what makes "support all 12" tractable.
- **Auditability.** Every option, cost, and number traces to a data record + a named rule. No
  magic numbers, no opaque per-class logic, matching the transparency the evaluator prizes.
- **Maintainability.** New SRD/PHB content lands without touching tested engine code; a class bug
  is a data fix or a generic-rule fix, never a special case.
- **Licensing is enforced by the model.** The `source` enum makes the SRD/PHB boundary explicit
  in the data and mechanically enforceable (the public seed contains only `SRD`).

## Data sourcing

- **SRD 5.1** (classes, features, spells) is seeded from the open
  [D&D 5e SRD API](https://www.dnd5eapi.co) and [Open5e](https://api.open5e.com). SRD 5.1 is
  released under **OGL 1.0a** *and* **CC-BY-4.0**, so SRD-tagged data is redistributable with
  attribution and ships in the repo (as JSON seed files loaded into Postgres at seed time).
- **SRD subclass set (one per class, shipped).** SRD 5.1 includes exactly one subclass per base
  class, and these are the ones we ship: Barbarian to Path of the Berserker, Bard to College of
  Lore, Cleric to Life Domain, Druid to Circle of the Land, Fighter to Champion, Monk to Way of
  the Open Hand, Paladin to Oath of Devotion, Ranger to Hunter, Rogue to Thief, Sorcerer to
  Draconic Bloodline, Warlock to the Fiend (patron), Wizard to School of Evocation. Any other
  subclass is non-SRD and loads from private PHB data.
- **All resource pools listed in SPEC section 4.1 are SRD 5.1 content.** Rage, Ki, spell slots,
  Pact Magic slots, Channel Divinity, Bardic Inspiration, Sorcery Points (Font of Magic), Lay on
  Hands, Wild Shape, Arcane Recovery, and Sneak Attack all appear by name and mechanics in SRD
  5.1, so the shippable engine data does not depend on any non-SRD source.
- **PHB-specific** content (non-SRD subclasses, spells, feats) is the **owner's private,
  locally-loaded** data, git-ignored, never redistributed.
- The APIs provide *descriptive text*, not executable rules; the **action-economy constraints**
  and **recharge semantics** are hand-authored engine data. That hand-authored rule data is the
  real engineering value; the APIs only seed scaffolding.

## Alternatives considered

- **One class = one Java class (or subtype) with per-class logic.** Rejected: per-class branches,
  poor reuse, "all 12" becomes a 12-item code backlog, and shared rules (bonus-action-spell,
  concentration) get duplicated and drift. Untestable as a general claim.
- **A full rules DSL / scripting language.** Rejected as over-engineering: a *bounded* data
  vocabulary (fixed budgets as an enum, a fixed set of predicate and effect kinds as sealed
  interfaces) is enough for the 12 classes; anything inexpressible in that vocabulary is out of
  scope rather than a new language feature.
- **Ship everything (including PHB) for convenience.** Rejected: violates licensing. The `source`
  split keeps the public repo clean and legal while remaining fully functional on SRD alone.

## Consequences

- (+) Adding a class/subclass/homebrew is a data edit; the engine is small and stays small.
- (+) Generic rules are authored and tested once; multiple classes exercise the same paths.
- (+) Auditable, maintainable, and licensing-correct by construction.
- (+) The Java type system (records, enums, sealed interfaces) makes the data vocabulary
  compiler-checked and validated on deserialization, not trusted at runtime.
- (-) The data vocabulary must be carefully designed up front; an under-expressive schema forces
  a (deliberately bounded) extension rather than a code hack. Accepted and bounded by scope.
- (-) Some genuinely exotic rule interactions may not fit the vocabulary; those are explicitly out
  of scope and fail loudly rather than becoming hidden special cases.
