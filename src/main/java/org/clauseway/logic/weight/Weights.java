package org.clauseway.logic.weight;

// ABOUTME: The weighted-inference front door: factor injects a per-choice weight
// ABOUTME: (⊗ into the running store), solve ⊕-folds the per-answer stores to a total.

import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Measures;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semiring;
import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.functional.fibers.Scheduler;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.constraints.Constraints;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.goals.optimizer.Bounded;
import org.clauseway.logic.unification.terms.Reified;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.functional.tuples.Tuple2;
import java.util.function.Function;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Weights {

	/**
	 * Succeeds once, multiplying {@code weight} into {@code measure}'s running
	 * value in the ambient {@link Measures}. ⊗ = along a derivation; because the
	 * package is immutable, branches carry independent weights. Inert when the
	 * query computes no value for the measure: a rule states what it knows,
	 * the query decides what to compute.
	 */
	public static <S> Goal factor(Measure<S> measure, S weight) {
		return Bounded.of(1, Goal.goal(s -> Cont.just(
						s.updateStore(Measures.class, measures -> measures.holds(measure)
								? measures.with(measure, measure.getRing().times(measures.get(measure), weight))
								: measures)))
				.named("factor"));
	}

	/**
	 * Runs {@code goal} to exhaustion under the product semiring, ⊕-folding the
	 * per-answer stores into one total. The ring set is fixed here (the seed is
	 * {@code product.one()}), so every store in flight is complete and
	 * {@link #factor} only ever updates an existing entry. Eager, like counting:
	 * a weighted total is unknown until the search completes.
	 */
	public static Measures solve(Goal goal, Semiring<Measures> product,
			Function<Fiber<Nothing>, Scheduler<Nothing>> factory) {
		try (Stream<Knowledge> worlds = Query.of(goal).weighted(product).on(factory).stream()) {
			return worlds.map(w -> w.getStore(Measures.class))
					.reduce(product.zero(), product::plus);
		}
	}

	/**
	 * Each answer paired with its own branch's weight — the per-answer view the
	 * fold in {@link #solve} discards. Lets a caller ask which branch is
	 * cheapest, not just the folded extremum.
	 */
	public static <T> Stream<Tuple2<Reified<T>, Measures>> solveEach(Goal goal, Unifiable<T> out,
			Semiring<Measures> product, Function<Fiber<Nothing>, Scheduler<Nothing>> factory) {
		return each(Query.of(goal).weighted(product).on(factory), out);
	}

	/**
	 * Weighted solve with STREAMING tabling: tabled calls thread their weights,
	 * the answer cell folds by ⊕, and recursion (cyclic included) terminates
	 * because boundedness (a* = 1) makes re-derivation stationary — min-plus,
	 * Viterbi, boolean. A ring that is not bounded cannot thread its values
	 * through a tabled call; {@link #solveEach} is the plain non-tabling
	 * per-answer solve for those. Naming the capability at the call site keeps the choice of strategy
	 * explicit. With no tabled goal the weighted table simply sits unused.
	 */
	public static <T> Stream<Tuple2<Reified<T>, Measures>> solveBounded(Goal goal, Unifiable<T> out,
			BoundedSemiring<Measures> product, Function<Fiber<Nothing>, Scheduler<Nothing>> factory) {
		return each(Query.of(goal).weighted(product).on(factory), out);
	}

	/** The per-answer pairing: reify {@code out} in-fiber, ride the world's store along. */
	private static <T> Stream<Tuple2<Reified<T>, Measures>> each(Query query, Unifiable<T> out) {
		return Query.harvest(query.run()
						.flatMap(s -> Constraints.reify(s, out)
								.map(answer -> Tuple.of(answer, s.getStore(Measures.class)))),
				query.factory());
	}
}
