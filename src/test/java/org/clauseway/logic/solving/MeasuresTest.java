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
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.unification.terms.Unifiable;
import org.junit.Test;

public class MeasuresTest {

	private static final Measure<Long> COST = Measure.of(MeasuresTest.class, "cost", Semirings.MIN_PLUS);
	private static final Measure<Long> TIME = Measure.of(MeasuresTest.class, "time", Semirings.MIN_PLUS);

	@Test
	public void twoMeasuresOverOneRingKeepSeparateValues() {
		Measures product = Measures.of(COST, TIME);
		Measures cheapAndSlow = product.one().with(COST, 1L).with(TIME, 9L);
		Measures dearAndFast = product.one().with(COST, 5L).with(TIME, 2L);

		Measures best = cheapAndSlow.plus(dearAndFast);

		assertThat(best.get(COST)).isEqualTo(1L);
		assertThat(best.get(TIME)).isEqualTo(2L);
	}

	@Test
	public void aValueIsTakenIntoThePackagesRunningValueMeasureByMeasure() {
		Measures product = Measures.of(COST, TIME);
		Knowledge running = Knowledge.empty().putStore(product.one().with(COST, 1L).with(TIME, 9L));

		Knowledge taken = product.one().with(COST, 5L).with(TIME, 2L).takenInto(running);

		Measures after = (Measures) taken.getStores().get(Measures.class).get();
		assertThat(after.get(COST)).isEqualTo(6L);
		assertThat(after.get(TIME)).isEqualTo(11L);
	}

	@Test
	public void aValueTakenIntoAPackageThatComputesNothingLeavesItAsItIs() {
		Measures value = Measures.of(COST).one().with(COST, 5L);

		assertThat(value.takenInto(Knowledge.empty())).isEqualTo(Knowledge.empty());
	}

	@Test
	public void aMeasureTheRunningValueDoesNotHoldIsLeftOut() {
		Knowledge running = Knowledge.empty().putStore(Measures.of(COST).one().with(COST, 1L));

		Knowledge taken = Measures.of(COST, TIME).one().with(COST, 5L).with(TIME, 2L).takenInto(running);

		Measures after = (Measures) taken.getStores().get(Measures.class).get();
		assertThat(after.get(COST)).isEqualTo(6L);
		assertThat(after.holds(TIME)).isFalse();
	}

	@Test
	public void aMeasureTheArrivingValueDoesNotHoldStaysAsItWas() {
		Knowledge running = Knowledge.empty()
				.putStore(Measures.of(COST, TIME).one().with(COST, 1L).with(TIME, 9L));

		Knowledge taken = Measures.of(COST).one().with(COST, 5L).takenInto(running);

		Measures after = (Measures) taken.getStores().get(Measures.class).get();
		assertThat(after.get(COST)).isEqualTo(6L);
		assertThat(after.get(TIME)).isEqualTo(9L);
	}

	@Test
	public void oneHoldsTheSameMeasuresEachAtItsBestValue() {
		Measures product = Measures.of(COST, TIME);

		assertThat(product.one().with(COST, 5L).with(TIME, 2L).one()).isEqualTo(product.one());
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
		Measure<Boolean> sameName = Measure.of(MeasuresTest.class, "cost", Semirings.BOOLEAN);

		assertThatThrownBy(() -> Measures.of(COST, sameName))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("MeasuresTest.cost");
	}

	@Test
	public void measuresPrintTheirNamedValues() {
		assertThat(Measures.of(COST, TIME).one().with(COST, 5L))
				.hasToString("[cost: 5, time: 0]");
	}

	@Test
	public void readingAMeasureTheProductDoesNotHoldIsRefused() {
		Measures costOnly = Measures.of(COST).one();

		assertThatThrownBy(() -> costOnly.get(TIME))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("MeasuresTest.time");
	}

	@Test
	public void aFactorForAMeasureTheQueryDidNotAskForIsInert() {
		Unifiable<Integer> x = lvar();
		Goal goal = unify(x, lval(1)).and(COST.factor(5L)).and(TIME.factor(9L));

		List<Long> costs = Query.of(goal).weighted(COST).select(x).rows()
				.map(row -> row.value(COST))
				.collect(Collectors.toList());

		assertThat(costs).containsExactly(5L);
	}
}
