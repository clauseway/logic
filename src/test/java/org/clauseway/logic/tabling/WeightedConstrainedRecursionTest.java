package org.clauseway.logic.tabling;

// ABOUTME: Recursion, constrained answers and values together: a tabled shortest path
// ABOUTME: whose legs are open only within a time window, without and with a cycle.

import static org.assertj.core.api.Assertions.assertThat;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.nogoods.Exclusion.exclude;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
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
import org.clauseway.logic.finitedomain.Domain;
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

	private static final int[] HOURS = {1, 2, 3, 4, 5, 6};
	private static final Domain<Integer> ALL_DAY = Ints.enumerated(1, 2, 3, 4, 5, 6);
	private static final Domain<Integer> MIDDAY = Ints.enumerated(3, 4);

	/** One leg: open only when the hour lies in its window, at its cost. */
	private static Goal leg(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour,
			String from, String to, long cost, Domain<Integer> window) {
		return unify(x, lval(from)).and(unify(y, lval(to)))
				.and(FiniteDomain.dom(hour, window))
				.and(COST.factor(cost));
	}

	/** a→b(1) and b→d(5) all day; a→c(2) and c→d(2) at midday only. */
	private static Goal legs(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour) {
		return network(x, y, hour, ALL_DAY, MIDDAY);
	}

	private static Goal network(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour,
			Domain<Integer> allDay, Domain<Integer> midday) {
		return leg(x, y, hour, "a", "b", 1L, allDay)
				.or(leg(x, y, hour, "b", "d", 5L, allDay))
				.or(leg(x, y, hour, "a", "c", 2L, midday))
				.or(leg(x, y, hour, "c", "d", 2L, midday));
	}

	/** The same network with its windows stated as intervals. */
	private static Goal legsOverIntervals(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour) {
		return network(x, y, hour, Ints.interval(1, 6), Ints.interval(3, 4));
	}

	/** The same network with d→a(1) all day, which closes a cycle. */
	private static Goal legsWithACycle(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour) {
		return legs(x, y, hour).or(leg(x, y, hour, "d", "a", 1L, ALL_DAY));
	}

	/** a→b(1) and b→d(5) always; a→c(2) always, c→d(2) at every hour but 3. */
	private static Goal legsWithAClosedHour(Unifiable<String> x, Unifiable<String> y, Unifiable<Integer> hour) {
		return unify(x, lval("a")).and(unify(y, lval("b"))).and(COST.factor(1L))
				.or(unify(x, lval("b")).and(unify(y, lval("d"))).and(COST.factor(5L)))
				.or(unify(x, lval("a")).and(unify(y, lval("c"))).and(COST.factor(2L)))
				.or(unify(x, lval("c")).and(unify(y, lval("d"))).and(exclude(hour.unifies(3)))
						.and(COST.factor(2L)));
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

	/** The same rule with the recursive call first: the hour is narrowed only after it. */
	private static Tabled<Tuple3<Unifiable<String>, Unifiable<String>, Unifiable<Integer>>> routeCallingFirst(
			Legs legs) {
		return Tabling.defineRecursive(self -> args -> args.apply((x, y, hour) ->
				legs.of(x, y, hour).or(Goal.defer(() -> {
					Unifiable<String> z = lvar();
					return self.apply(Tuple.of(z, y, hour)).and(legs.of(x, z, hour));
				}))));
	}

	/** The best cost from a for each "port@hour", one row per answer. */
	private static Map<String, Long> bestCosts(Legs legs, Function<Fiber<Nothing>, Scheduler<Nothing>> driver) {
		return bestCosts(route(legs), "a", driver);
	}

	private static Map<String, Long> bestCosts(
			Tabled<Tuple3<Unifiable<String>, Unifiable<String>, Unifiable<Integer>>> route, String from,
			Function<Fiber<Nothing>, Scheduler<Nothing>> driver) {
		Unifiable<String> to = lvar();
		Unifiable<Integer> hour = lvar();
		return Query.of(route.apply(Tuple.of(lval(from), to, hour)))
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
		for (int hour : HOURS) {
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
		for (int hour : HOURS) {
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

	@Test
	public void theCostsDoNotDependOnWhichRegionArrivesFirst() {
		// without the cycle, too: the wide dear region and the narrow cheap one in either order
		for (long seed = 0; seed < 20; seed++) {
			long s = seed;
			assertThat(bestCosts(WeightedConstrainedRecursionTest::legs, f -> RandomizedScheduler.of(f, s)))
					.as("seed %d", s)
					.isEqualTo(expectedWithoutACycle());
			Unifiable<Integer> hour = lvar();
			Row row = Query.of(route(WeightedConstrainedRecursionTest::legs)
							.apply(Tuple.of(lval("a"), lval("d"), hour)))
					.weighted(COST)
					.on(f -> RandomizedScheduler.of(f, s))
					.select(hour).raw().rows()
					.collect(Collectors.toList()).get(0);
			assertThat(row.getCondition().pieces().map(piece -> piece._2.get(COST)).toJavaList())
					.as("seed %d", s)
					.containsExactlyInAnyOrder(6L, 4L);
		}
	}

	@Test
	public void windowsStatedAsIntervalsGiveTheSameCosts() {
		assertThat(bestCosts(WeightedConstrainedRecursionTest::legsOverIntervals, BreadthFirstScheduler::new))
				.isEqualTo(expectedWithoutACycle());
	}

	@Test
	public void aRuleThatNarrowsTheHourAfterTheRecursiveCallGivesTheSameCosts() {
		assertThat(bestCosts(routeCallingFirst(WeightedConstrainedRecursionTest::legsWithACycle), "a",
				BreadthFirstScheduler::new))
				.isEqualTo(expectedWithACycle());
	}

	@Test
	public void aLegClosedAtOneHourLeavesTheDearerWayForThatHour() {
		Tabled<Tuple3<Unifiable<String>, Unifiable<String>, Unifiable<Integer>>> route =
				route(WeightedConstrainedRecursionTest::legsWithAClosedHour);
		Unifiable<Integer> hour = lvar();

		// the answer for d: 6 via b whatever the hour, 4 via c unless the hour is 3
		Row open = Query.of(route.apply(Tuple.of(lval("a"), lval("d"), hour)))
				.weighted(COST).select(hour).raw().rows()
				.collect(Collectors.toList()).get(0);
		assertThat(open.getCondition().pieces().map(piece -> piece._2.get(COST)).toJavaList())
				.containsExactlyInAnyOrder(6L, 4L);

		assertThat(costToDAt(route, 3)).isEqualTo(6L);
		assertThat(costToDAt(route, 5)).isEqualTo(4L);
	}

	private static long costToDAt(Tabled<Tuple3<Unifiable<String>, Unifiable<String>, Unifiable<Integer>>> route,
			int at) {
		Unifiable<Integer> hour = lvar();
		List<Row> rows = Query.of(route.apply(Tuple.of(lval("a"), lval("d"), hour)).and(hour.unifies(at)))
				.weighted(COST).select(hour).rows()
				.collect(Collectors.toList());
		assertThat(rows).hasSize(1);
		return rows.get(0).value(COST);
	}

	/** One leg of a generated network. */
	private static final class Leg {
		final int from;
		final int to;
		final long cost;
		final Set<Integer> hours;

		Leg(int from, int to, long cost, Set<Integer> hours) {
			this.from = from;
			this.to = to;
			this.cost = cost;
			this.hours = hours;
		}
	}

	private static List<Leg> generated(Random random, int ports, int legs, int hours) {
		List<Leg> network = new ArrayList<>();
		for (int i = 0; i < legs; i++) {
			Set<Integer> open = new TreeSet<>();
			for (int hour = 1; hour <= hours; hour++) {
				if (random.nextBoolean()) {
					open.add(hour);
				}
			}
			if (open.isEmpty()) {
				open.add(1 + random.nextInt(hours));
			}
			network.add(new Leg(random.nextInt(ports), random.nextInt(ports), 1 + random.nextInt(9), open));
		}
		return network;
	}

	private static Goal asGoal(List<Leg> network, Unifiable<String> x, Unifiable<String> y,
			Unifiable<Integer> hour) {
		Goal goal = Goal.failure();
		for (Leg leg : network) {
			goal = goal.or(leg(x, y, hour, "n" + leg.from, "n" + leg.to, leg.cost,
					Ints.enumerated(leg.hours.toArray(new Integer[0]))));
		}
		return goal;
	}

	/** Worked out in Java, hour by hour: the cheapest way from port 0 over at least one leg open at that hour. */
	private static Map<String, Long> cheapestByHour(List<Leg> network, int ports, int hours) {
		Map<String, Long> expected = new TreeMap<>();
		for (int hour = 1; hour <= hours; hour++) {
			long[] reach = new long[ports];
			Arrays.fill(reach, Long.MAX_VALUE);
			reach[0] = 0L;
			for (int round = 0; round < ports; round++) {
				for (Leg leg : network) {
					if (leg.hours.contains(hour) && reach[leg.from] != Long.MAX_VALUE) {
						reach[leg.to] = Math.min(reach[leg.to], reach[leg.from] + leg.cost);
					}
				}
			}
			for (Leg leg : network) {
				if (leg.hours.contains(hour) && reach[leg.from] != Long.MAX_VALUE) {
					expected.merge("n" + leg.to + "@" + hour, reach[leg.from] + leg.cost, Math::min);
				}
			}
		}
		return expected;
	}

	@Test
	public void generatedNetworksAgreeWithCostsWorkedOutHourByHour() {
		for (long seed = 0; seed < 25; seed++) {
			List<Leg> network = generated(new Random(seed), 7, 14, 4);

			Map<String, Long> costs = bestCosts(route((x, y, hour) -> asGoal(network, x, y, hour)), "n0",
					BreadthFirstScheduler::new);

			assertThat(costs).as("seed %d", seed).isEqualTo(cheapestByHour(network, 7, 4));
		}
	}
}
