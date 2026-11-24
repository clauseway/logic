package org.clauseway.logic.solving;

// ABOUTME: A cost that folds by minimum, for carrier tests: the smallest
// ABOUTME: semilattice value whose fold can move a stored entry.

import lombok.Value;
import org.clauseway.functional.algebra.Semilattice;

/** One cost; combining two keeps the cheaper, so a dearer arrival is absorbed. */
@Value(staticConstructor = "of")
final class Cheapest implements Semilattice<Cheapest> {

	long cost;

	@Override
	public Cheapest combine(Cheapest other) {
		return cost <= other.cost ? this : other;
	}
}
