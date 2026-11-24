package org.clauseway.logic.solving;

// ABOUTME: A pair of measures whose order is partial, for carrier tests: two
// ABOUTME: nonnegative costs side by side, each under (min, +).

import org.clauseway.functional.algebra.Semirings;

/**
 * Two costs compared one by one: (1, 5) and (5, 1) are each better in one
 * place, so neither absorbs the other and their sum is (1, 1). Both
 * measures share the one min-plus ring.
 */
final class MinPlusPair {

	static final Measure<Long> FIRST = Measure.of(MinPlusPair.class, "first", Semirings.MIN_PLUS);
	static final Measure<Long> SECOND = Measure.of(MinPlusPair.class, "second", Semirings.MIN_PLUS);

	/** Both costs at nothing: the best value of the pair. */
	static final Measures FREE = Measures.of(FIRST, SECOND);

	static Measures cost(long first, long second) {
		return FREE.with(FIRST, first).with(SECOND, second);
	}

	private MinPlusPair() {
	}
}
