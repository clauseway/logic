package org.clauseway.logic.weight;

// ABOUTME: Semiring tabling end to end: a recursive tabled path relation under
// ABOUTME: min-plus computes shortest costs — the answer cell folds by ⊕(min).

import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Measures;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;
import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.fibers.schedulers.BreadthFirstScheduler;
import org.clauseway.logic.finitedomain.Ints;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.finitedomain.FiniteDomain;
import org.clauseway.logic.tabling.Tabled;
import org.clauseway.logic.tabling.Tabling;
import org.clauseway.logic.unification.terms.Reified;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.functional.tuples.Tuple1;
import org.clauseway.functional.tuples.Tuple2;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.Test;

public class WeightedTablingTest {

	private static final Measure<Long> COST = Measure.of(WeightedTablingTest.class, "cost", Semirings.MIN_PLUS);
	private static final Measure<Long> COUNT = Measure.of(WeightedTablingTest.class, "count", Semirings.COUNTING);

	// a weighted graph: a→b(1), b→d(5), a→c(2), c→d(2)
	private static Goal edge(Unifiable<String> x, Unifiable<String> y) {
		return unify(x, lval("a")).and(unify(y, lval("b"))).and(Weights.factor(COST, 1L))
				.or(unify(x, lval("b")).and(unify(y, lval("d"))).and(Weights.factor(COST, 5L)))
				.or(unify(x, lval("a")).and(unify(y, lval("c"))).and(Weights.factor(COST, 2L)))
				.or(unify(x, lval("c")).and(unify(y, lval("d"))).and(Weights.factor(COST, 2L)));
	}

	private static final BoundedSemiring<Measures> COSTS = Measures.boundedProduct(COST);

	/** A region of x with the cost of proving it. */
	private static Goal within(Unifiable<Integer> x, long cost, Integer... values) {
		return FiniteDomain.dom(x, Ints.enumerated(values)).and(Weights.factor(COST, cost));
	}

	/** Every world's cost for each value of 1..3 the tabled goal admits, costs sorted. */
	private static Map<Integer, List<Long>> costsByValue(Function<Unifiable<Integer>, Goal> tabled) {
		Unifiable<Integer> out = lvar();
		Goal labelled = tabled.apply(out)
				.and(unify(out, lval(1)).or(unify(out, lval(2))).or(unify(out, lval(3))));
		return Weights.solveBounded(labelled, out, COSTS, BreadthFirstScheduler::new)
				.collect(Collectors.groupingBy(answer -> answer._1.get(), TreeMap::new,
						Collectors.collectingAndThen(
								Collectors.mapping(answer -> answer._2.get(COST), Collectors.toList()),
								costs -> costs.stream().sorted().collect(Collectors.toList()))));
	}

	@Test
	public void aConstrainedAnswerCarriesItsValue() {
		Tabled<Tuple1<Unifiable<Integer>>> constrained =
				Tabling.define(args -> args.apply(x -> within(x, 4L, 1, 2, 3)));

		assertThat(costsByValue(out -> constrained.apply(Tuple.of(out))))
				.containsExactly(entry(1, asList(4L)), entry(2, asList(4L)), entry(3, asList(4L)));
	}

	@Test
	public void aNarrowerCheaperRegionKeepsItsValueOnTheOverlap() {
		// the case the refusal stood for: [2,3] at 1 lies inside [1,3] at 5
		Tabled<Tuple1<Unifiable<Integer>>> constrained =
				Tabling.define(args -> args.apply(x -> within(x, 5L, 1, 2, 3).or(within(x, 1L, 2, 3))));

		assertThat(costsByValue(out -> constrained.apply(Tuple.of(out))))
				.containsExactly(entry(1, asList(5L)), entry(2, asList(1L, 5L)), entry(3, asList(1L, 5L)));
	}

	@Test
	public void aNarrowerDearerRegionIsAbsorbed() {
		Tabled<Tuple1<Unifiable<Integer>>> constrained =
				Tabling.define(args -> args.apply(x -> within(x, 1L, 1, 2, 3).or(within(x, 5L, 2, 3))));

		assertThat(costsByValue(out -> constrained.apply(Tuple.of(out))))
				.containsExactly(entry(1, asList(1L)), entry(2, asList(1L)), entry(3, asList(1L)));
	}

