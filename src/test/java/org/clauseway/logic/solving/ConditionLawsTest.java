package org.clauseway.logic.solving;

// ABOUTME: Laws for the constraint semiring: Condition is a semilattice under ⊕ and its
// ABOUTME: ring is bounded, over presence, a totally ordered value and a partial one.


import org.clauseway.functional.algebra.laws.BoundedSemiringLaws;
import org.clauseway.functional.algebra.laws.IdempotentSemiringLaws;
import org.clauseway.functional.laws.LawChecker;
import org.clauseway.functional.laws.LawsFor;
import org.clauseway.functional.algebra.laws.SemilatticeLaws;
import org.clauseway.functional.algebra.laws.SemiringLaws;
import org.clauseway.functional.algebra.laws.StarLaws;
import java.util.Arrays;
import java.util.List;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.solving.Condition;
import org.junit.AfterClass;
import org.junit.Test;
import org.clauseway.functional.algebra.CheckedBy;

@LawsFor(Condition.class)
public class ConditionLawsTest {

	private static final Measure<Long> COST = Measure.of(ConditionLawsTest.class, "cost", Semirings.MIN_PLUS);

	@AfterClass
	public static void lawClaimsExercised() {
		LawChecker.of(CheckedBy.class).verifyClaimsExercised(ConditionLawsTest.class);
	}

	private static List<Condition> samples() {
		return Arrays.asList(
				Condition.ZERO,
				Condition.ONE,
				Condition.of(Span.factor(0L, 10L)),
				Condition.of(Span.factor(3L, 6L)),
				Condition.of(Span.factor(20L, 30L)),
				Condition.of(Span.factor(3L, 6L)).or(Condition.of(Span.factor(20L, 30L))));
	}

	private static final BoundedSemiring<Measures> COSTS = Measures.boundedProduct(COST);

	private static Condition piece(long lo, long hi, long cost) {
		return Condition.of(COSTS, Span.factor(lo, hi), COSTS.one().with(COST, cost));
	}

	private static Condition pair(long lo, long hi, long first, long second) {
		return Condition.of(MinPlusPair.RING, Span.factor(lo, hi), MinPlusPair.cost(first, second));
	}

	private static List<Condition> costs() {
		return Arrays.asList(
				Condition.zero(COSTS),
				Condition.one(COSTS),
				Condition.of(COSTS, Residues.TRUE, COSTS.one().with(COST, 4L)),
				piece(0L, 10L, 3L),
				piece(0L, 10L, 0L),
				piece(3L, 6L, 1L),
				piece(3L, 6L, 5L),
				piece(20L, 30L, 2L),
				piece(0L, 10L, 3L).or(piece(3L, 6L, 1L)),
				piece(0L, 6L, 2L).or(piece(3L, 10L, 4L)),
				piece(3L, 6L, 5L).or(piece(20L, 30L, 2L)));
	}

	private static List<Condition> pairs() {
		return Arrays.asList(
				Condition.zero(MinPlusPair.RING),
				Condition.one(MinPlusPair.RING),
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
	public void conditionsFormASemilattice() {
		SemilatticeLaws.check(samples());
		SemilatticeLaws.check(costs());
		SemilatticeLaws.check(pairs());
	}

	@Test
	public void theConstraintRingIsABoundedSemiring() {
		check(Condition.RING, samples());
	}

	@Test
	public void theRingOverATotalOrderIsBounded() {
		check(Condition.ring(COSTS), costs());
	}

	@Test
	public void theRingOverAPartialOrderIsBounded() {
		check(Condition.ring(MinPlusPair.RING), pairs());
	}

	private static void check(BoundedSemiring<Condition> ring, List<Condition> xs) {
		SemiringLaws.check(ring, xs);
		IdempotentSemiringLaws.check(ring, xs);
		StarLaws.check(ring, xs);
		BoundedSemiringLaws.check(ring, xs);
	}
}
