package org.clauseway.logic.solving;

// ABOUTME: A bounded semiring whose order is partial, for carrier tests: two
// ABOUTME: nonnegative costs side by side, each under (min, +).

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.vavr.Tuple;
import org.clauseway.vavr.Tuple2;

/**
 * Two costs compared one by one: (1, 5) and (5, 1) are each better in one
 * place, so neither absorbs the other and their sum is (1, 1).
 */
final class MinPlusPair implements BoundedSemiring<Tuple2<Long, Long>> {

	static final MinPlusPair RING = new MinPlusPair();

	static Tuple2<Long, Long> cost(long first, long second) {
		return Tuple.of(first, second);
	}

	@Override
	public Tuple2<Long, Long> zero() {
		return Tuple.of(Semirings.MIN_PLUS.zero(), Semirings.MIN_PLUS.zero());
	}

	@Override
	public Tuple2<Long, Long> one() {
		return Tuple.of(Semirings.MIN_PLUS.one(), Semirings.MIN_PLUS.one());
	}

	@Override
	public Tuple2<Long, Long> plus(Tuple2<Long, Long> a, Tuple2<Long, Long> b) {
		return Tuple.of(Semirings.MIN_PLUS.plus(a._1, b._1), Semirings.MIN_PLUS.plus(a._2, b._2));
	}

	@Override
	public Tuple2<Long, Long> times(Tuple2<Long, Long> a, Tuple2<Long, Long> b) {
		return Tuple.of(Semirings.MIN_PLUS.times(a._1, b._1), Semirings.MIN_PLUS.times(a._2, b._2));
	}
}