	@Test
	public void aBodyReadingAConstrainedAnswerMultipliesThatPiecesValue() {
		Tabled<Tuple1<Unifiable<Integer>>> constrained =
				Tabling.define(args -> args.apply(x -> within(x, 5L, 1, 2, 3).or(within(x, 1L, 2, 3))));
		Tabled<Tuple1<Unifiable<Integer>>> onward =
				Tabling.define(args -> args.apply(x ->
						constrained.apply(Tuple.of(x)).and(Weights.factor(COST, 2L))));

		assertThat(costsByValue(out -> onward.apply(Tuple.of(out))))
				.containsExactly(entry(1, asList(7L)), entry(2, asList(3L, 7L)), entry(3, asList(3L, 7L)));
	}

	@Test
	public void aTabledAnswerWithNoFactorHoldsAtOne() {
		Tabled<Unifiable<String>> rel = Tabling.define(x ->
				unify(x, lval("a")).or(unify(x, lval("b"))));
		Unifiable<String> out = lvar();

		List<Tuple2<Reified<String>, Measures>> answers =
				Weights.solveBounded(rel.apply(out), out, COSTS, BreadthFirstScheduler::new)
						.collect(Collectors.toList());

		assertThat(answers).hasSize(2);
		assertThat(answers).allMatch(a -> a._2.get(COST) == 0L);
	}

	@Test
	public void twoCallsOfOneEntryMultiplyItsValue() {
		// the second call consumes the entry the first one sealed
		Tabled<Tuple1<Unifiable<Integer>>> priced = Tabling.define(args -> args.apply(x ->
				unify(x, lval(1)).and(Weights.factor(COST, 3L))));
		Unifiable<Integer> out = lvar();

		List<Tuple2<Reified<Integer>, Measures>> answers = Weights.solveBounded(
						priced.apply(Tuple.of(out)).and(priced.apply(Tuple.of(out))),
						out, COSTS, BreadthFirstScheduler::new)
				.collect(Collectors.toList());

		assertThat(answers).hasSize(1);
		assertThat(answers.get(0)._2.get(COST)).isEqualTo(6L);
	}

	@Test
	public void shortestPathByRecursiveTabling() {
		Tabled<Tuple2<Unifiable<String>, Unifiable<String>>> path =
				Tabling.defineRecursive(self -> args -> args.apply((x, y) ->
						edge(x, y).or(Goal.defer(() -> {
							Unifiable<String> z = lvar();
							return edge(x, z).and(self.apply(Tuple.of(z, y)));
						}))));

		Unifiable<String> dest = lvar();
		BoundedSemiring<Measures> product = Measures.boundedProduct(COST);

		// solveBounded names the streaming-tabling strategy at the call site
		List<Tuple2<Reified<String>, Measures>> answers =
				Weights.solveBounded(path.apply(Tuple.of(lval("a"), dest)), dest, product,
								BreadthFirstScheduler::new)
						.collect(Collectors.toList());

		// a→d: min(a→b→d = 6, a→c→d = 4) = 4
		Long shortestToD = answers.stream()
				.filter(p -> p._1.toString().contains("d"))
				.map(p -> p._2.get(COST))
				.min(Long::compareTo)
				.orElseThrow(() -> new AssertionError("no path to d"));
		assertThat(shortestToD).isEqualTo(4L);
	}

	@Test
	public void plainWeightedSolveRefusesTabledGoalsInsteadOfDroppingWeights() {
		// a tabled relation under solveEach (non-idempotent counting): the plain
		// table cannot thread weights through the tabling boundary, so instead of
		// silently returning wrong weights it must fail loudly
		Tabled<Unifiable<String>> rel = Tabling.define(x ->
				unify(x, lval("a")).or(unify(x, lval("b"))));
		Unifiable<String> out = lvar();
		Semiring<Measures> counting = Measures.product(COUNT);

		assertThatThrownBy(() ->
				Weights.solveEach(rel.apply(out), out, counting, BreadthFirstScheduler::new)
						.collect(Collectors.toList()))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("solveBounded");
	}
}
