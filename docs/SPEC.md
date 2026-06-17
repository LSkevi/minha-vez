# Minha Vez, Technical Specification

> A player's turn assistant for tabletop RPGs. On your turn, it shows you, digested, exactly
> what you can do, what it costs, and what it does.

Status: Draft v1 (foundational). Author: Lucas Stankevicius.
This document is written **before** the code. It is the contract the implementation must honor.

---

## 1. Problem & Validation

### 1.1 The problem (read this first)

In a game of Dungeons & Dragons 5th edition, the slowest part of combat is not the dice,
it is the moment a player's turn starts and they freeze. A mid-level character has an
**Action**, possibly a **Bonus Action**, a **Reaction** held in reserve, **Movement**, a
spell list filtered by remaining slots, class resources (Ki, Rage, Sorcery Points, Channel
Divinity), and on-hit riders (Sneak Attack, Divine Smite) that interact with all of the
above. The rules that bind these together ("if you cast a spell as a bonus action you can
only cast a cantrip with your action", "Sneak Attack is once per *turn*, not per attack",
"you can concentrate on only one spell") are exactly the rules people forget.

The result is **analysis paralysis**: the player scrolls a PDF, re-reads a feature, asks the
table "wait, can I do both?", and a 6-second turn takes four minutes. Multiply by four
players and combat crawls.

**Minha Vez answers one question well:** *"It's my turn, what can I actually do right now,
and what does each option cost and deal?"*

### 1.2 Why this is worth building (the hypothesis)

- **Pain is real and recurring.** It happens every combat round, for every group, forever.
  This is the definition of a tool worth making: high-frequency, low-joy friction.
- **Existing tools don't solve *this*.** D&D Beyond is a full character manager and rules
  encyclopedia; it shows you *everything* and leaves the turn-time synthesis to you. Paper
  character sheets show even less. Nobody ships a focused "here are your **legal** moves this
  turn, costed and pre-computed" view.
- **Hypothesis:** *A player given a pre-filtered, costed list of legal options will decide
  faster and make fewer illegal or forgotten plays than a player reading a static sheet.*
- **Success metric (qualitative v1):** a player using Minha Vez can answer "what are all my
  options this turn?" in one screen, with correct resource math, without consulting an
  external rulebook. The validation gate for v1 is: the engine, given a hand-built level-5
  Rogue, Paladin, or Sorcerer state, enumerates the correct legal option set and damage,
  verified by tests that encode the rulebook.

### 1.3 Why free, and why simpler

D&D Beyond monetizes by selling you the books. Minha Vez is a **turn assistant**, not a store:
it consumes the freely-licensed SRD for shippable content and lets the *owner of the physical
book* load their own private data. Being free and narrow is the product, not a limitation.

---

## 2. Target Users

- **Primary:** the D&D 5e *player* (not the DM) at the table or on voice chat, who knows their
  character but not every rule interaction, and wants to take their turn quickly and correctly.
- **Secondary:** the newer player who owns one character and is still learning the action
  economy. The costed option list is also a teaching tool.
- **Explicitly NOT the user (v1):** the Dungeon Master running the whole encounter, the
  homebrew designer authoring new rules through a UI, the VTT (virtual tabletop) operator who
  wants maps and tokens. These are out of scope (section 4.2).

---

## 3. Goals / Non-Goals

### 3.1 Goals
1. Let a player **build or import** one character (class, level, abilities, chosen features,
   known/prepared spells, current resources).
2. On demand, render a **turn board**: every legal option grouped by action-economy budget
   (Action, Bonus Action, Reaction, Movement, Free), each with its **resource cost** and
   **pre-computed effect** (damage dice + modifiers + applicable riders).
3. Filter spells by **remaining slots** and surface **concentration conflicts**.
4. Track and spend **limited-use resources** with correct **recharge** on rest events.
5. Be **data-driven**: all 12 classes exist as declarative data over one generic engine.
6. Be **auditable**: every number the UI shows is explainable from the data + rules, no magic.

### 3.2 Non-Goals (v1)
1. No real-time multiplayer, shared session state, or websockets (see ADR-0002).
2. No DM tooling, encounter builder, monster stat blocks, or initiative tracker for the table.
3. No maps, tokens, or grid/positioning logic (range and line-of-sight is summarized as text).
4. No automatic dice *rolling*. Minha Vez computes the **expression** and the **average**;
   the player rolls their own dice (it is a turn assistant, not a dice bot).
