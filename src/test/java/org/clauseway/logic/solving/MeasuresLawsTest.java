package org.clauseway.logic.solving;

// ABOUTME: The bounded product of measures is lawful — ⊕/⊗ measure by measure
// ABOUTME: over its measures' rings — so weighing many things in one pass is sound.

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.IdempotentSemiring;
import org.clauseway.functional.algebra.Semiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.algebra.laws.BoundedSemiringLaws;
import org.clauseway.functional.algebra.laws.IdempotentSemiringLaws;
import org.clauseway.functional.laws.LawChecker;
import org.clauseway.functional.laws.LawsFor;
import org.clauseway.functional.algebra.laws.SemiringLaws;
import org.clauseway.functional.algebra.laws.StarLaws;
import java.util.Arrays;
import java.util.List;
import org.junit.AfterClass;
import org.junit.Test;
import org.clauseway.functional.algebra.CheckedBy;

@LawsFor(Measures.class)
public class MeasuresLawsTest {

	private static final Measure<Long> COST = Measure.of(MeasuresLawsTest.class, "cost", Semirings.MIN_PLUS);

	@AfterClass
	public static void lawClaimsExercised() {
		LawChecker.of(CheckedBy.class).verifyClaimsExercised(MeasuresLawsTest.class);
	}

	@Test
	public void boundedProductIsABoundedSemiring() {
		// min-plus is bounded (a* = 1), so the product is too — the guarantee
		// that tabling under it terminates
		BoundedSemiring<Measures> product =
				Measures.boundedProduct(COST);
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
