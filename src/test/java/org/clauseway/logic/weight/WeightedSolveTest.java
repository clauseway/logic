package org.clauseway.logic.weight;

// ABOUTME: Weighted inference without tabling: factor multiplies along a derivation,
// ABOUTME: and the derivation reading streams each branch with its own value, lazily.

import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;
import static org.assertj.core.api.Assertions.assertThat;

import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Logic;
import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.solving.Row;
import org.clauseway.logic.unification.structures.LList;
import org.clauseway.logic.unification.terms.Unifiable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

public class WeightedSolveTest {

	private static final Measure<Long> COST = Measure.of(WeightedSolveTest.class, "cost", Semirings.MIN_PLUS);

	@Test
	public void everyDerivationIsDeliveredThroughIterator() {
		// the iterator adapter calls tryAdvance one element at a time; answers
		// buffered at engine completion must survive that path, not only forEach
		Unifiable<Integer> x = lvar();
		Goal query = unify(x, lval(1)).or(unify(x, lval(2))).or(unify(x, lval(3)))
				.or(unify(x, lval(4))).or(unify(x, lval(5)));
		Iterator<Row> it = Query.of(query).weighted(COST).select(x).all().rows().iterator();
		List<Integer> seen = new ArrayList<>();
		while (it.hasNext()) {
			seen.add(it.next().get(x));
		}
		assertThat(seen).containsExactlyInAnyOrder(1, 2, 3, 4, 5);
	}

	@Test
	public void perDerivationValuesRevealWhichBranchIsCheapest() {
		// two routes A→D: via B (1+5=6) and via C (2+2=4)
		Unifiable<String> mid = lvar();

		Goal viaB = unify(mid, lval("B"))
				.and(Weights.factor(COST, 1L)).and(Weights.factor(COST, 5L));
		Goal viaC = unify(mid, lval("C"))
				.and(Weights.factor(COST, 2L)).and(Weights.factor(COST, 2L));

		List<Row> rows = Query.of(viaB.or(viaC)).weighted(COST).select(mid).all().rows()
				.collect(Collectors.toList());

		assertThat(rows).hasSize(2);
		assertThat(rows).extracting(row -> row.value(COST))
				.containsExactlyInAnyOrder(6L, 4L);

		Row cheapest = rows.stream()
				.min(Comparator.comparingLong(row -> row.value(COST)))
				.get();
		assertThat(cheapest.value(COST)).isEqualTo(4L);
		assertThat(cheapest.get(mid)).isEqualTo("C");
	}

	@Test
	public void theDerivationReadingIsLazyOverAnInfiniteGenerator() {
		// appendo with all-fresh args generates infinitely many answers; limit must
		// drive the engine only far enough, not hang draining the whole search.
		// Proves the weighted derivation reading streams like a plain solve.
		Unifiable<LList<Integer>> lst = lvar();
		Unifiable<LList<Integer>> x = lvar();
		Unifiable<LList<Integer>> res = lvar();

		List<Row> first = Query.of(Logic.appendo(lst, x, res).and(Weights.factor(COST, 1L)))
				.weighted(COST).select(res).all().rows()
				.limit(5)
				.collect(Collectors.toList());

		assertThat(first).hasSize(5);
		assertThat(first).allMatch(row -> row.value(COST) == 1L);
	}
}
