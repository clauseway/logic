package org.clauseway.logic.tabling;

// ABOUTME: Recursion, constrained answers and values together: a tabled shortest path
// ABOUTME: whose legs are open only within a time window, without and with a cycle.

import static org.assertj.core.api.Assertions.assertThat;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.clauseway.functional.Nothing;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.functional.fibers.Scheduler;
import org.clauseway.functional.fibers.schedulers.BreadthFirstScheduler;
import org.clauseway.functional.fibers.schedulers.RandomizedScheduler;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.functional.tuples.Tuple3;
import org.clauseway.logic.finitedomain.FiniteDomain;
import org.clauseway.logic.finitedomain.Ints;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.solving.Row;
import org.clauseway.logic.unification.terms.Unifiable;
import org.junit.Test;

public class WeightedConstrainedRecursionTest {

	private static final Measure<Long> COST =
			Measure.of(WeightedConstrainedRecursionTest.class, "cost", Semirings.MIN_PLUS);

	private static final Integer[] ALL_DAY = {1, 2, 3, 4, 5, 6};
	private static final Integer[] MIDDAY = {3, 4};

	/** One leg: open only when the hour lies in its window, at its cost. */
	private static Goal leg(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour,
			String from, String to, long cost, Integer... window) {
		return unify(x, lval(from)).and(unify(y, lval(to)))
				.and(FiniteDomain.dom(hour, Ints.enumerated(window)))
				.and(COST.factor(cost));
	}

	/** a→b(1) and b→d(5) all day; a→c(2) and c→d(2) at midday only. */
	private static Goal legs(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour) {
		return leg(x, y, hour, "a", "b", 1L, ALL_DAY)
				.or(leg(x, y, hour, "b", "d", 5L, ALL_DAY))
				.or(leg(x, y, hour, "a", "c", 2L, MIDDAY))
				.or(leg(x, y, hour, "c", "d", 2L, MIDDAY));
	}

	/** The same network with d→a(1) all day, which closes a cycle. */
	private static Goal legsWithACycle(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour) {
		return legs(x, y, hour).or(leg(x, y, hour, "d", "a", 1L, ALL_DAY));
	}

	private interface Legs {
		Goal of(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour);
	}

	private static Tabled<Tuple3<Unifiable<String>, Unifiable<String>, Unifiable<Integer>>> route(Legs legs) {
		return Tabling.defineRecursive(self -> args -> args.apply((x, y, hour) ->
				legs.of(x, y, hour).or(Goal.defer(() -> {
					Unifiable<String> z = lvar();
					return legs.of(x, z, hour).and(self.apply(Tuple.of(z, y, hour)));
				}))));
	}

	/** The best cost from a for each "port@hour", one row per answer. */
	private static Map<String, Long> bestCosts(Legs legs, Function<Fiber<Nothing>, Scheduler<Nothing>> driver) {
		Unifiable<String> to = lvar();
		Unifiable<Integer> hour = lvar();
		return Query.of(route(legs).apply(Tuple.of(lval("a"), to, hour)))
				.weighted(COST)
				.on(driver)
				.select(to, hour).rows()
				.collect(Collectors.toMap(row -> row.get(to) + "@" + row.get(hour), row -> row.value(COST),
						(first, second) -> {
							throw new AssertionError("one answer in two rows");
						}, TreeMap::new));
	}

	private static Map<String, Long> expectedWithoutACycle() {
		Map<String, Long> expected = new TreeMap<>();
		for (int hour : ALL_DAY) {
			boolean midday = hour == 3 || hour == 4;
			expected.put("b@" + hour, 1L);
			// via b costs 6 all day; via c costs 4 and is open at midday only
			expected.put("d@" + hour, midday ? 4L : 6L);
			if (midday) {
				expected.put("c@" + hour, 2L);
			}
		}
		return expected;
	}

	private static Map<String, Long> expectedWithACycle() {
		Map<String, Long> expected = expectedWithoutACycle();
		for (int hour : ALL_DAY) {
			// back to a: one more leg at 1 on top of the best way to d
			expected.put("a@" + hour, expected.get("d@" + hour) + 1L);
		}
		return expected;
	}

	@Test
	public void theBestCostDependsOnTheHour() {
		assertThat(bestCosts(WeightedConstrainedRecursionTest::legs, BreadthFirstScheduler::new))
				.isEqualTo(expectedWithoutACycle());
	}

	@Test
	public void theAnswerHoldsItsRegionsEachAtItsOwnCost() {
		Unifiable<Integer> hour = lvar();
		Row row = Query.of(route(WeightedConstrainedRecursionTest::legs).apply(Tuple.of(lval("a"), lval("d"), hour)))
				.weighted(COST)
				.select(hour).raw().rows()
				.collect(Collectors.toList()).get(0);

		// all day at 6 via b, and the narrower midday at 4 via c: both are knowledge
		assertThat(row.getCondition().pieces().map(piece -> piece._2.get(COST)).toJavaList())
				.containsExactlyInAnyOrder(6L, 4L);
	}

	@Test
	public void aCycleTerminatesAndGoingRoundNeverImprovesACost() {
		assertThat(bestCosts(WeightedConstrainedRecursionTest::legsWithACycle, BreadthFirstScheduler::new))
				.isEqualTo(expectedWithACycle());
	}

	@Test
	public void theCostsAreTheSameUnderEverySchedule() {
		for (long seed = 0; seed < 20; seed++) {
			long s = seed;
			assertThat(bestCosts(WeightedConstrainedRecursionTest::legsWithACycle, f -> RandomizedScheduler.of(f, s)))
					.as("seed %d", s)
					.isEqualTo(expectedWithACycle());
		}
	}
}
