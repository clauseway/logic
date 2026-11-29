package org.clauseway.logic.tabling;

// ABOUTME: A total over routes asked of the model: the ports a route passes are a column, so each
// ABOUTME: route is its own answer, and the count and the chance total are folds over distinct answers.

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.goals.Logic.project;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Value;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.functional.tuples.Tuple4;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.terms.Unifiable;
import org.junit.Test;

public class RouteTotalsTest {

	/** A leg between two ports, with the chance that a shipment at its start takes it. */
	@Value
	private static class Leg {
		String from;
		String to;
		double chance;
	}

	/** A route as it is read: the ports it passes, in order, and its chance. */
	@Value
	private static class Route {
		List<String> ports;
		double chance;
	}

	// a→b→d at 0.5 × 0.4, a→c→d at 0.5 × 1.0
	private static final List<Leg> WITHOUT_A_CYCLE = asList(
			new Leg("a", "b", 0.5), new Leg("a", "c", 0.5), new Leg("b", "d", 0.4), new Leg("c", "d", 1.0));

	// the leg c→a closes a cycle, and b→c gives a third way to d
	private static final List<Leg> WITH_A_CYCLE = asList(
			new Leg("a", "b", 0.5), new Leg("a", "c", 0.5), new Leg("b", "d", 0.4), new Leg("b", "c", 0.6),
			new Leg("c", "d", 0.5), new Leg("c", "a", 0.5));

	private static final BiPredicate<List<String>, String> ANY_PORT = (passed, port) -> true;

	private static final BiPredicate<List<String>, String> NO_PORT_TWICE = (passed, port) -> !passed.contains(port);

	private static Goal leg(List<Leg> legs, Unifiable<String> from, Unifiable<String> to, Unifiable<Double> chance) {
		return legs.stream()
				.<Goal> map(leg -> unify(from, lval(leg.getFrom()))
						.and(unify(to, lval(leg.getTo())))
						.and(unify(chance, lval(leg.getChance()))))
				.reduce(Goal::or)
				.orElseGet(Goal::failure);
	}

	/**
	 * route(from, to, ports, chance): one leg, or a route extended by one leg
	 * to a port that {@code mayFollow} admits after the ports passed so far.
	 * Asked with {@code from} bound.
	 */
	private static Tabled<Tuple4<Unifiable<String>, Unifiable<String>, Unifiable<List<String>>, Unifiable<Double>>> route(
			List<Leg> legs, BiPredicate<List<String>, String> mayFollow) {
		return Tabling.defineRecursive(self -> args -> args.apply((from, to, ports, chance) ->
				leg(legs, from, to, chance)
						.and(project(from, to, (start, end) -> unify(ports, lval(asList(start, end)))))
						.or(Goal.defer(() -> {
							Unifiable<String> via = lvar();
							Unifiable<List<String>> passed = lvar();
							Unifiable<Double> before = lvar();
							Unifiable<Double> last = lvar();
							return self.apply(Tuple.of(from, via, passed, before))
									.and(leg(legs, via, to, last))
									.and(project(passed, to, before, last, (soFar, port, earlier, onLeg) ->
											mayFollow.test(soFar, port)
													? unify(ports, lval(extended(soFar, port)))
															.and(unify(chance, lval(earlier * onLeg)))
													: Goal.failure()));
						}))));
	}

	private static List<String> extended(List<String> passed, String port) {
		return Stream.concat(passed.stream(), Stream.of(port)).collect(Collectors.toList());
	}

	/** The routes from a to d, each read once from the rule's answers. */
	private static List<Route> routesFromAToD(List<Leg> legs, BiPredicate<List<String>, String> mayFollow) {
		Unifiable<String> to = lvar();
		Unifiable<List<String>> ports = lvar();
		Unifiable<Double> chance = lvar();
		return Query.of(route(legs, mayFollow).apply(Tuple.of(lval("a"), to, ports, chance)))
				.select(to, ports, chance).rows()
				.filter(row -> row.get(to).equals("d"))
				.map(row -> new Route(row.get(ports), row.get(chance)))
				.collect(Collectors.toList());
	}

	private static double totalChance(List<Route> routes) {
		return routes.stream().mapToDouble(Route::getChance).sum();
	}

	@Test(timeout = 5000)
	public void withoutACycleEachRouteIsAnAnswerAndTheTotalsFoldOverThem() {
		List<Route> routes = routesFromAToD(WITHOUT_A_CYCLE, ANY_PORT);

		assertThat(routes).extracting(Route::getPorts)
				.containsExactlyInAnyOrder(asList("a", "b", "d"), asList("a", "c", "d"));
		assertThat(totalChance(routes)).isCloseTo(0.7, within(1e-9));
	}

	@Test(timeout = 5000)
	public void aLegStatedTwiceIsStillOneRoute() {
		// two proofs of a→b give two derivations of the route through b and one answer
		List<Leg> statedTwice = Stream.concat(WITHOUT_A_CYCLE.stream(), Stream.of(new Leg("a", "b", 0.5)))
				.collect(Collectors.toList());

		List<Route> routes = routesFromAToD(statedTwice, ANY_PORT);

		assertThat(routes).hasSize(2);
		assertThat(totalChance(routes)).isCloseTo(0.7, within(1e-9));
	}

	@Test(timeout = 5000)
	public void withACycleTheTotalsAreFiniteOnceARoutePassesNoPortTwice() {
		List<Route> routes = routesFromAToD(WITH_A_CYCLE, NO_PORT_TWICE);

		assertThat(routes).extracting(Route::getPorts)
				.containsExactlyInAnyOrder(asList("a", "b", "d"), asList("a", "c", "d"), asList("a", "b", "c", "d"));
		assertThat(totalChance(routes)).isCloseTo(0.6, within(1e-9));
	}
}
