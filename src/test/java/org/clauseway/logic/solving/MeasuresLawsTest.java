package org.clauseway.logic.solving;

// ABOUTME: A bundle of measures is lawful — ⊕/⊗ measure by measure
// ABOUTME: over its measures' rings — so weighing many things in one pass is sound.

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.algebra.laws.BoundedSemiringLaws;
import org.clauseway.functional.algebra.laws.IdempotentSemiringLaws;
import org.clauseway.functional.algebra.laws.SemiringLaws;
import org.clauseway.functional.algebra.laws.StarLaws;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class MeasuresLawsTest {

	private static final Measure<Long> COST = Measure.of(MeasuresLawsTest.class, "cost", Semirings.MIN_PLUS);

	/** The bundle's own ⊕ and ⊗ over the measures {@code one} holds, as the ring the law kits ask for. */
	private static BoundedSemiring<Measures> ring(Measures one) {
		return new BoundedSemiring<Measures>() {
			@Override
			public Measures zero() {
				return one.zero();
			}

			@Override
			public Measures one() {
				return one;
			}

			@Override
			public Measures plus(Measures a, Measures b) {
				return a.plus(b);
			}

			@Override
			public Measures times(Measures a, Measures b) {
				return a.times(b);
			}
		};
	}

	@Test
	public void measuresCombinedMeasureByMeasureAreABoundedSemiring() {
		// min-plus is bounded (a* = 1), so the bundle is too — the guarantee
		// that tabling under it terminates
		BoundedSemiring<Measures> product = ring(Measures.of(COST));
		List<Measures> xs = Arrays.asList(
				product.zero(),
				product.one(),
				product.one().with(COST, 5L),
				product.one().with(COST, 12L));
		SemiringLaws.check(product, xs);
		IdempotentSemiringLaws.check(product, xs);
		StarLaws.check(product, xs);
		BoundedSemiringLaws.check(product, xs);
	}
}
