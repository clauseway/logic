package org.clauseway.logic.solving;

// ABOUTME: A bounded product whose order is partial, for carrier tests: two
// ABOUTME: nonnegative costs side by side, each under (min, +).

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;

/**
 * Two costs compared one by one: (1, 5) and (5, 1) are each better in one
 * place, so neither absorbs the other and their sum is (1, 1). A store
 * keys its values by ring instance, so the second cost is its own ring.
 */
final class MinPlusPair {

	static final BoundedSemiring<Long> FIRST = Semirings.MIN_PLUS;
	static final BoundedSemiring<Long> SECOND = new BoundedSemiring<Long>() {
		@Override
		public Long zero() {
			return FIRST.zero();
		}

		@Override
		public Long one() {
			return FIRST.one();
		}

		@Override
		public Long plus(Long a, Long b) {
			return FIRST.plus(a, b);
		}

		@Override
		public Long times(Long a, Long b) {
			return FIRST.times(a, b);
		}
	};

	static final BoundedSemiring<SemiringStore> RING = SemiringStore.boundedProduct(FIRST, SECOND);

	static SemiringStore cost(long first, long second) {
		return RING.one().with(FIRST, first).with(SECOND, second);
	}

	private MinPlusPair() {
	}
}
