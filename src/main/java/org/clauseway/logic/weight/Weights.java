package org.clauseway.logic.weight;

// ABOUTME: Where a rule states a value: factor multiplies a weight into the
// ABOUTME: running value of one measure along the derivation.

import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Measures;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.optimizer.Bounded;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Weights {

	/**
	 * Succeeds once, multiplying {@code weight} into {@code measure}'s running
	 * value in the ambient {@link Measures}. ⊗ = along a derivation; because the
	 * package is immutable, branches carry independent weights. Inert when the
	 * query computes no value for the measure: a rule states what it knows,
	 * the query decides what to compute.
	 */
	public static <S> Goal factor(Measure<S> measure, S weight) {
		return Bounded.of(1, Goal.goal(s -> Cont.just(
						s.updateStore(Measures.class, measures -> measures.holds(measure)
								? measures.with(measure, measure.getRing().times(measures.get(measure), weight))
								: measures)))
				.named("factor"));
	}
}
