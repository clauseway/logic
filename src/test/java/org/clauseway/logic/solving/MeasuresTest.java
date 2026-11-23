package org.clauseway.logic.solving;

// ABOUTME: Measures' contract: values are kept per named measure, so one query can
// ABOUTME: compute two things over one ring; a factor for an unasked measure is inert.

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.List;
import java.util.stream.Collectors;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.fibers.schedulers.BreadthFirstScheduler;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.logic.weight.Weights;
import org.junit.Test;

public class MeasuresTest {

	private static final Measure<Long> COST = Measure.of(MeasuresTest.class, "cost", Semirings.MIN_PLUS);
	private static final Measure<Long> TIME = Measure.of(MeasuresTest.class, "time", Semirings.MIN_PLUS);
	private static final Measure<Long> ROUTES = Measure.of(MeasuresTest.class, "routes", Semirings.COUNTING);

	@Test
	public void twoMeasuresOverOneRingKeepSeparateValues() {
		BoundedSemiring<Measures> product = Measures.boundedProduct(COST, TIME);
		Measures cheapAndSlow = product.one().with(COST, 1L).with(TIME, 9L);
		Measures dearAndFast = product.one().with(COST, 5L).with(TIME, 2L);

		Measures best = product.plus(cheapAndSlow, dearAndFast);

		assertThat(best.get(COST)).isEqualTo(1L);
		assertThat(best.get(TIME)).isEqualTo(2L);
	}

	@Test
	public void aMeasureIsItsNamespaceAndName() {
		assertThat(Measure.of(MeasuresTest.class, "cost", Semirings.MIN_PLUS)).isEqualTo(COST);
		assertThat(Measure.of(MeasuresTest.class, "cost", Semirings.MIN_PLUS).hashCode()).isEqualTo(COST.hashCode());
		assertThat(Measure.of(Measures.class, "cost", Semirings.MIN_PLUS)).isNotEqualTo(COST);
		assertThat(TIME).isNotEqualTo(COST);
		assertThat(COST).hasToString("MeasuresTest.cost");
	}

	@Test
	public void aProductRefusesOneMeasureTwice() {
		Measure<Long> counted = Measure.of(MeasuresTest.class, "cost", Semirings.COUNTING);

		assertThatThrownBy(() -> Measures.product(COST, counted))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("MeasuresTest.cost");
	}

	@Test
	public void aBoundedProductRefusesAMeasureWhoseRingIsNotBounded() {
		assertThatThrownBy(() -> Measures.boundedProduct(COST, ROUTES))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("MeasuresTest.routes");
	}

	@Test
	public void measuresPrintTheirNamedValues() {
		assertThat(Measures.boundedProduct(COST, TIME).one().with(COST, 5L))
				.hasToString("{cost: 5, time: 0}");
	}

	@Test
	public void readingAMeasureTheProductDoesNotHoldIsRefused() {
		Measures costOnly = Measures.boundedProduct(COST).one();

		assertThatThrownBy(() -> costOnly.get(TIME))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("MeasuresTest.time");
	}

	@Test
	public void aFactorForAMeasureTheQueryDidNotAskForIsInert() {
		Unifiable<Integer> x = lvar();
		Goal goal = unify(x, lval(1)).and(Weights.factor(COST, 5L)).and(Weights.factor(TIME, 9L));

		List<Long> costs = Weights.solveBounded(goal, x, Measures.boundedProduct(COST), BreadthFirstScheduler::new)
				.map(answer -> answer._2.get(COST))
				.collect(Collectors.toList());

		assertThat(costs).containsExactly(5L);
	}
}
