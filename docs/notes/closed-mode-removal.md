# Tabling needs one mode — the closed mode can go

- **status**: argued — a design conversation (November 22–23 2026), no
  code removed
- **evidence held**: derivation, plus a reading of the weight package,
  `TablingMode`, `Table`, `Tabling` and `Query` on November 23 2026, on
  the branch `weighted-condition`. A search of pldb, cargo, library and
  the tutorial for `solveClosed`, `Weights`, `SemiringStore` and the
  weight package found no use. A reading of `Semirings` in `functional`
  for which rings are closed. Nothing was run for this note. The prior
  art below is recalled from memory, not looked up
- **imports**: TablingMode, Streaming, Closed / star tabling,
  solveBounded / solveClosed, BoundedSemiring, ClosedSemiring, JoinMap,
  Condition, seal, group seal, reader, inside vs outside reader, fold
  schedule. From `one-cell-two-readers.md`, not yet ratified: piece
- **obligations**:
  1. **The ruling on the tests.** 19 tests exist only for this mode: the
     14 of `ClosedTablingTest` and the 5 of `StarSolveTest`. Deleting a
     test needs the human's explicit word. Before that word, check two
     of them against the bounded path and port what is not covered
     there: `closedEmitsBaseAnswersLikeBounded` and
     `composedQueryMultipliesTwoSolvedCalls`.
  2. **Remove the mode.**
     - the classes `Closed`, `StarTabling`, `StarSolve`,
       `DependencyGraph`, `Recurrent`, `Fragment`, `Node`, `Edge`
       (546 lines);
     - the doors `Weights.solveClosed`, `Query.weighted(ClosedSemiring)`
       and `SemiringStore.table(ClosedSemiring)`;
     - `SemiringStore.closedProduct` with its `ClosedProduct`, and the
       part of `SemiringStoreLawsTest` that checks it.
  3. **Collapse the seam the mode needed.** In `tabling/`
     (stop-and-ask). With one implementation left:
     - `TablingMode` goes and `Streaming`'s four decisions move behind
       `Table`;
     - the `pieces` hook and the piece counter on `TableEntry` go: the
       cell value is always a `WeightedCondition` and can be asked
       directly;
     - `caughtUp` goes, and `absorb` loses the entry and the consumed
       answer, which only the closed mode read;
     - `Table.of(mode)` goes.
     The receipt: the suites green, and the scratch timing of
     November 22 (a 60-node ring, and one term with 300 regions) within
     noise.
  4. **The documents, in the same change.**
     - `reference/star-tabling.md` moves to `shelved/` with a status
       line naming the last commit that held the code;
     - the mode is named in `CLAUDE.md`, `README.md`, `vision.md`,
       `design/semiring-inference.md`, `design/weighted-tclp.md` (the
       closed oracle of the fold schedule), `reference/condition.md`,
       `reference/group-seal.md`, `reference/table-completion.md`,
       `reference/solving.md`, `notes/sealed-table-zip.md` and
       `notes/call-dependency-graph.md` (the "finer record for one
       mode" and obligation 2, which compares against it);
     - the glossary entries **Closed / star tabling**,
       **solveBounded / solveClosed** and **fold schedule**.
  5. **Amend `one-cell-two-readers.md`.** It records the human's
     earlier ruling that the closed mode stays. This note reverses it.
  6. **Name the release.** Three public doors disappear, so the change
     is breaking for anyone outside this stack. The version is the
     human's to name.
  7. **The receipt for naming what is totalled.** The section of that
     name is reasoned, not run. A test over a tabled `route` rule that
     carries its legs as a column: the count of routes and the sum of
     their probabilities on a network without a cycle, and the same on
     a network with one once the rule refuses a port already visited.
  8. **The aggregating literal, and aggregation leaves logic.** The
     human's ruling (November 28 2026): this is the piece the arc still
     misses. It replaces obligation 5 of `one-cell-two-readers.md`,
     which said `Aggregate` is rebuilt; it is removed instead. Not
     started. Read in the code on November 28 2026, nothing run:
     - **What exists.** `aggregate/Aggregate` (268 lines, six doors:
       `findall`, `count`, two `sum`, `max`, `min`) over
       `constraints/Subsolve` (72 lines). pldb has no `.aggregating`.
       One application uses `Aggregate`: library's `Rules`, with one
       `min` and one `count`. Cargo and the tutorial do not.
     - **Its own note first, in pldb.** `.aggregating(…)` is a fourth
       terminal on the literal builder. The head's columns are the kept
       ones and the result. A free kept column gives one row per group.
       The note settles the rulings already made: the literal is an
       outside reader, so it reads a sealed entry; a ring that is not
       bounded appears only here; its value goes straight into a term
       and never into a measure.
     - **The hand-over waits.** The result is handed to its term only
       when what is known about the kept columns decides every
       solution. That is an owed call, so this obligation rests on
       suspensions crossing as schemas (`suspensions-cross-as-schemas.md`).
       To decide in the note: build the form that refuses an open kept
       column first, or wait for schemas.
     - **What keeps refusing.** An aggregate that reads the recursion
       it is part of; `count` and `sum` over solutions that are
       regions.
     - **The receipt.** Library's two rules written on the literal, its
       suite green, before anything is removed from logic.
     - **Then the removal, in logic.** `Aggregate` and its package go.
       `Subsolve` is in `constraints/` (stop-and-ask): find what else
       exists only for the sub-solve (the watermark's closedness
       refusal is the candidate) and remove it in the same change.
       The glossary entry **closedness refusal** retires with it.
     - **The tests need the human's word.** `AggregateTest` (28),
       `AggregateTablingPinTest` (3) and `OwedConditionTest` (3) exist
       for `Aggregate`; `OrderingOptimizerTest` and
       `TraceCompositionTest` use it. Each is ported to the literal in
       pldb or its deletion is ruled, one by one.
     - **To rule: aggregation without pldb.** After the removal a user
       of logic alone has no aggregate inside a query. What stays is
       the fold over a finished solve in Java.
     - **What this reopens.** The deletion of `LList`'s `fold` and
       `zipReduce` was held for this.
- **links**: one-cell-two-readers.md (the cell this leaves as the only
  one), reference/star-tabling.md (what is removed, as built),
  design/semiring-inference.md (the bounded path that stays),
  design/weighted-tclp.md §4 (the fold schedule), call-dependency-graph.md

## The claim

Tabling runs in one of two modes today. The streaming mode folds each
answer's value into the cell as it arrives, and needs a bounded ring.
The closed mode explores for structure, writes an equation system, and
solves it with the ring's star when an entry seals. It exists for rings
that have a star and are not bounded. Two such rings exist in the code:

- `Semirings.PROVENANCE`, provenance as regular expressions;
- a probability ring over `Double`, defined inside `ClosedTablingTest`
  and shipped nowhere.

The counting ring is not one of them. It has no star (a loop that can
be taken any number of times has no finite count), so it is a plain
`Semiring`, the closed mode cannot run it, and a tabled call under it
is refused today.

The claim is that nothing this stack is for needs those two rings, and
that keeping the mode costs more than it returns. Removing it leaves
one mode, so the seam between modes can be removed too.

## What the closed rings answer

They answer questions about all the derivations of an answer taken
together: the total probability over its proofs, or an expression that
describes every proof. Each derivation contributes, so an answer derived
twice is worth more than an answer derived once.

The human's ruling (November 22 2026) is that such a value is a
property of how the model is written, not of the domain. Two rule sets
that mean the same thing can give different totals.

The total probability has a second problem. Adding the probabilities of
two proofs is right only when the proofs exclude each other. Two routes
that share a leg do not. The closed mode adds them anyway, so its answer
is correct only under an assumption the programmer has to guarantee.

## What stays without it

- **The best derivation with its value.** Cheapest route, most reliable
  route, strongest chain of evidence. These rings are bounded and run in
  the streaming mode, through recursion and cycles.
- **Sum and count over distinct solutions.** How many ports a cargo can
  reach, the total cost of its legs. The table computes the set of
  solutions, which is presence, and the fold runs once over the sealed
  set. This is the aggregate of `one-cell-two-readers.md`; it never
  needed an unbounded ring.
- **Counting derivations where no tabled call is involved.**
  `select(…).all()` streams one row per derivation, and
  `Weights.solve` / `solveEach` fold any semiring over a search that
  does not table. Both stay. They terminate only when the derivation
  tree is finite.

## Naming what is totalled

The human's hunch (November 23 2026): if a total over derivations is a
property of the model, then a question that seems to need one can be
asked by restating the model. Reasoned here, not run; obligation 7 is
the receipt.

A total over derivations is a total over things that have no name. If
the number matters to the domain, those things have an identity there,
and the model can give them one as a column. They are then answers, and
a total over distinct answers is what stays. The same idea in a
database: a bag is a set whose key has not been named.

Take "how many routes go from Hong Kong to Helsinki".

- Over derivations: `route(from, to)` has one answer, and the question
  is how many proofs it has. The number follows the way the rule is
  written.
- Restated: `route(from, to, legs)`, where `legs` is the list of legs
  travelled. Each route is its own answer, and the count is a count
  over the sealed entry.

A probability total goes the same way: the route's probability is a
column computed along its legs, and the column is summed over the
distinct routes. The assumption that routes exclude each other is then
written in the model, where the closed mode leaves it unstated.

The restated rule does not terminate on a network with a cycle, because
there are infinitely many routes. That is the question being
incomplete: a real route does not visit a port twice, or has a limit on
its legs. With that rule stated the set is finite. The total over
derivations of the cyclic rule had no finite value either.

## What is lost

- **A total over infinitely many derivations that converges.** A
  delivery attempt that fails one time in ten and is retried until it
  succeeds has infinitely many proofs of "delivered in the end", and
  their probabilities add up to 1. The star computes that in closed
  form, and no finite set of answers stands for it. Restating it means
  writing the equation `p = 0.9 + 0.1 × p` and solving it outside the
  rules. This is what the tests' geometric series and loop cases
  exercise.
- **A finite description of every proof on cyclic data.** On data
  without a cycle the proof can be a column, as above. On a cycle only
  the regular expression describes all proofs in finite space. A
  bounded provenance (the minimal sets of facts an answer rests on) is
  the candidate for "why this answer". It is not built, so the removal
  leaves no provenance until it is.

Not lost: a finite total over derivations, which naming recovers, and a
count through a tabled rule, which was never available.

`ClosedSemiring` itself stays in `functional`: `BoundedSemiring` extends
it, and the algebra library is not this note's subject.

## What it removes beyond the mode

Obligation 3 lists it. The mode seam exists because two algorithms share
one skeleton. Its cost shows in the last change to tabling: making the
streaming cell a `WeightedCondition` needed a new hook (`pieces`) and a
counter passed into every entry, only because the closed mode's cell is
a `Condition`. With one mode both go, and `Tabling` asks the cell value
directly.

## What it does not buy

- **One query door, built.** The removal takes away what blocks it and
  does not build it. Under the closed mode a world that reaches the
  root may be an exploration fragment, so `Weights.solveClosed` has its
  own harvest that drops worlds tagged `Fragment`; no other reader of
  `Query` knows to do that. With the mode gone, every world at the root
  is an answer, and the remaining doors differ only in the fold:
  `select(…)` folds per term and needs a bounded ring, `all()` folds
  nothing and can carry any ring where no call is tabled. Putting both
  behind `Query`, with the value on `Row`, is a design of its own: how
  a row shows its value, and when rows stream.
- **`Condition` subsumed, built.** `WeightedCondition` over presence
  agrees with `Condition` on ⊕, ⊗, absorption and conjunct order; a
  test holds the two together. The closed mode is the one user inside
  tabling that still needs the separate class. With it gone the others
  are `Answer`, `Row` and `Selection` in logic, and pldb's tests, which
  name `Condition.ONE` and `Condition.RING`. Nothing stops them moving
  over. Two things have to be decided when they do: where the value's
  type goes, since `Row.getCondition()` is public and has no type
  parameter today, and the name, since "Weighted" says nothing once one
  class is left.
- **Anything about aggregates.** They are an outside reader over a
  sealed entry in either world.

## Prior art

Recalled, not looked up:

- XSB and SWI-Prolog offer tabling with answer subsumption: a tabled
  argument folded by min, max or a user lattice. Those are bounded
  folds. Neither sums through recursion.
- PRISM sums over proofs and assumes they exclude each other. ProbLog
  computes the exact probability by compiling the proofs to a form that
  accounts for shared facts, at a much higher cost.

## The cheapest way to kill it

- **A consumer.** One program in this stack, or one user who writes in,
  that reads a convergent total over a loop, or a provenance expression
  on cyclic data, through a tabled rule. The
  search of November 23 found none here. Downloads from Central are
  not visible to it.
- **Bounded provenance turns out not to answer "why".** If the minimal
  facts are not enough and the full expression is wanted, the closed
  mode is the only thing that computes it.
- **The seam is cheap after all.** If obligation 3 removes little, the
  argument rests on the rings alone.

The event that reopens the mode after removal: a consumer that needs a
value over infinitely many derivations through recursion, in a ring
that has a star. `shelved/star-tabling.md` and
the commit it names are the way back.
