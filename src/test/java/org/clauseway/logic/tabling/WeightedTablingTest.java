package org.clauseway.logic.tabling;

// ABOUTME: Semiring tabling end to end: a recursive tabled path relation under
// ABOUTME: min-plus computes shortest costs — the answer cell folds by ⊕(min).

import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.solving.Row;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;
import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.finitedomain.Ints;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.finitedomain.FiniteDomain;
import org.clauseway.logic.tabling.Tabled;
import org.clauseway.logic.tabling.Tabling;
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

	// a weighted graph: a→b(1), b→d(5), a→c(2), c→d(2)
	private static Goal edge(Unifiable<String> x, Unifiable<String> y) {
		return unify(x, lval("a")).and(unify(y, lval("b"))).and(COST.factor(1L))
				.or(unify(x, lval("b")).and(unify(y, lval("d"))).and(COST.factor(5L)))
				.or(unify(x, lval("a")).and(unify(y, lval("c"))).and(COST.factor(2L)))
				.or(unify(x, lval("c")).and(unify(y, lval("d"))).and(COST.factor(2L)));
	}

	/** A region of x with the cost of proving it. */
	private static Goal within(Unifiable<Integer> x, long cost, Integer... values) {
		return FiniteDomain.dom(x, Ints.enumerated(values)).and(COST.factor(cost));
	}

	/** Every derivation's cost for each value of 1..3 the tabled goal admits, costs sorted. */
	private static Map<Integer, List<Long>> costsByValue(Function<Unifiable<Integer>, Goal> tabled) {
		Unifiable<Integer> out = lvar();
		Goal labelled = tabled.apply(out)
				.and(unify(out, lval(1)).or(unify(out, lval(2))).or(unify(out, lval(3))));
		return Query.of(labelled).weighted(COST).select(out).all().rows()
				.collect(Collectors.groupingBy(row -> row.get(out), TreeMap::new,
						Collectors.collectingAndThen(
								Collectors.mapping(row -> row.value(COST), Collectors.toList()),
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
	public void aPointInTwoPiecesReadsOnceAtTheBetterValue() {
		// 2 lies in [1,3] at 5 and in [2,3] at 1: two derivations, one row at the ⊕ of both
		Tabled<Tuple1<Unifiable<Integer>>> constrained =
				Tabling.define(args -> args.apply(x -> within(x, 5L, 1, 2, 3).or(within(x, 1L, 2, 3))));
		Unifiable<Integer> out = lvar();

		List<Long> costsAtTwo = Query.of(constrained.apply(Tuple.of(out)).and(unify(out, lval(2))))
				.weighted(COST).select(out).rows()
				.map(row -> row.value(COST))
				.collect(Collectors.toList());

		assertThat(costsAtTwo).containsExactly(1L);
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
						constrained.apply(Tuple.of(x)).and(COST.factor(2L))));

		assertThat(costsByValue(out -> onward.apply(Tuple.of(out))))
				.containsExactly(entry(1, asList(7L)), entry(2, asList(3L, 7L)), entry(3, asList(3L, 7L)));
	}

	@Test
	public void aTabledAnswerWithNoFactorHoldsAtOne() {
		Tabled<Unifiable<String>> rel = Tabling.define(x ->
				unify(x, lval("a")).or(unify(x, lval("b"))));
		Unifiable<String> out = lvar();

		List<Row> rows = Query.of(rel.apply(out)).weighted(COST).select(out).rows()
				.collect(Collectors.toList());

		assertThat(rows).hasSize(2);
		assertThat(rows).allMatch(row -> row.value(COST) == 0L);
	}

	@Test
	public void twoCallsOfOneEntryMultiplyItsValue() {
		// the second call consumes the entry the first one sealed
		Tabled<Tuple1<Unifiable<Integer>>> priced = Tabling.define(args -> args.apply(x ->
				unify(x, lval(1)).and(COST.factor(3L))));
		Unifiable<Integer> out = lvar();

		List<Row> rows = Query.of(priced.apply(Tuple.of(out)).and(priced.apply(Tuple.of(out))))
				.weighted(COST).select(out).all().rows()
				.collect(Collectors.toList());

		assertThat(rows).hasSize(1);
		assertThat(rows.get(0).value(COST)).isEqualTo(6L);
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

		// a→d: min(a→b→d = 6, a→c→d = 4) = 4
		Long shortestToD = Query.of(path.apply(Tuple.of(lval("a"), dest))).weighted(COST).select(dest).rows()
				.filter(row -> row.get(dest).equals("d"))
				.map(row -> row.value(COST))
				.findFirst()
				.orElseThrow(() -> new AssertionError("no path to d"));
		assertThat(shortestToD).isEqualTo(4L);
	}
}