5. No account-level social features, sharing, or marketplace.
6. No non-5e rule systems implemented (the *abstraction seam* exists, see ADR-0003, but
   Call of Cthulhu and Tormenta are documented future, not v1 features).

---

## 4. v1 Scope

### 4.1 In scope
- **System:** D&D 5e (SRD 5.1 mechanics) only.
- **All 12 base classes**: Barbarian, Bard, Cleric, Druid, Fighter, Monk, Paladin, Ranger,
  Rogue, Sorcerer, Warlock, Wizard, supported through the **data-driven rules engine**
  (ADR-0004). "All classes" is **content**, not code: a class is a data record interpreted by
  the generic engine. Subclasses: the one SRD subclass per class ships (the specific SRD 5.1
  set is named in ADR-0004); others load from the user's private PHB data.
- **Levels 1 to 20** expressed as level-to-value tables in data (slot tables, Rage count,
  Ki = level, Bardic die size, etc.).
- **Action economy**: Action, Bonus Action, Reaction (1/round), Movement, Free interaction,
  with the cross-budget constraint rules enforced generically.
- **Spellcasting** for full, half, pact, and none casters, including Pact Magic's short-rest
  slot recovery and the bonus-action-spell to cantrip-only-action rule.
- **Resources**: a generic `ResourcePool` covering Rage, Ki, spell slots, Channel Divinity,
  Bardic Inspiration, Sorcery Points, Lay on Hands, Wild Shape, Arcane Recovery, with all
  recharge classes (long, short, encounter, per-turn, per-round, X-per-day, toggle) and
  resource conversion (Sorcery Points to and from slots).
- **On-hit riders**: Sneak Attack (1/turn), Divine Smite (spend a slot on a melee hit),
  Hunter's Mark and Rage bonus damage, modeled as triggered effects decoupled from the action
  economy.
- **Damage computation**: dice + ability/proficiency modifiers + active riders, returned as a
  human-readable expression and an average value.

### 4.2 Out of scope (deliberately), see also section 3.2
- Real-time anything (ADR-0002). Maps/positioning. DM tools. Dice rolling. Non-5e systems
  as shipped content. Social/marketplace. Full rules encyclopedia.

### 4.3 "All classes via data", what it means concretely
Adding a class, a subclass, or a 13th-class homebrew is a **data edit**: author a
`ClassDefinition` record (hit die, spellcasting type, pools, features-by-level) plus the
`Feature`/`Spell` records it references. **No `if (classId.equals("Monk"))` branches anywhere
in the engine.** This is the single most important architectural claim of the project and is
verified by tests that drive several different classes through the *same* engine code paths.

---

## 5. The Core Engine

The engine is a **pure Java module/package** (`com.minhavez.engine`) with **zero Spring or
framework imports**. It is a deterministic, side-effect-free interpreter: given a character
state and a chosen system's rule data, it returns the legal, costed, pre-computed turn options.
This is the part to read first.

In Maven terms it is its own module (`engine/`) whose `pom.xml` declares **no Spring
dependency at all** (only JUnit 5 and Mockito as test scope). The Spring Boot application module
(`backend/`) depends on the engine module, never the reverse. Java's module/package boundary
plus the dependency graph make the purity claim mechanically enforceable (section 8.3).

### 5.1 Contract: inputs to outputs

The engine's public entry point is a single method on a pure interface:

```java
public interface TurnEngine {
    TurnBoard buildTurnBoard(TurnContext context);
}
```

**Input**, an immutable `TurnContext` (a Java `record`):
```java
record TurnContext(
    CharacterState character,     // class(es), level, abilities, proficiency
    ResourceLedger resources,     // current/max for every pool
    PreparedSpells spellbook,     // known/prepared spell ids + remaining slots
    ActionBudget budget,          // what is left this turn (action, bonus, reaction, movement, free)
    List<ActiveEffect> effects,   // rage on?, concentrating on?, conditions
    RuleSystemId ruleSystem       // "dnd5e" (abstraction seam, ADR-0003)
) {}
```

**Output**, an immutable `TurnBoard` (a Java `record`):
```java
record TurnBoard(
    Map<ActionType, List<ActionOption>> groups,  // action, bonusAction, reaction, free
    MovementSummary movement,
    List<RuleNote> notes          // e.g. "Bonus-action spell cast, action limited to cantrip"
) {}

record ActionOption(
    String id, String name, Source source,
    List<ResourceCost> cost,      // resources this would spend: (poolId, amount)
    EffectSummary effect,         // damage expression + average, heal, condition, movement
    boolean concentration,
    boolean legal,                // false options are shown greyed with `reason`
    String reason                 // why it's illegal right now (auditable), null when legal
) {}
```

