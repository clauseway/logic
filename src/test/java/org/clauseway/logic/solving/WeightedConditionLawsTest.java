package org.clauseway.logic.solving;

// ABOUTME: Laws for the weighted constraint semiring: a semilattice under ⊕ and a
// ABOUTME: bounded ring, over a totally ordered value and a partially ordered one.

import java.util.Arrays;
import java.util.List;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.CheckedBy;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.algebra.laws.BoundedSemiringLaws;
import org.clauseway.functional.algebra.laws.IdempotentSemiringLaws;
import org.clauseway.functional.algebra.laws.SemilatticeLaws;
import org.clauseway.functional.algebra.laws.SemiringLaws;
import org.clauseway.functional.algebra.laws.StarLaws;
import org.clauseway.functional.laws.LawChecker;
import org.clauseway.functional.laws.LawsFor;
import org.clauseway.vavr.Tuple2;
import org.junit.AfterClass;
import org.junit.Test;

@LawsFor(WeightedCondition.class)
public class WeightedConditionLawsTest {

	private static final WeightedCondition.Ring<Residues, Long> COSTS =
			WeightedCondition.ring(Residues.TRUE, Semirings.MIN_PLUS);
	private static final WeightedCondition.Ring<Residues, Tuple2<Long, Long>> PAIRS =
			WeightedCondition.ring(Residues.TRUE, MinPlusPair.RING);

	@AfterClass
	public static void lawClaimsExercised() {
		LawChecker.of(CheckedBy.class).verifyClaimsExercised(WeightedConditionLawsTest.class);
	}

	private static WeightedCondition<Residues, Long> piece(long lo, long hi, long cost) {
		return COSTS.of(Span.factor(lo, hi), cost);
	}

	private static WeightedCondition<Residues, Tuple2<Long, Long>> pair(long lo, long hi, long first, long second) {
		return PAIRS.of(Span.factor(lo, hi), MinPlusPair.cost(first, second));
	}

	private static List<WeightedCondition<Residues, Long>> costs() {
		return Arrays.asList(
				COSTS.zero(),
				COSTS.one(),
				COSTS.of(Residues.TRUE, 4L),
				piece(0L, 10L, 3L),
				piece(0L, 10L, 0L),
				piece(3L, 6L, 1L),
				piece(3L, 6L, 5L),
				piece(20L, 30L, 2L),
				piece(0L, 10L, 3L).or(piece(3L, 6L, 1L)),
				piece(0L, 6L, 2L).or(piece(3L, 10L, 4L)),
				piece(3L, 6L, 5L).or(piece(20L, 30L, 2L)));
	}

	private static List<WeightedCondition<Residues, Tuple2<Long, Long>>> pairs() {
		return Arrays.asList(
				PAIRS.zero(),
				PAIRS.one(),
				pair(0L, 10L, 5L, 1L),
				pair(0L, 10L, 2L, 2L),
				pair(3L, 6L, 1L, 5L),
				pair(3L, 6L, 1L, 1L),
				pair(0L, 6L, 1L, 5L),
				pair(3L, 10L, 5L, 1L),
				pair(20L, 30L, 0L, 3L),
				pair(3L, 6L, 1L, 5L).or(pair(0L, 10L, 5L, 1L)),
				pair(0L, 6L, 1L, 5L).or(pair(3L, 10L, 5L, 1L)));
	}

	@Test
	public void weightedConditionsFormASemilattice() {
		SemilatticeLaws.check(costs());
		SemilatticeLaws.check(pairs());
	}

	@Test
	public void theRingOverATotalOrderIsBounded() {
		check(COSTS, costs());
	}

	@Test
	public void theRingOverAPartialOrderIsBounded() {
		check(PAIRS, pairs());
	}

	private static <W> void check(BoundedSemiring<WeightedCondition<Residues, W>> ring, List<WeightedCondition<Residues, W>> xs) {
		SemiringLaws.check(ring, xs);
		IdempotentSemiringLaws.check(ring, xs);
		StarLaws.check(ring, xs);
		BoundedSemiringLaws.check(ring, xs);
	}
}
