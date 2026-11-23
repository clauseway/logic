package org.clauseway.logic.solving;

// ABOUTME: A named value a query can compute: a namespace and a name, with the
// ABOUTME: bounded semiring that says how its values combine.

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.optimizer.Bounded;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The key of one value in {@link Measures}. A model declares it once, as a
 * constant: a rule states factors for it, a query asks for it, and a row
 * reads it. Identity is the namespace and the name, like a relation's, so
 * two measures can share a ring and stay separate values — the cost and the
 * duration of a route are both a minimum of sums. The ring is bounded
 * because an answer's value is the fold of its derivations' values, and
 * only a bounded fold settles through recursion.
 */
@Getter
@EqualsAndHashCode
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class Measure<S> {

	private final Class<?> namespace;
	private final String name;
	/** How two values of this measure combine; not part of its identity. */
	@EqualsAndHashCode.Exclude
	private final BoundedSemiring<S> ring;

	public static <S> Measure<S> of(Class<?> namespace, String name, BoundedSemiring<S> ring) {
		return new Measure<>(namespace, name, ring);
	}

	/**
	 * A goal that succeeds once, multiplying {@code weight} into this
	 * measure's running value in the ambient {@link Measures}. ⊗ = along a
	 * derivation; because the package is immutable, branches carry independent
	 * values. Inert when the query computes no value for this measure: a rule
	 * states what it knows, the query decides what to compute.
	 */
	public Goal factor(S weight) {
		return Bounded.of(1, Goal.goal(s -> Cont.just(
						s.updateStore(Measures.class, measures -> measures.holds(this)
								? measures.with(this, ring.times(measures.get(this), weight))
								: measures)))
				.named("factor"));
	}

	@Override
	public String toString() {
		return namespace.getSimpleName() + "." + name;
	}
}