Everything the UI renders is in `TurnBoard`. The frontend is a **render-only** projection of
this structure (deserialized into a matching TypeScript type), and it contains no rules logic.

### 5.2 The hard parts (enumerated, because these are the spec)

1. **Action-economy state machine.** Track per-turn budgets (Action 1, Bonus 1, Free
   interaction 1), per-round Reaction (resets at the *start* of your turn, can be spent on
   others' turns), and splittable Movement. The cross-budget constraints are the hard rules:
   - *Bonus-action-spell rule:* casting a spell as a Bonus Action restricts the Action's spell
     to a **cantrip** (and symmetrically). Implemented as a rule keyed on
     `tags:["spell"]` + casting time, **not** per class.
   - *Two-weapon fighting:* the bonus attack requires having taken the Attack action with a
     light melee weapon (or a feat override).
   - *Budget-granting effects:* some features mutate the budget mid-turn rather than spend it,
     e.g. Fighter's Action Surge grants an additional Action. The budget machine must model an
     effect that *adds* to a budget, not only effects that draw it down; this is a data-driven
     budget mutation, not a per-class branch.
   - *Readied action:* consumes the Reaction when its trigger fires. (Whether a readied spell
     holds concentration from cast until the trigger is a subtle RAW interaction, see section
     5.2.1, documented future, not a v1-tested behavior.)

2. **Spell-slot availability.** Filter castable spells by remaining slots per level, honoring
   upcasting (a 3rd-level slot can cast a 1st-level spell), Pact Magic (all slots one level,
   short-rest recovery), and prepared-vs-known caster differences. Cantrips never consume slots.

3. **Concentration conflicts.** At most one concentration spell active. The engine must:
   (a) mark concentration options, (b) annotate that starting a new one **ends** the current,
   (c) expose the CON-save check on a damage event with **DC = max(10, floor(damage / 2))**, and
   (d) end concentration on incapacitation. This is a stateful, cross-option interaction.

4. **Limited-use resources.** The generic `ResourcePool` ledger: enforce `current <= max`,
   apply `cost`, refill on the correct `recharge` event, and honor `usageLimit`
   (Sneak Attack = 1/turn is a *usage limit*, not a pool). Resource **conversion**
   (Sorcery Points to and from slots, Arcane Recovery) is a guarded transform.

5. **Damage expressions.** Compose base weapon/spell dice + ability modifier + proficiency
   (where relevant) + active riders (Rage bonus, Sneak Attack dice, Divine Smite slot dice)
   into a single expression like `1d8 + 4 + 3d6` with a computed average. Riders attach only
   when their `requires` predicate holds (e.g. Sneak Attack needs advantage or an adjacent ally;
   Divine Smite needs a melee hit + a spent slot). Riders are **triggered**, decoupled from the
   action economy.

6. **Conditions & active effects.** Conditions (e.g. *prone*, *poisoned*, *raging*) and active
   effects modify which options are legal and what damage applies. Modeled as data-driven
   modifiers consulted by the predicate evaluator, not hardcoded.

### 5.2.1 Documented future (not v1-tested)
- **Readied-spell concentration.** Per RAW, a readied spell is cast immediately and held with
  concentration until its trigger fires (or it is lost). This is a real but subtle interaction;
  v1 does not claim or test it. It is listed here so the boundary is explicit. It is documented
  future, not an implemented behavior, and will get a backing test before it is claimed.

### 5.3 Determinism & purity (non-negotiable)
- No I/O, no clock, no RNG, no Spring, no DB in the engine. Same input gives the same output,
  always.
- All state transitions return **new** immutable objects (Java `record`s, no setters, no
  mutation; matches coding-style.md).
- This is what makes the engine exhaustively testable (section 8) and portable to other rule
  systems.

---

## 6. Domain Model (in Java terms)

The engine speaks these entities as plain Java types (`record`s, `sealed interface`s, and
`enum`s). The persistence layer (Spring Data JPA) mirrors them as `@Entity` classes but never
leaks JPA types into the engine. Mapping between JPA entities and engine records happens in the
service layer (section 7).

### 6.1 `RuleSystem` (abstraction, ADR-0003)
A Java **interface** the generic engine programs against. A `RuleSystem` bundles: the
action-economy definition, the resource recharge semantics, the predicate vocabulary, and the
damage model. `Dnd5eRuleSystem` is the only concrete implementation in v1. Call of Cthulhu
(d100) and Tormenta are documented future implementations of the same interface.

```java
public interface RuleSystem {
    RuleSystemId id();
    ActionEconomy actionEconomy();
    RechargeSemantics rechargeSemantics();
    PredicateVocabulary predicates();
    DamageModel damageModel();
}
```

### 6.2 `CharacterState`
Immutable `record`: identity, `ruleSystem`, class(es) + level(s), ability scores, proficiency
bonus, chosen subclass, derived speed, and references to known/prepared `Spell`s and owned
`Feature`s. Multiclassing is modeled as a `List<ClassLevel>` of (classId, level) pairs.

### 6.3 `ClassFeature` / `Feature` (Option)
A declarative `record` of anything a player can *do*: `activation` (an `enum` budget:
ACTION, BONUS_ACTION, REACTION, FREE, ON_HIT, PASSIVE, MOVEMENT), `cost` (pool draws),
`usageLimit` (per TURN, ROUND, REST), `requires` (a list of predicates), `grants` (effects:
damage/heal/condition/movement), `concentration`, `tags`, and `source` (SRD, PHB, HOMEBREW).

### 6.4 `Spell` (a `Feature` subtype)
Modeled as a `record` that composes a `Feature` plus spell-specific fields: `level`,
`castingTime` (ACTION, BONUS_ACTION, REACTION, RITUAL, MINUTES), `concentration`, `school`,
`slotScaling` (upcast behavior), `components`, `source`. Cantrips are level 0, no slot cost.

### 6.5 `Resource` (`ResourcePool`)
A single generic `record`: `name`, `max` (formula by level), `current`, `recharge`
(an `enum`: LONG, SHORT, ENCOUNTER, PER_TURN, PER_ROUND, DAILY_N, TOGGLE), `rechargeAmount`
(FULL or formula), `convertibleTo` (`List<Conversion>` of targetPool + ratio). One generic type
covers Rage, Ki, Slots, Channel Divinity, Bardic, Sorcery Points, Lay on Hands, Wild Shape.

### 6.6 `ActionOption`
The engine's output unit (see section 5.1): a costed, pre-computed, legality-annotated thing the
player can choose this turn. A plain `record`.

### 6.7 Why Java's type system fits this domain
- **`record`s** give immutable value objects with structural equality for free, which is exactly
  what an immutable, deterministic engine wants (no defensive copying ceremony, trivial test
  assertions).
- **`sealed interface` + `record` (algebraic data types)** model the bounded vocabularies
  precisely: an `Effect` is a sealed hierarchy of `DamageEffect | HealEffect | ConditionEffect |
  MovementEffect`, and a `Predicate` is a sealed set of testable conditions. The compiler then
  forces exhaustive `switch` handling, so an unhandled effect kind is a compile error, not a
  runtime surprise.
- **`enum`s** pin down the fixed sets (action budgets, recharge classes, sources), so an invalid
  budget is unrepresentable rather than a string typo.
- **Interfaces + polymorphism** give the `RuleSystem` seam (ADR-0003) at zero framework cost: the
  generic engine depends on the interface, the 5e strategy implements it.

---

## 7. Architecture

Three layers, strict dependency direction (everything points *inward* toward the pure core):

```
+-------------------------------------------------------------+
| React + TypeScript frontend (render-only TurnBoard)         |  presentation
|   character builder, turn board, resource tracker           |
+--------------------------+----------------------------------+
                           |  JSON over REST (OpenAPI via springdoc)
+--------------------------+----------------------------------+
| Spring Boot  (thin @RestControllers, @Services, JPA)        |  adapters
|   service layer: load state -> call engine -> persist deltas |
|   Spring Data JPA + PostgreSQL: characters, features, ledger |
+--------------------------+----------------------------------+
                           |  plain Java calls (records in, records out)
+--------------------------+----------------------------------+
| com.minhavez.engine  (PURE Java module, ZERO Spring import) |  domain core
|   action-economy, constraint rules, resource ledger,        |
|   damage model, RuleSystem interpreter, data loaders        |
+-------------------------------------------------------------+
```

### 7.1 Layer rules
- **Core (`engine/` module, package `com.minhavez.engine`)**: pure, buildable and testable
  standalone, no Spring/JPA/HTTP. Its Maven `pom.xml` has no Spring dependency, so the boundary
  is enforced by the dependency graph. A CI gate (section 8.3) additionally fails the build if a
  Spring/Jakarta import appears anywhere in the engine package.
- **Spring Boot layer (`backend/` module)**: thin. `@RestController`s validate input (Bean
  Validation / `jakarta.validation`), call an `@Service` that maps JPA entities to engine
  records, invokes the engine, and persists the resulting deltas. No rules logic in controllers
  or services beyond mapping and orchestration.
- **React + TypeScript**: render-only; it draws `TurnBoard` and posts user choices back. No rules
  logic. TypeScript types mirror the engine records and are kept honest against the OpenAPI schema.

### 7.2 Data flow (a turn)
1. Frontend requests the turn board for character `X` (`GET /api/characters/{id}/turn-board`).
2. The controller delegates to a service that loads `CharacterState` + `ResourceLedger` from
   Postgres (via JPA repositories), maps the entities to engine records, builds a `TurnContext`,
   and calls `turnEngine.buildTurnBoard(context)`.
3. The engine returns an immutable `TurnBoard`; the controller serializes it to JSON (Jackson);
   React draws it.
4. Player picks an option, `POST /api/characters/{id}/choices`. The service asks the engine to
   validate and apply, the engine returns a new ledger, the service persists the delta within a
   `@Transactional` boundary. (Synchronous request/response, no realtime, ADR-0002.)

### 7.3 Data sourcing (SRD + PHB), see ADR-0004
- **SRD 5.1** content (classes, features, spells) is seeded from the open
  [D&D 5e SRD API](https://www.dnd5eapi.co) and [Open5e](https://api.open5e.com). SRD is
  released under **OGL 1.0a** *and* **CC-BY-4.0**, so SRD-tagged data is shippable in the repo
  (as JSON seed files loaded by Flyway-managed seed migrations or a seeding command).
- **PHB-specific** content (non-SRD subclasses/spells/feats) is the **owner's private data**:
  it loads from a local, git-ignored file and is **never committed** to the public repo. Every
  record carries `source: SRD | PHB | HOMEBREW` so the boundary is enforced in data.
- The APIs give *descriptive text*, not executable rules; the cross-class **action-economy
  constraints** and **recharge semantics** are hand-authored as engine data (the real IP here).

---

## 8. Quality Plan

### 8.1 TDD strategy
The engine is built **test-first** with **JUnit 5** (and **Mockito** where a collaborator must
be stubbed, though the pure engine rarely needs it). Each rule is encoded as a failing test that
quotes the rulebook, then the minimal generic interpreter code makes it pass, then we refactor.
Because the engine is pure and deterministic, tests are fast and need no mocks, DB, or network.
Target **>= 85% coverage on the engine module** (the business logic), measured with JaCoCo;
thinner coverage is acceptable on glue.

Test pyramid:
- **Unit (engine, JUnit 5)**: the bulk. Pure functions, parameterized (`@ParameterizedTest`)
  table-driven cases per class/level.
- **Integration (Spring Boot + Postgres)**: `@SpringBootTest` slices and repository tests run
  against a real Postgres via **Testcontainers**, exercising controllers, Bean Validation,
  serialization, and Flyway migrations (build board, spend resource, rest-and-recharge
  round-trips).
- **Frontend (Vitest + React Testing Library)**: component tests that a given `TurnBoard` JSON
  renders the right groups; the frontend has no rules to test.

### 8.2 Concrete example test cases (engine, JUnit 5)

```java
// 1. Bonus-action-spell restricts the action to a cantrip.
@Test
void bonusActionSpell_restrictsActionToCantrip() {
    var ctx = sorcererWhoCast("healing-word", BONUS_ACTION); // healing word is a bonus-action spell
    TurnBoard board = engine.buildTurnBoard(ctx);

    var actionSpells = board.groups().get(ACTION).stream()
        .filter(o -> o.source() != null && o.effect().isSpell());
    assertThat(actionSpells.filter(o -> !o.isCantrip()))
        .allMatch(o -> !o.legal()
            && o.reason().equals("bonus-action spell already cast this turn"));
    assertThat(board.notes()).anyMatch(n -> n.code() == BONUS_ACTION_SPELL_LIMIT);
}
```

1. **Bonus-action-spell restricts action to cantrip.**
   *Given* a Sorcerer who casts *Healing Word* (bonus action) this turn, *when* enumerating
   Action spells, *then* only cantrips are `legal == true`; all leveled spells are
   `legal == false` with `reason == "bonus-action spell already cast this turn"`, and a
   `RuleNote` is present.

2. **Sneak Attack is once per turn, not per attack.**
   *Given* a level-5 Rogue with advantage who takes the Attack action (two attacks via a
   feature) and both hit, *when* computing damage, *then* the `3d6` Sneak Attack rider is added
   to exactly **one** attack, and a second qualifying hit in the same turn does **not** add it
   again (`usageLimit.per == TURN` enforced).

   ```java
   @Test
   void sneakAttack_appliesOncePerTurn_notPerAttack() {
       var rogue = level5Rogue().withAdvantage(true);
       TurnBoard board = engine.buildTurnBoard(attackActionTaken(rogue, hits = 2));
       long withSneak = board.groups().get(ACTION).stream()
           .filter(o -> o.effect().expression().contains("3d6")).count();
       assertThat(withSneak).isEqualTo(1);
   }
   ```

3. **Spell list filters by remaining slots, with upcasting.**
   *Given* a Wizard with `{1st: 0, 2nd: 1, 3rd: 0}` slots remaining, *when* enumerating
   castable leveled spells, *then* a 1st-level spell is castable (upcast into the 2nd-level
   slot), a 2nd-level spell is castable, and any 3rd-level spell is `legal == false` with
   `reason == "no slot of level 3 or higher available"`.

4. **Concentration conflict ends the prior spell.**
   *Given* a Ranger concentrating on *Hunter's Mark*, *when* the board lists *Hunter's Mark*
   again on a new target (or any concentration spell), *then* that option is `legal == true` but
   carries `concentration == true` and a `RuleNote == "starting this ends concentration on
   Hunter's Mark"`.

5. **Concentration save DC on damage.**
   *Given* a concentrating Druid who takes **9** damage, *when* the engine emits the
   concentration check, *then* `dc == max(10, floor(9/2)) == 10`; *given* **23** damage,
   *then* `dc == 11`. (A `@ParameterizedTest` over (damage, expectedDc) pairs.)

   ```java
   @ParameterizedTest
   @CsvSource({"9,10", "23,11", "1,10", "20,10", "22,11"})
   void concentrationSaveDc_isMaxOf10AndHalfDamage(int damage, int expectedDc) {
       assertThat(engine.concentrationDc(damage)).isEqualTo(expectedDc);
   }
   ```

6. **Pact Magic recovers on a short rest.**
   *Given* a Warlock with 0 of 2 Pact slots remaining, *when* a **short-rest** event is
   applied, *then* both Pact slots refill to `current == max`; *and given* the same state for a
   Wizard's Arcane Recovery, *when* a long rest is applied, *then* full slots return, proving
   one generic recharge engine handles divergent recovery models from **data alone**.

7. *(stretch)* **Divine Smite stacks onto a melee hit by spending a slot.**
   *Given* a Paladin who hits in melee and chooses to spend a 2nd-level slot, *then* the damage
   expression gains `3d8` radiant and the 2nd-level slot count decrements, and Smite never
   appears as an *Action* or *Bonus Action*; it is an on-hit rider.

8. **No class-name branches in the engine (the purity-of-data claim, section 4.3).**
   A test scans the engine source for class-name string literals (`"Monk"`, `"Wizard"`, etc.)
   and fails if any appear in engine logic; *and* a single parameterized `buildTurnBoard` call,
   driven over Barbarian and Wizard data fixtures, produces correct boards through the *same*
   code path. This makes the "all classes via data" claim a named, checkable test, not prose.

9. **Action Surge grants a second Action (budget-granting effect, section 5.2).**
   *Given* a level-2 Fighter who activates Action Surge, *when* enumerating Action options after
   activation, *then* the Action budget shows **2** available Actions (the effect *added* to the
   budget) and the Action Surge use decrements its per-rest pool, proving the budget machine
   models budget-granting effects, not only budget draws.

10. **Monk Flurry of Blows is a bonus-action Ki spend gated on the Attack action.**
    *Given* a level-5 Monk with Ki who has taken the Attack action, *when* enumerating Bonus
    Action options, *then* Flurry of Blows is `legal == true` and costs `1 Ki`; *given* the same
    Monk who has **not** taken the Attack action, *then* Flurry of Blows is `legal == false` with
    a `reason`. Drives Ki (= level) + an Attack-action-gated bonus through the generic engine.

11. **Cleric Channel Divinity recharges on a short rest; prepared casting.**
    *Given* a Cleric with 0 of 1 Channel Divinity uses, *when* a **short-rest** event is applied,
    *then* the use refills to `current == max`; *and* the Cleric's castable list reflects
    **prepared** spells (prepared-vs-known), proving Barbarian/Monk/Fighter/Cleric fall out of the
    same engine rather than only the casters already exercised above.

### 8.3 CI gates (GitHub Actions, on every push/PR)
- Run the full test suite with **one command** (`mvn verify`, which runs the engine unit tests
  plus the Spring Boot integration tests against a Postgres started by Testcontainers).
- **Coverage gate**: JaCoCo fails the build under the engine threshold of **85%** (matching
  section 8.1).
- **Purity gate**: scan the engine module for `org.springframework`, `jakarta.persistence`, or
  other framework imports, and fail if found. The engine `pom.xml` not declaring Spring as a
  dependency is the first line of defense; the grep gate is the belt-and-suspenders.
- **Lint + format**: **Spotless** (with `google-java-format` or Palantir) and **Checkstyle**
  for Java; **ESLint** + **Prettier** for the frontend.
- **OpenAPI**: the springdoc-generated schema is exported and validated in CI so the contract
  cannot silently drift; the TypeScript client types are checked against it.
- Green badge in the README.

### 8.4 Process discipline
- **Granular, conventional commits** telling the build story (`test:`, `feat:`, `refactor:`,
  `docs:`, `chore:`, `ci:`). Test-before-impl pairs are visible in history.
- **Small files (< 400 lines), small methods (< 50 lines)**, immutable patterns (records),
  constructor injection (no field injection), no global state, error handling + input
  validation at every boundary (matches coding-style.md).
- Each non-trivial decision is captured as a lightweight **ADR** under `docs/adr/`.

---

## 9. Deployment ($0 / cheap, right-sized)

The product is a synchronous request/response app, so it deploys on free/low tiers with no
realtime infrastructure (ADR-0002):

| Layer | Host | Why |
|-------|------|-----|
| Frontend (React + TS) | **Vercel** | free static/SPA hosting, preview deploys per PR |
| Backend (Spring Boot) | **Fly.io** or **Railway** | small always-cheap container; one Dockerized JVM service |
| Database | **Neon** (serverless Postgres) | generous free tier; each PR preview can get an isolated DB branch so integration tests run against real Postgres |

- **One `docker-compose.yml`** runs the whole stack locally (Spring Boot app + Postgres) with
  one command; the frontend runs via `npm run dev` (or is added to compose).
- The backend ships as a single Docker image (a multi-stage build: Maven build, then a slim JRE
  runtime). The same image runs in CI and in prod.
- Zero message brokers, zero workers, zero websockets. There is nothing async to host.

---

## 10. Milestone / Commit Roadmap

Ordered, granular milestones. Each milestone is several conventional commits; the history should
read as a narrative (spec, CI, engine, data, API, UI, deploy). No "init/final" squash.

1. **`docs:` Spec & ADRs**: this `SPEC.md` + ADRs 0001 to 0004 + README skeleton.
   *(commit before code)*
2. **`chore:`/`ci:` Repo & build skeleton**: multi-module Maven layout (`engine/`, `backend/`,
   `frontend/`), parent `pom.xml`, the engine module with **no Spring dependency**, Spotless +
   Checkstyle config, `docker-compose.yml` (app + Postgres), GitHub Actions running an
   empty-but-green `mvn verify` + lint + the engine-purity import gate. (Gradle noted as a viable
   alternative in ADR-0001.)
3. **`feat:`/`test:` Engine, action-economy budgets (TDD)**: `ActionBudget` record + the
   per-turn / per-round budget tracker. Tests first: Action(1), Bonus(1), Reaction(1/round,
   resets on your turn), Free interaction(1), Movement. *(Engine tests in milestones 3 to 8 use
   hand-authored inline fixtures; the SRD seed in milestone 12 is the production data source, not
   a test dependency, so the engine tests are never blocked on seeding.)*
4. **`feat:`/`test:` Engine, ResourcePool ledger & recharge (TDD)**: generic pool record, `cost`
   application, `current <= max`, all recharge classes, conversion. (Covers example test 6.)
5. **`feat:`/`test:` Engine, spell-slot availability & upcasting (TDD)**: slot filtering,
   Pact Magic, cantrip handling. (Example test 3.)
6. **`feat:`/`test:` Engine, constraint rules (TDD)**: bonus-action-spell to cantrip, usage
   limits (Sneak Attack 1/turn), reaction-per-round. (Example tests 1, 2.)
7. **`feat:`/`test:` Engine, concentration & on-hit riders (TDD)**: single concentration slot,
   CON-save DC, Sneak Attack / Divine Smite / Rage rider composition + damage expressions.
   (Example tests 4, 5, 7.)
8. **`feat:`/`test:` Engine, `RuleSystem` seam + `buildTurnBoard` (TDD)**: the public entry
   point assembling the `TurnBoard`; `Dnd5eRuleSystem` as the only concrete `RuleSystem`
   implementation (ADR-0003).
9. **`feat:` JPA entities & Flyway migrations**: `Character`, owned `Feature`s,
   `ResourceLedger`, `SpellbookEntry` `@Entity` classes; Flyway versioned migrations for the
   schema; repositories. (Engine stays Spring/JPA-free.)
10. **`feat:`/`test:` Service layer**: JPA entity to engine record mapping; `buildBoard`,
    `applyChoice`, `applyRest` `@Service`s with `@Transactional` boundaries; integration tests
    against Postgres via Testcontainers.
11. **`feat:` REST API + OpenAPI**: `@RestController` endpoints (`/api/characters`,
    `/api/characters/{id}/turn-board`, `/api/characters/{id}/choices`,
    `/api/characters/{id}/rest`); DTOs with Bean Validation; springdoc-generated and
    CI-validated OpenAPI schema.
12. **`chore:`/`feat:` SRD data seeding**: ingestion script pulling SRD classes/features/spells
    from the 5e/Open5e APIs into shippable `source: SRD` JSON seed files loaded into Postgres;
    PHB loader reads a git-ignored private file. (ADR-0004.)
13. **`feat:` Frontend, character builder**: React + TypeScript (Vite) flow to create/import a
    character and pick features/spells; talks to the API; render-only.
14. **`feat:` Frontend, turn board**: the primary screen, render `TurnBoard` groups with
    costs, damage expressions, concentration/legality annotations; resource tracker + rest button.
15. **`feat:`/`docs:` Retention & polish**: empty/error states, input validation messaging,
    a11y pass, seeded demo character for first-run.
16. **`ci:`/`docs:` Deploy + README finalization**: Vercel + Fly/Railway + Neon wiring, deploy
    workflow, screenshots into the README, badges, "next steps".

---

## 11. Risks & Trade-offs

| Risk / trade-off | Stance |
|------------------|--------|
| **5e rules are deep; full fidelity is huge.** | Scope to SRD mechanics + the 12 base classes; depth comes as *data*, and the test suite encodes exactly the rules we claim. Unsupported edge cases fail loudly, not silently. |
| **PHB content cannot be shipped.** | By design: `source` tags separate shippable SRD from private PHB (ADR-0004). The public repo is fully functional on SRD alone. |
| **APIs give text, not executable rules.** | Accepted: the hand-authored constraint/recharge data is the actual engineering value; APIs only seed scaffolding. |
| **No realtime, is that a limitation?** | No: this is a single-player turn assistant; realtime would be tech-for-tech (ADR-0002). Documented as a deliberate non-goal. |
| **Multi-system abstraction risks premature generality.** | Mitigated: the `RuleSystem` interface has *one* implementation in v1; we pay for the abstraction only where it costs nothing (ADR-0003). |
| **Data-driven engine could become a mini rules-language.** | Bounded vocabulary (fixed budget set, fixed predicate/effect kinds as sealed types); if a rule cannot be expressed in data it is out of scope rather than a special-case branch. |
| **Damage modeling ignores the dice roll itself.** | Intentional non-goal (section 3.2): we compute expression + average; the human rolls. Keeps the engine pure and the scope honest. |
| **Spring Boot is "heavy" for a small API.** | Accepted: we use its batteries (JPA, validation, springdoc, DI) and keep all of it out of the domain core, which is plain Java (ADR-0001). |

---

## 12. What I Would Do Next (post-v1)
- Second `RuleSystem` implementation (Call of Cthulhu d100) to prove the seam on a genuinely
  different model.
- Subclass coverage breadth (more SRD-adjacent options) and feats.
- "What changed" diff between turns; undo/redo of resource spends.
- Optional shared read-only board for the DM (still no realtime, polling/refresh).
