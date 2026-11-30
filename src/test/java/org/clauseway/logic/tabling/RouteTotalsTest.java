package org.clauseway.logic.tabling;

// ABOUTME: A total over routes asked of the model: the ports a route passes are a column, so each
// ABOUTME: route is its own answer, and the count and the chance total are folds over distinct answers.

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.goals.Logic.distincto;
import static org.clauseway.logic.goals.Logic.project;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Value;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.functional.tuples.Tuple4;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.structures.LList;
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

	private static Goal leg(List<Leg> legs, Unifiable<String> from, Unifiable<String> to, Unifiable<Double> chance) {
		return legs.stream()
				.<Goal> map(leg -> unify(from, lval(leg.getFrom()))
						.and(unify(to, lval(leg.getTo())))
						.and(unify(chance, lval(leg.getChance()))))
				.reduce(Goal::or)
				.orElseGet(Goal::failure);
	}

	/**
	 * route(from, to, ports, chance): one leg, or one leg and then a route
	 * from where it ends. The ports are a list and no route passes a port
	 * twice, which is what keeps the routes finite when the legs form a
	 * cycle. Asked with {@code from} bound.
	 */
	private static Tabled<Tuple4<Unifiable<String>, Unifiable<String>, Unifiable<LList<String>>, Unifiable<Double>>> route(
			List<Leg> legs) {
		return Tabling.defineRecursive(self -> args -> args.apply((from, to, ports, chance) ->
				leg(legs, from, to, chance)
						.and(unify(ports, LList.ofAll(from, to)))
						.or(Goal.defer(() -> {
							Unifiable<String> next = lvar();
							Unifiable<LList<String>> onward = lvar();
							Unifiable<Double> first = lvar();
							Unifiable<Double> rest = lvar();
							return leg(legs, from, next, first)
									.and(self.apply(Tuple.of(next, to, onward, rest)))
									.and(unify(ports, LList.of(from, onward)))
									.and(distincto(ports))
									.and(project(first, rest, (onLeg, after) -> unify(chance, lval(onLeg * after))));
						}))));
	}

	/** The routes from a to d, each read once from the rule's answers. */
	private static List<Route> routesFromAToD(List<Leg> legs) {
		Unifiable<String> to = lvar();
		Unifiable<LList<String>> ports = lvar();
		Unifiable<Double> chance = lvar();
		return Query.of(route(legs).apply(Tuple.of(lval("a"), to, ports, chance)))
				.select(to, ports, chance).rows()
				.filter(row -> row.get(to).equals("d"))
				.map(row -> new Route(row.get(ports).toValueStream().collect(Collectors.toList()), row.get(chance)))
				.collect(Collectors.toList());
	}

	private static double totalChance(List<Route> routes) {
		return routes.stream().mapToDouble(Route::getChance).sum();
	}

	@Test(timeout = 5000)
	public void withoutACycleEachRouteIsAnAnswerAndTheTotalsFoldOverThem() {
		List<Route> routes = routesFromAToD(WITHOUT_A_CYCLE);

		assertThat(routes).extracting(Route::getPorts)
				.containsExactlyInAnyOrder(asList("a", "b", "d"), asList("a", "c", "d"));
		assertThat(totalChance(routes)).isCloseTo(0.7, within(1e-9));
	}

	@Test(timeout = 5000)
	public void aLegStatedTwiceIsStillOneRoute() {
		// two proofs of a→b give two derivations of the route through b and one answer
		List<Leg> statedTwice = Stream.concat(WITHOUT_A_CYCLE.stream(), Stream.of(new Leg("a", "b", 0.5)))
				.collect(Collectors.toList());

		List<Route> routes = routesFromAToD(statedTwice);

		assertThat(routes).hasSize(2);
		assertThat(totalChance(routes)).isCloseTo(0.7, within(1e-9));
	}

	@Test(timeout = 5000)
	public void withACycleTheTotalsAreFiniteOnceARoutePassesNoPortTwice() {
		List<Route> routes = routesFromAToD(WITH_A_CYCLE);

		assertThat(routes).extracting(Route::getPorts)
				.containsExactlyInAnyOrder(asList("a", "b", "d"), asList("a", "c", "d"), asList("a", "b", "c", "d"));
		assertThat(totalChance(routes)).isCloseTo(0.6, within(1e-9));
	}
}
