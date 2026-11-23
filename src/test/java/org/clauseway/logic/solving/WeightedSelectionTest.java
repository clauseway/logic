package org.clauseway.logic.solving;

// ABOUTME: A weighted query's output: one row per answer at its best value, one per
// ABOUTME: derivation under all(), regions with their values under raw().

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.List;
import java.util.stream.Collectors;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.functional.tuples.Tuple1;
import org.clauseway.logic.finitedomain.FiniteDomain;
import org.clauseway.logic.finitedomain.Ints;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.tabling.Tabled;
import org.clauseway.logic.tabling.Tabling;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.logic.weight.Weights;
import org.junit.Test;

public class WeightedSelectionTest {

	private static final Measure<Long> COST = Measure.of(WeightedSelectionTest.class, "cost", Semirings.MIN_PLUS);
	private static final Measure<Long> TIME = Measure.of(WeightedSelectionTest.class, "time", Semirings.MIN_PLUS);

	/** x is `value`, proven at `cost` and `time`. */
	private static Goal is(Unifiable<Integer> x, int value, long cost, long time) {
		return unify(x, lval(value)).and(Weights.factor(COST, cost)).and(Weights.factor(TIME, time));
	}

	/** A region of x with the cost of proving it. */
	private static Goal within(Unifiable<Integer> x, long cost, Integer... values) {
		return FiniteDomain.dom(x, Ints.enumerated(values)).and(Weights.factor(COST, cost));
	}

	private static List<String> rendered(Selection<Row> selection) {
		return selection.rows().map(Row::toString).sorted().collect(Collectors.toList());
	}

	@Test
	public void anAnswerProvenTwiceIsOneRowAtItsBestValue() {
		Unifiable<Integer> x = lvar();
		Goal goal = is(x, 1, 5L, 2L).or(is(x, 1, 1L, 9L)).or(is(x, 2, 7L, 7L));

		List<Row> rows = Query.of(goal).weighted(COST).select(x).rows().collect(Collectors.toList());

		assertThat(rows).extracting(row -> row.get(x)).containsExactly(1, 2);
		assertThat(rows).extracting(row -> row.value(COST)).containsExactly(1L, 7L);
	}

	@Test
	public void allKeepsOneRowPerDerivationWithItsOwnValue() {
		Unifiable<Integer> x = lvar();
		Goal goal = is(x, 1, 5L, 2L).or(is(x, 1, 1L, 9L));

		List<Long> costs = Query.of(goal).weighted(COST).select(x).all().rows()
				.map(row -> row.value(COST))
				.sorted()
				.collect(Collectors.toList());

		assertThat(costs).containsExactly(1L, 5L);
	}

	@Test
	public void twoMeasuresOverOneRingAreFoldedEachOnItsOwn() {
		Unifiable<Integer> x = lvar();
		Goal goal = is(x, 1, 5L, 2L).or(is(x, 1, 1L, 9L));

		Row row = Query.of(goal).weighted(COST, TIME).select(x).rows().collect(Collectors.toList()).get(0);

		// the cheapest proof and the fastest proof are two different proofs
		assertThat(row.value(COST)).isEqualTo(1L);
		assertThat(row.value(TIME)).isEqualTo(2L);
	}

	@Test
	public void aRowStatesItsValues() {
		Unifiable<Integer> x = lvar();
		Goal goal = is(x, 1, 5L, 2L).or(is(x, 1, 1L, 9L));

		assertThat(rendered(Query.of(goal).weighted(COST, TIME).select(x)))
				.containsExactly("(" + x + ": {1}) {cost: 1, time: 2}");
		assertThat(rendered(Query.of(goal).select(x)))
				.containsExactly("(" + x + ": {1})");
	}

	@Test
	public void overlappingRegionsFoldToTheBetterValueWhereTheyOverlap() {
		// [2,3] at 1 lies inside [1,3] at 5: the overlap is worth 1, the rest 5
		Tabled<Tuple1<Unifiable<Integer>>> constrained =
				Tabling.define(args -> args.apply(x -> within(x, 5L, 1, 2, 3).or(within(x, 1L, 2, 3))));
		Unifiable<Integer> x = lvar();

		List<Row> rows = Query.of(constrained.apply(Tuple.of(x))).weighted(COST).select(x).rows()
				.sorted(java.util.Comparator.comparing((Row row) -> row.get(x)))
				.collect(Collectors.toList());

		assertThat(rows).extracting(row -> row.get(x)).containsExactly(1, 2, 3);
		assertThat(rows).extracting(row -> row.value(COST)).containsExactly(5L, 1L, 1L);
	}

	@Test
	public void rawKeepsTheRegionsWithTheirValues() {
		Unifiable<Integer> x = lvar();
		Goal goal = within(x, 5L, 1, 2, 3).or(within(x, 1L, 2, 3));

		List<Row> rows = Query.of(goal).weighted(COST).select(x).raw().rows().collect(Collectors.toList());

		assertThat(rows).hasSize(1);
		assertThat(rows.get(0).getCondition().pieces().map(piece -> piece._2.get(COST)))
				.containsExactly(5L, 1L);
	}

	@Test
	public void aRowWhoseRegionsDifferInValueRefusesToNameOne() {
		Unifiable<Integer> x = lvar();
		Goal goal = within(x, 5L, 1, 2, 3).or(within(x, 1L, 2, 3));
		Row row = Query.of(goal).weighted(COST).select(x).raw().rows().collect(Collectors.toList()).get(0);

		assertThatThrownBy(() -> row.value(COST))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("WeightedSelectionTest.cost")
				.hasMessageContaining(row.toString());
	}

	@Test
	public void aMeasureTheQueryDidNotAskForIsRefused() {
		Unifiable<Integer> x = lvar();
		Goal goal = is(x, 1, 5L, 2L);

		Row weighted = Query.of(goal).weighted(COST).select(x).rows().collect(Collectors.toList()).get(0);
		Row plain = Query.of(goal).select(x).rows().collect(Collectors.toList()).get(0);

		assertThatThrownBy(() -> weighted.value(TIME))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("WeightedSelectionTest.time");
		assertThatThrownBy(() -> plain.value(COST))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("WeightedSelectionTest.cost");
	}
}
