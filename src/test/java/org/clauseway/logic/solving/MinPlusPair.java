package org.clauseway.logic.solving;

// ABOUTME: A bounded product whose order is partial, for carrier tests: two
// ABOUTME: nonnegative costs side by side, each under (min, +).

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;

/**
 * Two costs compared one by one: (1, 5) and (5, 1) are each better in one
 * place, so neither absorbs the other and their sum is (1, 1). Both
 * measures share the one min-plus ring.
 */
final class MinPlusPair {

	static final Measure<Long> FIRST = Measure.of(MinPlusPair.class, "first", Semirings.MIN_PLUS);
	static final Measure<Long> SECOND = Measure.of(MinPlusPair.class, "second", Semirings.MIN_PLUS);

	static final BoundedSemiring<Measures> RING = Measures.boundedProduct(FIRST, SECOND);

	static Measures cost(long first, long second) {
		return RING.one().with(FIRST, first).with(SECOND, second);
	}

	private MinPlusPair() {
	}
}
