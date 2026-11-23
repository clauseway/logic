package org.clauseway.logic.weight;

// ABOUTME: The query's output under a bounded ring: select folds each answer's value
// ABOUTME: per row, all() keeps one row per derivation, and a row states its value.

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.List;
import java.util.stream.Collectors;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.functional.tuples.Tuple1;
import org.clauseway.logic.finitedomain.FiniteDomain;
import org.clauseway.logic.finitedomain.Ints;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.solving.Row;
import org.clauseway.logic.tabling.Tabled;
import org.clauseway.logic.tabling.Tabling;
import org.clauseway.logic.unification.terms.Unifiable;
import org.junit.Test;

public class WeightedSelectionTest {

	private static final BoundedSemiring<SemiringStore> COST = SemiringStore.boundedProduct(Semirings.MIN_PLUS);

	/** A region of x with the cost of proving it. */
	private static Goal within(Unifiable<Integer> x, long cost, Integer... values) {
		return FiniteDomain.dom(x, Ints.enumerated(values)).and(Weights.factor(Semirings.MIN_PLUS, cost));
	}

	/** {2,3} at cost 1 inside {1,2,3} at cost 5, behind a tabled call. */
	private static Goal overlapping(Unifiable<Integer> out) {
		Tabled<Tuple1<Unifiable<Integer>>> constrained =
				Tabling.define(args -> args.apply(x -> within(x, 5L, 1, 2, 3).or(within(x, 1L, 2, 3))));
		return constrained.apply(Tuple.of(out));
	}

	private static String valued(Row row, Unifiable<Integer> out) {
		return row.get(out) + " at " + row.value(Semirings.MIN_PLUS);
	}

	@Test
	public void selectStatesEachAnswerOnceAtItsBestValue() {
		Unifiable<Integer> out = lvar();

		List<String> rows = Query.of(overlapping(out)).weighted(COST).select(out).rows()
				.map(row -> valued(row, out))
				.collect(Collectors.toList());

		assertThat(rows).containsExactlyInAnyOrder("1 at 5", "2 at 1", "3 at 1");
	}

	@Test
	public void allStatesEachDerivationAtItsOwnValue() {
		Unifiable<Integer> out = lvar();

		List<String> rows = Query.of(overlapping(out)).weighted(COST).select(out).all().rows()
				.map(row -> valued(row, out))
				.collect(Collectors.toList());

		assertThat(rows).containsExactlyInAnyOrder("1 at 5", "2 at 5", "3 at 5", "2 at 1", "3 at 1");
	}

	@Test
	public void aGroundAnswerDerivedTwiceKeepsTheBetterValue() {
		Unifiable<String> out = lvar();
		Goal twice = unify(out, lval("a")).and(Weights.factor(Semirings.MIN_PLUS, 7L))
				.or(unify(out, lval("a")).and(Weights.factor(Semirings.MIN_PLUS, 3L)));

		List<Long> costs = Query.of(twice).weighted(COST).select(out).rows()
				.map(row -> row.value(Semirings.MIN_PLUS))
				.collect(Collectors.toList());

		assertThat(costs).containsExactly(3L);
	}

	@Test
	public void theRawReadingKeepsARegionThatIsNarrowerAndBetter() {
		Unifiable<Integer> out = lvar();

		List<Row> rows = Query.of(overlapping(out)).weighted(COST).select(out).raw().rows()
				.collect(Collectors.toList());

		assertThat(rows).hasSize(1);
		assertThat(rows.get(0).toString())
				.contains("[1 … 3] @ [5]")
				.contains("[2 … 3] @ [1]");
		assertThatThrownBy(() -> rows.get(0).value(Semirings.MIN_PLUS))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("different values");
	}

	@Test
	public void aRowOfAPlainQueryHasNoValue() {
		Unifiable<String> out = lvar();
		Row row = Query.of(unify(out, lval("a"))).select(out).rows().findFirst().get();

		assertThatThrownBy(() -> row.value(Semirings.MIN_PLUS))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("no value");
		assertThat(row.toString()).isEqualTo("(" + out + ": {a})");
	}
}
