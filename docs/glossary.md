# Glossary — every term the docs are allowed to use

**How to rate** (the human's pass): edit the checkbox on each line —
`[x]` solid (I hold this), `[~]` fuzzy (re-explain when touched),
`[?]` don't recognize it. Unrated = unreviewed. A `[~]` or `[?]` next to
a term is a standing work order: the next doc or conversation touching it
starts with a plain-words re-explanation.

**The rule this file enforces**: docs may only use terms listed here.
A new term enters by explicit adoption — proposed in conversation,
ratified by the human, then added with its one-liner. Imported theory
(anything with a literature name) is marked ⋯import and must trace to a
theorem-import receipt before a doc leans on it. Renaming an existing
concept requires retiring its old entry, never aliasing.

Sections run from oldest/most-settled to newest/most-speculative, so a
rating pass can stop at any section boundary and still be useful.

---

## 1. Core engine

- [x] **Goal** — a function `Knowledge → Cont<Knowledge, Nothing>`; success calls the continuation, failure stays silent. *(CLAUDE.md)*
- [x] **Knowledge** — the immutable solver state: substitutions + stores, one per derivation; branching is free because each branch keeps its own. Retires *Package* (the solving arc's rename: the artifact named for what it is). *(solving.md §1)*
- [x] **Cont** — the stack-safe continuation monad goals are built from. *(functional README)*
- [x] **Term / Unifiable / Reified** — structural root / solver input / solver output; `instantiate` is the only Reified→Unifiable bridge. `Term.unifiable()` is the door a structure's member goes through to enter a goal: a variable or a value is its own, a reified name refuses. *(CLAUDE.md, TermTest)*
- [x] **LVar / LVal** — logic variable / wrapped value. *(unification/)*
- [x] **LOption** — the engine's optional: a two-constructor structure, `some(term)` / `none()`, unified and reified like `LList`; absence is a term, never a null (`lval(null)` refuses). A `Unifiable<LOption<T>>` head declares an outer join; a `Unifiable<T>` head means never absent. *(absence-is-a-constructor)*
- [x] **structural contract** — what tuple, `LList`, `LTree` and `LOption` share: a kind, members, and a rebuild from members; `MiniKanren.decompose`/`mapStructure` are its two faces. A user type signs it as `Structural<R>` — `members()` as `Term`s, `withMembers(Term[])` — and its kind is its class: two signed values unify only when they are the same type, then member by member. Shipped October 2026 as a fifth branch beside the four kinds; the port's `CandidateLeg` is the receipt. *(structure-is-one-contract, StructuralTest)*
- [x] **Any** — a canonical slot name (`_.n`), pure position: what a slot looks like inside a term; alpha-normal keys, the ∀-binder marking; ontic — certified unconstrained. Retires *Hole* (the rename shipped with the Name ratification). *(unification/)*
- [x] **walk / walkAll** — resolve a term through substitutions, shallow / deep. *(unification/)*
- [x] **reify** — render an answer against canonical names; constrained stores attach their residuals. *(unification/)*
- [x] **alpha-equivalence** — equality of reified terms up to variable naming; plain `equals` on `Reified`. *(unification/)*
- [x] **Prefix** — a checked set of new bindings; mintable only by the unifier or `Prefix.binding`. *(unification/)*
- [x] **the chokepoint** — `Propagation.resolve`: the ONLY way substitutions grow in constraint-aware code; two coequal reasons — the veto (any store may fail the branch) and the wake (the only way other stores hear at all; bypass fails silently). *(constraint-kernel)*

## 2. Fibers and completion (the substrate)

- [x] **Fiber** — a computation describing its own control flow; recursion as heap data, pausable, forkable. *(functional README)*
- [x] **Frame** — one runnable unit a scheduler steps; owns its local trampoline. *(fibers/interpreter)*
- [x] **scheduler / driver** — a policy over one step interpreter deciding which frame steps next; swapping never changes the answer set (for pure programs). *(functional README)*
- [x] **Channel** — a monotone value plus the workforce producing it; growth is semilattice join, an absorbed delta refuses, growth wakes parked waiters. *(emit.md)*
- [x] **Scope** — the workforce ledger: two monotone counters (started/finished) plus parked-sleeper records; quiescence seals it. *(completion.md)*
- [x] **seal** — the computed moment no work can ever grow a channel again; completes every waiting consumer with the final value. *(completion.md)*
- [x] **group seal** — sealing a ring of mutually-waiting scopes together; the closure walk with a two-phase counter snapshot. *(group-seal.md)*
- [x] **produce / claim** — claimed production: a compare-and-swap where the first claimant's body becomes the channel's workforce; losers no-op or run an alternative. *(emit.md)*
- [x] **Emitter** — the one typed door for emission, minted by produce. *(emit.md)*
- [x] **await** — park a frame at a channel until a readiness predicate holds of the grown value; predicate must be upward-closed. *(await.md)*
- [x] **drained / exhaustion** — observing that a sub-computation finished without (or with) delivering; how failure-as-silence becomes observable. *(await.md)*
- [~] **strand refusal** — a drive out of work with a consumer still parked refuses loudly and NAMES the channel it starved at. *(completion.md)*
- [x] **"the ledger is the work"** — billing by construction: the counters are not tracking work, they are what work is. *(completion.md)*
- [x] **ambient scope** — the frame's current workforce, inherited at every fork: assigned once at claim, it reaches any helper at any depth with no passing — work bills to frames because packages branch (a package-threaded ledger would fork with the world and never agree). *(table-completion)*
- [x] **run lane** — where woken suspension bodies go: spliced AFTER the drain quiesces, so growth happens between fixpoints, never inside one. *(condition.md §8.1)*
- [x] **Worklist** — drain-to-quiescence as a fiber, so long cascades stay fairly stepped. *(functional)*
- [x] **chaos harness / RandomizedScheduler** — seeded random frame choice; order-independence becomes a testable property across seeds. *(schedulers/)*
- [x] **fairness valve / promotion** — the UNFAIR scheduler's pour: a long-running shallowest bucket merges downward at the priced threshold — part of the tuned search shape, not just a rescue; honest BFS keeps only the crash hatch (a dead level pours after 10k no-progress steps). *(UnfairBreadthFirstScheduler)*

## 3. Constraint kernel

- [x] **stores are branches as data** — the founding sentence: a constraint store is a compressed set of branches; finite compression exits by EXPANSION (enforce/labelling), infinite compression exits by EXPRESSION (reify/`Constrained`); the compression is also what the optimizer and the crossings move around. *(condition.md)*
- [x] **Constrained** — the rendered answer-with-residuals carrier: reify's output when expressed infinities ride the term. *(separate/)*
- [x] **Factor** — the execution face of a store: two triggers (delta and focused normalize) each handed the pair's theory, plus enforce and reify, answered by `Fiber<Revision>`; never holds the knowledge, may keep private MEMO state (reconstructible from the theory — droppable), may read anything, may swap only its OWN entry (factor included); carries no algebra of its own. Retires *ConstraintStore*, *Absorbable*, *Projectable* (their capabilities live on Theory) and *stated* (a statement is the door's meet plus a Met). *(constraint-kernel §3)*
- [x] **normalize(Prefix, ·)** — bindings arrived; the store's COMPLETE delta reaction (custody, own watchers walked at examination, own cascade). Retires *revise* as vocabulary. *(constraint-kernel)*
- [x] **absorb** — the wholesale door: meet an incoming THEORY into the resident store (seeding from the atoms' own empty when absent, skipping under the covering guard) + queue a Met of the arrived atoms. *(constraint-kernel §2)*
- [x] **Met** — the agenda row knowledge doors queue: (family, the atoms that ARRIVED — a statement's atom, an absorbed theory's); the focus is caller-known arithmetic, never a computed diff. Retires the *Stated* and *Absorbed* rows. *(constraint-kernel §2)*
- [x] **normalize(focus, ·)** — the focused trigger: re-establish normal form from the arrived atoms, under the ONE LAW `normalize(T, F, P) ≡ normalize(T, T.atoms(), P)` whenever the focus contains the true change — skipping only what the focus cannot have touched is licensed, doing more is always sound. Retires *normalize (store)*, the wholesale trigger. *(constraint-kernel §3)*
- [x] **Verifier** — the marker of a trial-based family: its crossed-off reading is package equality, so it presupposes a base where every value family finished reacting — honored structurally by folding marked families LAST; the trial base is `Propagation.scratch`. *(constraint-kernel §3)*
- [x] **Revision** — a store's answer: unchanged / fail / updated(own factor + consequences: inferred prefixes, runs). *(constraint-kernel)*
- [x] **custody** — a store understands only its own state; the driver combines verdicts it does not inspect. *(constraint-kernel)*
- [x] **factor** — one store's slice of the package's knowledge product; since the migration, the slice's KNOWLEDGE is its theory and the factor is its interpreter. *(constraint-kernel)*
- [x] **Theory** — a factor's knowledge as syntax: a family-homogeneous atom set in normal form (slot-mates combined, dominated atoms deleted); meet = index merge, leq = covering, split = the name cut, rename = the crossing. What crosses, what keys, what Residues carries. *(constraint-kernel §3)*
- [x] **Atom** — one constraint item, the unit theory: family (nominal `getFactorClass` + constructive `empty`), name, watched surface, rename. Capabilities declared, never assumed: Semilattice combining, Doomed, sharp leq. *(constraint-kernel §3)*
- [?] **covering order** — grade two of the leq tower (structural ⊂ covering ⊂ family-semantic): every atom of the wider theory entailed by SOME atom of the narrower; sharp as far as atom-leq overrides reach, blind to conjunctive entailment by construction. *(Theory)*
- [?] **subsumption deletion** — normalization's second phase: an atom strictly dominated by another drops (¬A beside ¬(A∧B) adds nothing); what makes covering antisymmetric on normal forms. *(Theory)*
- [x] **Doomed** — the refutation capability: a cheap own-semantics born-violated check, monotone under binding growth; read by the activation door, consumed by the doom pruning pass, absent claims nothing. *(constraints/store)*
- [x] **Constraint (pair)** — SHIPPED (#137, Aug 2026): the package's constraint entry as Constraint{Theory, Factor} — knowledge outside, behavior and memo beside it; identity is the theory ALONE (factor state = reconstructible memo, marshal never carries it); Revision returns the pair. *(constraint-kernel §3)*
- [~] **Watches** — the shared chain matcher: which items wake on which terms. *(constraints/store)*
- [x] **suspension** — a parked (terms, ripeness, body) triple owned by the DRIVER, not a store: Propagation parks it, ripens it after bindings, splices the body into the run lane. *(condition.md §8.1)*
- [x] **ripeness** — the condition under which a suspension's body may run (e.g. deep-groundness). *(projection/)*
- [x] **labelling** — enumerate remaining domain values as branches at answer time; deferred materialization's endpoint — the finite door's mechanism. *(finitedomain/)*
- [x] **enforce** — the FINITE exit: per-answer commit at the end of a branch, where compressed branching expands — FD labels, projections fail if unrun; the branch's own seal. *(ConstraintStore)*
- [x] **narrowing wake** — constraint bodies wake when domains shrink, not only on bindings. *(CLAUDE.md landmines)*
- [x] **ParkingPropagator** — the propagator toolkit's second lane: same schema as `Propagator`, answers `Fiber<Verdict>` for bodies that genuinely park; no sync method exists to misuse, and `Trial.now` refuses the kind by type. *(constraint-kernel §4)*
- [x] **two-lane doctrine** — sync is the hot default, the fiber kind exists where something genuinely parks, sync wraps in done at the composition point never the reverse, pricing stays sync; three instances: Trial.now/fiber trial, Propagator/ParkingPropagator, AnswerSource/AnswerProducer. *(constraint-kernel §4)*
- [x] **trial unification** — the trial's check, inherited from Neq: try the forbidden unification on the side and observe. *(nogoods/Trial)*

## 4. Algebra and capabilities

- [~] **Semilattice** — ONE idempotent-commutative-associative op (`combine`) and the accumulation order it induces; deliberately direction-unnamed (meet and join are the domain's readings). *(functional algebra)*
- [x] **absorbedBy** — "I contribute nothing other lacks": combine(x,y)=y; an order, but which entailment reading it carries depends on direction. *(Semilattice)*
- [x] **PartialOrder / leq** — the entailment order alone: a ⊑ b = "a knows at least as much"; the direction commitment a bare Semilattice withholds. *(functional algebra)*
- [x] **meet / join** — narrow by conjunction / widen by union; every store accumulates by meet; join is the second face, exposed as a projection when needed. *(lattice.md)*
- [x] **Domain\<L\>** — what a LatticeStore requires of a per-name value: meet, order, membership, collapse-to-point, stabilization — the admission test as a capability record. *(lattice/)*
- [x] **the key form** — `theory.split(vars)._1.rename(canonical)`: the covered half of the name cut in canonical names, structurally comparable across packages. Retires *Absorbable* and *Projectable* (arrival = the absorb door; departure = Theory's own split/rename — every resident family crosses). *(constraint-kernel §3)*
- [x] **Renaming** — one final class: a seed map `Unknown → Term` plus an optional mint-on-miss; `apply` is one walkAll under the seed. Factories: `of` (seed only, misses pass through), `minting` (fresh name per miss — the existential), `restating` (Hole-keyed targets). Callers build the seed; Residues' resolution is the main one. *(constraints/store)*
- [~] **Semiring** — (⊕ merge alternatives, ⊗ chain steps, 0, 1); distributivity is the rearrangement license — the law that makes per-arrival delivery inside a fixpoint equal final-value delivery. *(functional algebra)*
- [x] **IdempotentSemiring** — a⊕a=a: dedup is lawful, at-least-once delivery safe. *(functional algebra)*
- [x] **BoundedSemiring** — 1⊕a=1 (top absorbs) hence a\*=1: cyclic streaming terminates. *(functional algebra)*
- [x] **ClosedSemiring** — has a real Kleene star; cycles solved analytically. *(functional algebra)*
- [~] **SuperiorSemiring** — selective + superior: best-first commitment (Dijkstra's pop) is legal. *(functional algebra)*
- [~] **law kits / coverage gate** — property tests per algebra claim; the build fails if any implementor lacks a claiming law test. *(functional-laws)*

## 5. Tabling

- [x] **Table / TableEntry** — the per-solve call→entry map / one call's notebook: its answer cell and its production ledger. *(tabling/)*
- [~] **Call** — the cache key: relation identity + reified args + residues — the call's REGION, not just its pattern; keys differ ⟹ entries differ, and reuse is one-directional (wide serves narrow, never the reverse — the cache is a function of the region the master ran from). *(solving/)*
- [x] **anonymous master** — the body runs as the entry's workforce, belonging to no caller; selected by the produce CAS. *(table-completion)*
- [x] **reader / consumer** — a caller reading the cell by cursor; parks at the channel when caught up. *(tabling/)*
- [x] **answer cell** — the entry's channel value: one JoinMap from answer terms to ring values. *(condition.md §5)*
- [x] **JoinMap** — the cell carrier: `order` (terms, append-only), `members` (⊕-folds), `log` (arrivals that ascended). *(condition.md §5)*
- [x] **ascent log** — the delta journal: every arrival that moved a value, one event kind; inside readers cursor it as fixpoint fuel — the per-key diff computed once at the writer, whose position doubles as the delivery ledger (what let the delivered-set die). *(condition.md §5)*
- [x] **strict ascent** — append folds by ⊕ and grows only if the value moved; no move = no wake = the termination signal. *(JoinMap)*
- [x] **completion detection** — Dijkstra–Scholten over the scope counters + sleeper edges; a caller can never seal ahead of a call it depends on. *(table-completion)*
- [x] **subsumptive reuse** — a sealed (or open) wider entry serves narrower calls through consume's unification filter; sound by the subset property. *(tabled-constraints §5.4)*
- [~] **keyed widening / Barrier** — the call pattern is the table key, so no optimizer may move binders across it: a binder pushed in narrows what the body derives while the key still claims the wide region — Q8's narrow-serves-wide poison, manufactured by the optimizer. *(optimizer)*
- [x] **∞→exact transition** — an incomplete entry prices MAX; a completed one prices its exact count. *(Tabling.tabledOrder)*
- [x] **InBody / inside vs outside reader** — inside a tabled body = fixpoint fuel, streams every ascent; outside = receives only final facts. *(condition.md §6)*
- [x] **finality** — the delivery theorem: a value at ⊕'s top (1⊕a=1) is final on arrival and streams; anything below waits for the seal. Tabling runs this one way, so the modes need no names: retires *streaming* (as a mode), *TablingMode*, *Streaming (plain / weighted)*, *Closed / star tabling* (the closed mode is removed; `shelved/star-tabling.md` is its record) and *fold schedule* (one schedule is left). *(condition.md §6, closed-mode-removal note)*
- [x] **existential witness** — a body-local variable riding an answer's residues whole; minted fresh per consumption. *(tabled-constraints §6)*
- [x] **master-from-key** — the body runs from the key's region (caller stores stripped, key residues restated), so the cache holds exactly what the key names. *(tabled-constraints §5.3)*
- [x] **replay = rename ∘ absorb** — a cached answer is ∀-quantified over its holes; every consumption instantiates a fresh copy; alias-replay was the variable-capture bug. *(tabled-constraints §5.1)*

## 6. The constraint ring (the July–August unification)

- [~] **Residues** — ONE region of constraint knowledge: per-store THEORIES conjoined; the ⊗-monoid (meet, TRUE); leq = containment (theory covering, pointwise), narrower entails wider. *(condition.md §3)*
- [x] **about / all / restate** — Residues' three doors, each speaking pairs of (reified image, factors): `about(world, anchor)` extracts the knowledge touching the anchor, `all(world, anchor)` extracts the whole normalized delta (existential witnesses included), `restate(image, factors, anchor)` re-states an extraction into a consumer world under one shared minting Renaming — the existential's scope. *(tabling/Residues)*
- [x] **conjunct** — one Residues value inside a Condition; one derivation's region. *(condition.md)*
- [x] **Condition** — a term's proven space: pieces of (region, value) in one normal form — a narrower piece carries its own value ⊕ every wider piece's, and drops when the wider pieces already give it; ⊕ = piece union, ⊗ = cross-meet with the values multiplied, 1 = TRUE at the best value (ground), bounded. Over presence alone the normal form is absorption. Retires *WeightedCondition\<W\>*. *(condition.md §4)*
- [x] **piece** — one (region, value) pair inside a Condition — one derivation's region with the Measures it holds at. *(condition.md §4)*
- [x] **absorption normal form** — a ∨ (a∧b) = a: dominated conjuncts drop, dominating newcomers evict; subsumption dedup IS this law. *(condition.md §4)*
- [x] **the crossings** — project (call side) / normalize (answer side) / restate (imposition under a renaming): how a conjunct enters and leaves packages; owned by Residues. *(condition.md §3)*
- [x] **the healed seam** — a ground arrival absorbs every conditional version of its term (1 ⊕ C = 1). *(condition.md §7)*
- [x] **homes / crossings / admissions** — the orientation: one object (a region), several homes, lossless moves between them, a growing guest list of factor kinds. *(condition.md §0)*
- [x] **c-tables / PosBool** ⋯import — the literature name for conditional answers and their boolean-condition semiring. *(condition.md §2)*
- [?] **two-level laws** — monoid laws on Residues, ring laws on Condition on top; a raw conjunct cannot carry ⊕. *(condition.md §4)*

## 7. Weights

- [x] **factor(w)** — a measure's goal: multiply a weight into the derivation's running value for that measure; inert when the query computes no value for it. Retires *factor(ring, w)*. *(solving/Measure)*
- [x] **measure / Measures** — a measure is the named key of one value a query computes, with its bounded ring; Measures is the bundle of one value per measure riding the package, combining itself measure by measure; asked for by `Query.weighted`, read by `Row.value`. Retires *SemiringStore* and *solveBounded / solveClosed*. *(solving/Measure, solving/Measures)*
- [x] **proofs vs answers fork** — non-idempotent folds (count, sum) mean two different numbers: over derivations (rings) or over the deduped answer set (boundary folds); idempotent folds don't care. *(condition.md §8.7)*
- [x] **boundary idiom / solve→fold→seed** — aggregate over a FINISHED solve's stream in the host language, seed the next solve with the result as a fact table; strata as explicit solves. *(condition.md §8.7)*
- [x] **GROUP BY is table keys** — a weighted tabled call keyed on the group vars IS the grouped fold. *(condition.md §8.7)*

## 8. Research vocabulary (condition.md §8, nogood-store, domain-layer — the newest layer)

- [x] **two evaluators / eager and lazy rail** — the kernel evaluates conditions by propagation (prunes now); the weight path carries them inertly (collects, pays at finality); one ring, two residences. *(condition.md §8.3)*
- [~] **imposition spectrum** — fork ⟷ resident data (disjunctive store) ⟷ carried value: three homes for a constraint, chosen by price. *(condition.md §8.3)*
- [x] **plan space** — the imposition choice belongs to the optimizer: licensed by confluence + the two-evaluators identity, guarded by ∞→exact and zombie labelling. *(condition.md §8.3)*
- [~] **toll gate** — a lifted goal crosses the tabling barrier as DATA through the crossings (into the key or caller-private); filters migrate cleanly, binders widen keys soundly-but-priced. *(condition.md §8.3)*
- [~] **the Projectable equivalence** — resident-in-a-store and riding-as-a-value are one object: the crossings are lossless conversion operators (no retraction; relocate the imposition point instead). *(condition.md §8.3)*
- [x] **nogood** ⋯import — the record: "NOT all these literals simultaneously" (CP-SAT: Stallman & Sussman's dependency-directed record, generalized); Neq's record shape, store-wide. Retires *note / escape / four moves*. *(nogood-store §1)*
- [x] **Posting (resolve | activate | absorb)** — knowledge injection as a Goal, constructed only by Propagation's doors: apply imposes through the chokepoint, order exactly 1 (a count — refutation never prices; the verdict has its own seat), closed under ∧. A Goal can do anything to a Knowledge; a Posting only posts. Retires *Statement* and *Literal* as type names; "literal" survives as the role word. *(nogood-store §2, constraint-kernel §2)*
- [x] **NogoodConstraints** — the store: nogoods held conjunctively, union meet, normalize = re-verification against the settled state. Retires *NoteStore\<V\>* (the cargo-typed kernel this design superseded); *polarity* retired with it — the store is negative-only, composition replaces polarity mixing. *(nogood-store §§1,6)*
- [x] **scratch-copy check (excursion)** — impose a nogood's literals sequentially on a scratch package and read each three ways: fails = refuted/discard, unchanged = entailed/crossed off, new knowledge = still owed. *(nogood-store §§1,3)*
- [~] **agreement move (lift)** — what ALL surviving alternatives agree on holds now; needs an opt-in join; hull joins sound; the deduction forking can never make. The disjunction store's future lift (union-entailment's dual). *(nogood-store §6)*
- [x] **Name** — the one identity type (ratified Aug 2026, retiring the *Unknown* placeholder): an identity that stands for a value without being one; `LVar` is a name in state position (epistemic, undetermined), `Hole`/*Any* a name in answer position (ontic — certified unconstrained, denotes every value). *(unknown-name-type note)*
- [~] **unit propagation** ⋯import — a disjunction with every alternative refuted but one imposes that one: choice decided by elimination, cascading through revise; zero survivors fails the branch (DPLL's core rule, 1962; two watched literals its efficient form, Chaff 2001). *(disjunction-store-pays-in-products note)*
- [~] **co-store** — the negative-box configuration (Neq generalized: forbid boxes instead of points); filled by NogoodConstraints composition per the human's stipulation — no negative sibling store gets built. *(nogood-store / lattice-store §4)*
- [~] **Neq = ¬Condition** — a record set is a negated DNF (records are clauses); FD+Neq are the finite–cofinite complement-closed pair. *(condition.md §8.5)*
- [~] **constructive negation** ⋯import — negation computed as the complement of a SEALED answer region, delivered as constraints; "negation is the ultimate outside reader". *(condition.md §8.5)*
- [x] **complement** — everything a region leaves out: "A minus B" is A met with the complement of B. The finite-domain store subtracts on its own (`Domain.difference`); in general a region's complement is written as a nogood record over it. Declared per atom family, never assumed. *(one-cell-two-readers note; lattice-three-way note)*
- [~] **clause learning / tabling the failures** ⋯import — a learned nogood is "⊥ GIVEN R"; ¬R is a co-store clause; nogoods are born at 1 and stream; the fair scheduler prunes the frontier instead of backjumping. *(condition.md §8.6)*
- [x] **annotation seam** — PARKED: explanations, source attribution and provenance as one ring threaded through the kernel's meets; three customers, first payer builds it. *(condition.md §8.6)*
- [x] **suspensions cross as schemas** — RULED (Aug 2026): suspensions never become store or theory citizens (agenda-fixpoint safety); what crosses is a named positional description — (name, watched actuals), predicate and body excluded — re-parking through the driver's own door in the consumer's scope. Retires *suspensions as factors*. *(suspensions-cross-as-schemas note, #136)*
- [x] **(actuals, template)** — the assembler's call-value = the suspension transcription: arguments as terms + a body-maker whose closure is excluded from identity. *(assembler / §8.1)*
- [~] **two rings, one value shape** — "what I've PROVEN" (bounded answer ring) vs "what to RUN" (closed program ring; star = defineRecursive = minting the name); solve-to-seal connects them. *(condition.md §8.1)*
- [~] **equivalence inflation** — the named failure mode: "can model" silently becoming "is". *(method.md)*
- [~] **theorem import receipt** — hypotheses, enforcement points, evidence, and the NOT-PURCHASED list recorded before a named result is leaned on. *(method.md)*
- [~] **evidence types** — derive / falsify / expose / measure / demonstrate: match the verb to the evidence held; never silently promote. *(method.md)*
- [~] **mid-solve pin** — a runtime invariant checked once per event at the boundary that owns it, refusing loudly with names (the canary family). *(nogood-store §§2,5)*

## 9. Data boundary (domain-layer)

- [x] **AnswerSource** — the sync read seam: `answers(Call) → (Reified, Condition)*` inline, plus sync `estimate`/`id`; population: Database, SqlFetch, CachingAnswerSource. Retires *FactSource*. *(table-as-the-source)*
- [x] **AnswerProducer** — the async kind and the BOUNDARY contract: `produce(Call, Emitter)` — the produce half of a table entry, probe in, (term, Condition) stream out, seal = end-of-stream; local population: GoalProducer, SyncLift. *(table-as-the-source)*
- [x] **residence** — the solve's ONE table, planted at the solve root (Query's table slot, `Table.empty()` by default): everything tabled lands there keyed by (relation value, argument pattern); pldb owns no tables, posted rules extract the residence at wake. *(table-as-the-source)*
- [x] **Literal** — a relation applied to a row, typed by the row's schema (`Literal<S>`): how it answers (source, producer, rule) is chosen by the builder terminal — `relation(ns, name).schema(row)` (or `.arg(name, x)…` for an anonymous row) then `from`/`produced`/`solving` — and never visible above it; the builder is a chain of staged types (`LiteralBuilder`, its `Columns` and `Backend<S>`), each offering only what may follow it; bare in a conjunction it reads, under `exclude`/`posted()` it imposes. The kinds are package-private in `relations.literals`. *(pldb relations/literals)*
- [x] **External** — the write face of a literal: a `Literal<S>` that answers from outside the solve (a source or a producer) and so names rows the write doors may land or remove (`fact()`); a rule is a Literal and not an External, and a `from(db)` over a row with an ignored() member is an External whose `fact()` refuses. Visibility is the protection: a package that keeps its External package-private keeps its writes. *(pldb relations/literals)*
- [x] **Schema** — a relation schema as a Java type: a `Selector<D>` that also names its keys, one `Property` per key in order (`columns()`); a typed row states keys and columns together in `describe()`, an anonymous row of them, and both are read off it. The class is the schema, an instance is a row of it — a pattern with variables, or a probe with `ignored()` members — and `D` is the row as Java reads it. A literal over a row zips the columns over the keys (`schema(row)`); `Query.select(row).stream()` streams the values, `.rows()` the rows. `Schema.Anonymous` (`Schema.builder().arg(name, x)…build()`) is a row of no Java type, a `Schema<Row>` that maps a solution to itself. Not a Structural: the engine never rebuilds a row. *(pldb relations/, SchemaTest)*
- [x] **a don't-care column is `ignored()` where no head drops it** — the authoring rule: inside a rule body a column the body does not care about is a fresh `lvar()`, because the rule's head keeps only the columns it names and drops the rest (receipt: `IgnoredTest.aBodyLocalVariableIsProjectedByTheRuleHead`); `ignored()` is the shortcut for the one-line rule you would otherwise write, and it is needed exactly where a literal stands under `exclude` with no head above it to drop the column. A free `lvar()` there is not a projection — the engine cannot tell it from a variable a sibling binds later, the nogood never fires, the branch survives (receipt: `IgnoredTest.aFreeVariableUnderExcludeIsNotAProjection`). Inside a body the marker costs a second tabled call (the generated projection rule under the enclosing rule) for nothing. The projection prices as the literal it projects, not at the maximum an opaque rule body earns (receipt: `IgnoredTest.aProjectedLiteralPricesAsTheFullLiteral`). The marker is a variable to every door, the finite domain's included — once the literal it was written into claims it; a marker no literal claimed refuses at the first walk, as does a codec marker outside `withCodec` (`MagicVar.claim`, receipts `IgnoredTest.aMarkerOutsideALiteralRefusesAtTheFirstWalk`, `CodecTest.aCodecMarkerOutsideWithCodecRefusesAtTheFirstWalk`). *(pldb relations/, cargo port translation choices)*
- [ ] **aggregation** — many values of one column made into one value. Identified by its namespace and its name, never by its function: `min` of the library is one aggregation everywhere, and two authors' aggregations of one name stay two. *(pldb relations/aggregations, notes/an-aggregation-is-a-marker-in-a-column.md)*
- [ ] **aggregation marker** — the magic variable that asks for an aggregation in the column where it stands, `min(x)` or `count(n)`; the result is unified with the variable inside it. Claimed by the literal it is written into, as `ignored()` is. *(pldb relations/markers, AggregatingTest)*
- [ ] **group column** — a column of an aggregated call that holds a variable or a value: the call gives one row per combination of its group columns. A group with no rows gives no row. *(pldb notes/an-aggregation-is-a-marker-in-a-column.md)*
- [ ] **generated rule** — a rule the builder writes for a call that holds markers, and calls in its place; its relation is named by what the call asks of each column (`loan[count(id),member]`) and has a table of its own. *(pldb relations/literals GeneratedHead)*
- [ ] **projecting literal** — the call of a generated rule whose body is the full call; what `ignored()` alone gives. Its rows pass on as they arrive. *(pldb relations/literals, IgnoredTest)*
- [ ] **aggregating literal** — the call of a generated rule whose body waits for the full relation and aggregates its rows; what any aggregation marker gives. It reads a finished relation, so inside its own recursion it meets the strand refusal. *(pldb relations/literals Grouping, AggregatingTest)*
- [x] **GoalProducer** — the one produce bridge: a rule driven into an INJECTED table — probe restated onto captured heads, `Tabling.call` on a clean package, deliveries imaged back; residence is the injector's decision. *(table-as-the-source)*
- [x] **SyncLift** — a source worn as a producer: enumeration inline inside whoever drives the produce, the cost the sync kind always had. *(pldb)*
- [x] **Extension (pldb)** — the posted table's shared half: probe mint, per-row ⊕-fold, compatibility filter, and the verdict ladder both propagator kinds read. *(tabled-constraints §9)*
- [x] **entailment discharge** — the ladder's absorption verdict: a live row at ONE whose binding half imposes nothing makes its disjunct 1, and 1 ⊕ a = 1 dissolves the constraint, alternatives and all. *(tabled-constraints §9)*
- [x] **generator seat / guard seat** — the posted-vs-applied positional rule: a recursive body's base case must ENUMERATE (choices in the search tree); posted there defers choices into the condition and the fixpoint diverges in an infinite antichain; posted guards soundly once inputs are ground, generative only through collapse. *(tabled-constraints §9)*
- [x] **the asker is not the question** — the probe rule, both kinds: the call key is minted WITHOUT the asker's own family — self-transcription rings the producer, and per-wake supports fragment the coverage ledger; FD/nogood context stays. *(table-as-the-source)*
- [x] **self-consumption ring** — a consumer awaiting a seal its own production holds open. Under the one shared residence it is a QUIESCENT cyclic wait the substrate refuses by name (the unstratified-negation receipt); under private tables it was a silent fresh-world livelock with nothing to refuse — the receipt that killed owned tables. The probe rule cuts the transcription route at the mint. *(table-as-the-source)*
- [x] **CachingAnswerSource** — the SQL sync tier's coverage cache: pool + probes recorded as calls, Call.subsumes proving coverage, exact covered pricing; soundness precondition = §5.1 stability (the isolation() witness). *(sql/)*
- [x] **landing design** — fetched answers become pldb Facts in the solve-local Database; lookups over them post as table constraints: propagation over external data, GAC-style in-memory joins. *(domain-layer §4.1)*
- [?] **fetch-coverage ledger** — records which probe regions were COMPLETELY enumerated; facts answer matches, coverage answers completeness. SHIPPED as CachingAnswerSource's ledger. *(domain-layer §4.1, sql/)*
- [x] **pin() / snapshot** — the source-owned token for a consistent solve-scoped view; the freeze half of freeze-and-certify. SHIPPED as `Pin` (§11); the certify half shipped as the serialization kinds. *(domain-layer §5, transaction)*
- [x] **snapshot vector** — {source → token} attached to results; descriptive; no universal ≥ across token types. *(domain-layer §5.3)*
- [~] **epoch carrier hypothesis** — EpochRequirement → Footprint → EpochCondition (mirroring factor → Residues → Condition); an EXPERIMENT gated on a receipt; buys per-derivation admissibility, never table completeness. *(domain-layer §5.3)*
- [x] **table constraint / row-set store** — returned answers as a narrowing domain (Support lattice, GAC propagator, labelo); shipped in pldb. *(pldb table-constraints)*
- [~] **conditional answer** — (term, Condition, snapshot): the domain-facing result; check by restating, list with policy, compare by containment. *(domain-layer §6)*
- [~] **caveated authorization** — the driving vertical slice: recursive grants with conditions over real data. *(domain-layer §7)*
- [~] **wave execution** — poll → materialize → pin → cold solve → commit outputs; correctness = observational equivalence to a fresh cold solve at that snapshot. *(domain-layer §9)*

## 10. Weighted TCLP (design)

- [x] **answer-set aggregation / derivation weighting** — the two views, split by payload residence and multiplicity: payload rides the answer term, folded once per distinct solution vs factor rides the package, counted once per derivation. *(weighted-tclp §1)*
- [x] **uncompression invariant** — the load-bearing theorem: enforcing an answer's complete anonymized delta recovers exactly the ground extension of the original branch — `ground(project(branch)) == enforce(anonymize(project(branch)))`; the WHOLE package is the unit. *(weighted-tclp)*
- [x] **compressed-fold license** — folding without uncompressing is lawful only per carrier law: merge equal regions by ⊕ always; drop (B, w_B) under (A, w_A) iff B ⊑ A and w_A ⊕ w_B = w_A. Presence: always fires (= today's absorption); counting: never except zero. *(weighted-tclp §3)*
- [?] **level set** — the coarsest partition of solved cells on which "one region, one weight" is truthful; delivery's grouping unit, born extensional. *(weighted-tclp §5)*

## 11. The write face (transaction)

- [x] **Transaction** — one transaction over one serialized source: an AnswerSource read face, a write face staging facts, commit() proven through the source's own serialization door; a source with neither kind has no `over` to call — refusal by javac. *(transaction)*
- [x] **native serialization** — the backend validates read sets itself (honest SERIALIZABLE: PG's SSI, 2PL); the source's one commit door lands the flush and recognizes its refusal dialect; the honesty is semantic — no predicate rescues a snapshot-isolation-in-costume backend. *(transaction)*
- [x] **simulated serialization** — serialization reproduced above the backend: pin() names the snapshot, commit(pin, footprint, flush) proves the footprint unmoved under the commit lock and lands the flush in one short transaction of the source's own — which cannot be the snapshot's, since proving "unmoved" reads the CURRENT world. *(transaction)*
- [x] **Pin** — an opaque snapshot token: minted by a source, meaningful only handed back to it; nothing else interprets one. *(transaction)*
- [x] **Footprint** — the regions a transaction read, collected at the one seam every read path crosses; EVERYTHING when unrecorded; one shared monotone log per transaction — over-approximation costs retries, never soundness. *(transaction)*
- [x] **WriteBuffer** — a frozen base plus a private staged delta, read as one source: appends mint values, ancestors and siblings stay true, same-key answers ⊕-fold; staged() is the flush list. Renames *Overlay*. *(transaction)*
- [x] **Watermark** — simulated serialization over standard SQL: per-relation marks in one private table whose lock row is both the commit lock and the global mark; certify compares only the footprint's relations, on a fresh connection. *(sql/)*
- [x] **SharedDatabase** — the in-memory one history: a cell of persistent Database values plus per-relation generations; the value IS the snapshot, the monitor is the commit lock, absence is exact knowledge. *(inmemory/)*
- [x] **Conflict** — the commit's refusal: the world moved past this snapshot; the caller re-solves against a fresh transaction, where the anomaly reappears as a named denial. *(transaction)*
- [x] **write skew** ⋯import — the snapshot-isolation anomaly: two transactions each write what the other READ, no row collides, the combined state violates a guard both checked; demonstrated by the deterministic double-checkout receipts, refused by both serialization kinds. *(transaction; Berenson et al.)*
- [x] **premise** — a client's earlier pinned reads carried into a later commit: regions the deciding solve read in ANOTHER request, certified beside the committing transaction's own footprint — either world moving refuses the write. *(transaction; Simulated.requiring)*

## 12. The solving front door (the September arc)

- [x] **solving** — the package with two strata: the question/answer vocabulary (Call, Answer, Condition, Residues, JoinMap, Subsumption — never imports upward) and the faces (Query, Selection, Row, Selector — above everything); the package-granularity cycle with tabling is accepted, the discipline lives at class level. *(solving.md §7)*
- [x] **Query** — the front door: a goal plus the slots that seed its root Knowledge; `run()` the Cont primitive every other face consumes, `stream()` the pull harvest, `solve(out)` the classic reading (residues rendered into the term), `select(vars)` / `select(selector)` the selection. *(solving.md §§1–2)*
- [x] **the slot law** — defaults FILL ABSENT FAMILIES ONLY: a `from` root keeps every store it carries, an explicit value meeting an occupied family refuses loudly at build; forgetting a store and silently doubling one are both unrepresentable. `slot(Packaged)` is the open passenger door — open values, closed slots. *(solving.md §2)*
- [x] **Selection** — a select with its reading still open, the user's two switches: extraction (enforced default / raw) and multiplicity (distinct default — images fold in a JoinMap, conditions ⊕ — / all); `Selection<D>` is typed by what it streams — the Row itself for `select(vars)`, the selector's value for `select(selector)` — `stream()` delivers it, and `rows()` the rows unmapped, for a reading the selector's is not. *(solving.md §4)*
- [x] **Row** — one row of a select, an Answer in the selector's shape: the selected cells read by the variable itself. `get(Unifiable<T>) → T` is the gate into Java — the cell's value, or a refusal when the cell is not ground, by column and rendering the row whole, `(name: cell, …) : residuals`, shaped as the select named it; `cell(Unifiable<T>) → Reified<T>` states a cell as the reifier would — a value, its slot name (Any), or the name under the answer's residuals about it (Constrained) when the answer is one region; never smoothed to an empty (a wide row is a symbolic answer over many ground ones, not an undecided one); `ground()` is get's check over every cell at once; the derivation's Condition rides, `answer()` is the seam artifact whole. Was *Solution* for a few days in October 2026. *(solving.md §5)*
- [x] **Selector** — a Java value's two faces at the engine's boundary: `keys()`, the variables it is built from, which a goal binds; `names()`, what a solution shows the keys by (the keys themselves unless the value names them, as a Schema does by column); `map(Row)`, the value one solution over them builds, through `Row.get`, so a cell that is not ground refuses where the mapper touches it. `Query.select(selector)` selects the keys and streams the values; `rows()` keeps the rows unmapped. The engine reads keys and names and stops at the Row; the map is the half it cannot write. Against *Structural*: a Structural is rebuilt by the reifier with whatever the answer holds, so its members are Terms and it is a term; a Selector's value is built by the user's map, so its keys are Unifiables and the value is plain Java. The variable is the merge: the same key enters the goal and reads the answer. Retires *Mapper* (renamed the day it landed: the keys are the half a plain function lacks, and a selector yields a Selection). *(solving.md §5, SelectorTest)*
- [x] **Answer** — Call's dual: (token `R`, reified image, Condition) — a call asks under ONE region, an answer holds under a DNF; the token doubles as the recovery schema (pldb rows are `Answer<Relation>`); `unconditional()` is the explicit guard-drop. *(solving.md §6)*
- [x] **enforced / capture** — the two extractions: `Constraints.enforced` commits the stores about the anchor (labelling forks, suspensions refuse) before reading — reify's own stage, alone; `Answer.capture` takes the RAW region a derivation denotes — the produce seam's operation. A user face must enforce or wide answers smuggle un-enforced knowledge. *(solving.md §3)*
- [x] **harvest** — the one Cont→Stream machinery: lazy, one element per tryAdvance, closing the stream closes the driver. *(solving.md §2)*

## 13. Method

- [x] **comprehension veto** — "if I don't get it, it's not designed properly"; explanation is a proof obligation and the code changes until it can be given. *(method.md)*
- [x] **adversarial deflation** — every proposal attacked before it ships; downgrades are wins. *(method.md)*
- [x] **negative witness** — a theory that cannot say "this is NOT an instance" explains nothing. *(method.md)*
- [x] **honest ledger** — benefits stated with their tense: banked vs promissory-with-customer. *(method.md)*
- [x] **shelve with a trigger** — every deferral names the event that reopens it; a shelf without a trigger is a graveyard. *(method.md)*
- [~] **run the loop backwards** — once a structure closes (laws green, faces named), new capability is derived from its missing operations rather than smelled in code. *(method.md)*
- [x] **schedule as adversary** — order-dependence is a broken law made observable; the chaos harness is law-testing at the system level. *(method.md)*
- [~] **a lawful seam is a demand letter** — a substrate whose types carry laws issues debt to every layer above it; order bugs are the unpaid installments. *(method.md)*
- [x] **close the design when it lands** — implementation is incomplete until its document graduates: status, links, deviations, re-shelved remainders. *(method.md)*
