# Tabling needs one mode — the closed mode can go

- **status**: built — argued in a design conversation (November 22–23
  2026), removed on the branch `remove-closed-mode` (November 24–29
  2026), not merged. Obligations 6 and 8 are open, and five deleted
  tests outside the mode await the human's word (obligation 1)
- **evidence held**: the removal is three commits on that branch:
  `d047417` (the closed mode), `aa9aa95` (`SemiringStore` becomes
  `Measures`) and `749412b` (the weight package). Tested: logic 1010
  green, pldb 329 green on its branch `one-condition-cell`; cargo,
  library and the tutorial green against both, with no source change
  (November 29 2026). Measured: the scratch timing of obligation 3,
  within noise of develop after `2b24a18` ("A piece joining a condition
  compares each held piece once"). The argument below was written before
  the removal, from a reading of the weight package, `TablingMode`,
  `Table`, `Tabling` and `Query` on November 23 2026 and a search of
  pldb, cargo, library and the tutorial that found no use of the mode;
  it speaks of the mode in the present tense and is left as written.
  The prior art below is recalled from memory, not looked up
- **imports**: TablingMode, Streaming, Closed / star tabling,
  Condition, seal, group seal, reader, inside vs outside reader, fold
  schedule (the names of what was removed, retired from the glossary in
  the same change). From `one-cell-two-readers.md`, proposed and not
  yet ratified: piece
- **obligations**:
  1. **The ruling on the tests.** MET. 19 tests existed only for this
     mode: the 14 of `ClosedTablingTest` and the 5 of `StarSolveTest`.
     They went with the code, and the human's word followed on
     November 29 2026: a test of a mode that is deleted goes with it.
     The bounded path tests the composed case in
     `WeightedTablingTest.twoCallsOfOneEntryMultiplyItsValue`; that the
     two tests named for checking were compared one by one is not
     recorded. Three other test files of the weight package went in the
     same arc and are not closed mode:
     - `SemiringStoreLawsTest` (3): `MeasuresLawsTest` holds the law
       test for the bundle;
     - `WeightedSolveTest` (6): three live on in
       `solving/WeightedSolveTest`; three tested totals over
       derivations under counting and probability, which "What is
       lost" names, and have no successor;
     - `WeightedTablingTest` (3): one lives on in
       `tabling/WeightedTablingTest`; two tested refusals that are
       gone, because the refused cases work.
     The five without a successor await the human's word.
  2. **Remove the mode.** MET, in `d047417`, `aa9aa95` and `749412b`.
     - the classes `Closed`, `StarTabling`, `StarSolve`,
       `DependencyGraph`, `Recurrent`, `Fragment`, `Node`, `Edge`;
     - the doors `Weights.solveClosed`, `Query.weighted(ClosedSemiring)`
       and `SemiringStore.table(ClosedSemiring)`;
     - `SemiringStore.closedProduct` with its `ClosedProduct`.
     More went than this item asked: the whole weight package. A value
     is a `Measures` bundle, a `Measure` states its own factor, and
     `Query.weighted(measures…)` is the one door.
  3. **Collapse the seam the mode needed.** MET. `TablingMode` and
     `Streaming` are gone and their decisions are behind `Table`; the
     cell value is always a `Condition` whose pieces hold `Measures`;
     the `pieces` hook, `caughtUp` and `Table.of(mode)` are gone. The
     receipt: the suites green, and the scratch timing (a 60-node ring,
     and one term with 300 regions) within noise of develop. The
     300-region case was about 70% slower until `2b24a18`.
  4. **The documents, in the same change.** WRITTEN in the pass of
     November 29 2026, awaiting the human's read-through.
     - `reference/star-tabling.md` moved to `shelved/`;
     - the mode's mentions in `CLAUDE.md`, `README.md`, `vision.md`,
       `design/semiring-inference.md`, `design/weighted-tclp.md`,
       `reference/condition.md`, `reference/group-seal.md`,
       `reference/table-completion.md`, `reference/solving.md`,
       `notes/sealed-table-zip.md` and `notes/call-dependency-graph.md`;
     - the glossary entries **Closed / star tabling**,
       **solveBounded / solveClosed** and **fold schedule**, retired.
  5. **Amend `one-cell-two-readers.md`.** WRITTEN in the same pass: it
     recorded the human's earlier ruling that the closed mode stays,
     and now records that this note reversed it.
  6. **Name the release.** OPEN. The public doors of the weight package
     disappear, so the change is breaking for anyone outside this
     stack. The version is the human's to name.
  7. **The receipt for naming what is totalled.** MET by
     `tabling/RouteTotalsTest`, three tests over a tabled `route` rule
     that carries the ports it passes as a column: the count of routes
     and the total of their chances on a network without a cycle, the
     same with a leg stated twice (two derivations, one route), and on
     a network with a cycle once a route passes no port twice. Without
     that rule the cyclic case does not terminate: the test times out
     (checked once by hand, November 29 2026, not kept as a test).
  8. **The aggregating literal, and aggregation leaves logic.** DONE
     (December 3 2026), on branch `aggregate-removal`; the design that
     was built is pldb's
     `docs/notes/an-aggregation-is-a-marker-in-a-column.md`, a marker
     in a column and not the builder terminal sketched below.
     - **The receipt.** library's `queueHead` and its loan-limit denial
       are written with markers, its 53 tests green.
     - **What was removed.** `aggregate/Aggregate` and its package;
       `constraints/Subsolve`, `goals/Watermark`, the three watermark
       checks and `withoutOwed` in `Propagation`, which nothing else
       read.
     - **The tests.** `AggregateTest` (28), `AggregateTablingPinTest`
       (3) and `OwedConditionTest` (3) are deleted with what they
       tested. The two tests of `OrderingOptimizerTest` that held an
       aggregate in place are deleted: an aggregate was a barrier, and
       `anExplicitBarrierHoldsPosition` stays. The trace test of a
       sub-search now reads a committed choice
       (`tracingDoesNotChangeCommittedChoiceResults`).
     - **Ruled (the human, December 5 2026).** There is no
       aggregation without pldb. A user of logic alone folds over a
       finished solve in Java. The glossary entries **closedness
       refusal** and **birth watermark** are retired, and `LVar` no
       longer gives out its birth counter.
     - **`LList`.** `zipReduce`, `foldLeft` and `foldRight`, whose
       deletion was held for this, are deleted with their three tests
       in `LogicTest`. `map` stays, with two tests of its own.

     The record of November 28 and 29 2026, as it was written before
     the build. The human's ruling (November 28 2026): this is the
     piece the arc still misses. It replaces obligation 5 of
     `one-cell-two-readers.md`, which said `Aggregate` is rebuilt; it
     is removed instead. Read in the code on November 28 2026, nothing
     run:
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
     - **Ruled in the design talk of November 29 2026.** Nothing built,
       and the note in pldb is not written.
       - The literal is a relation: one row per group, holding the kept
         columns and the folded result. It needs no barrier.
       - An empty group gives no row, for every fold. Zero comes back
         by joining with the relation that knows the group exists,
         through `Literal.option` (reasoned, not run). The prior art,
         looked up that day: the COUNT bug of unnesting a nested
         `COUNT` into a grouped join, and its fix by an outer join.
       - The `ground()` column marker leaves pldb in favour of
         `PatternGuard`: whether a column must be bound depends on the
         question, not on the relation.
       - Sending the grouping to the source as one `GROUP BY` statement
         must come, and not in the first build. It reopens on the first
         real query that fetches a table to answer about one group.
       - Measures are for values computed through recursion;
         aggregation is for folds over a finished set of rows. The two
         meet at the hand-over of a value to a term.
     - **Still to rule, from the same talk.**
       - Which path `min` over a column takes. The human leans to
         bounded folds read off the table's measures; Claude leans to
         column folds collected at the seal, because the measure path
         needs a factor that reads a term and a measure named by every
         query that touches the literal.
       - `findall` as a fold: a list without duplicates, its order, and
         whether it is the general case the other folds specialize.
       - The face of the fold: `min(result)` naming the result column,
         or the last column by convention.
- **links**: one-cell-two-readers.md (the cell this leaves as the only
  one), shelved/star-tabling.md (what was removed, as built),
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
