package org.clauseway.logic.tabling.table;

// ABOUTME: Streaming tabling: fold each answer's value into the cell by ⊕ and hand
// ABOUTME: it out by finality. Plain (presence) and bounded-weighted are instances.

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.solving.WeightedCondition;
import org.clauseway.logic.solving.Residues;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The streaming algorithm: an answer's value is folded into the cell and
 * handed on by FINALITY — a value at ⊕'s top streams on arrival, anything
 * below waits for the seal. Holding a {@link BoundedSemiring} is the
 * termination guarantee, not a convenience: {@code a* = 1} makes cyclic
 * re-derivation stationary, so streaming through a loop converges. A merely
 * idempotent semiring (provenance) would amplify around the loop forever,
 * so tabling does not carry one. The cell value is a
 * {@link WeightedCondition}: each region an answer was proven in, with its
 * value in the weight ring. A ground answer at the ring's 1 is the cell's 1
 * and streams; everything else sums toward the seal. PLAIN tabling is the
 * instance whose ring is presence, with no running value to thread.
 */
final class Streaming {

	/** The weight ring: the value a derivation carries and a piece holds. */
	private final BoundedSemiring<Object> semiring;
	private final Function<Knowledge, Object> weightReader;
	private final BiFunction<Knowledge, Object, Knowledge> weightWriter;

	Streaming(BoundedSemiring<Object> semiring,
			Function<Knowledge, Object> weightReader,
			BiFunction<Knowledge, Object, Knowledge> weightWriter) {
		this.semiring = semiring;
		this.weightReader = weightReader;
		this.weightWriter = weightWriter;
	}

	/** Plain tabling: a region is present or absent, and nothing rides the package. */
	@SuppressWarnings("unchecked")
	static Streaming plain() {
		return new Streaming((BoundedSemiring<Object>) (BoundedSemiring<?>) Semirings.BOOLEAN,
				p -> true, (p, v) -> p);
	}

	/** The weight ring an entry's pieces hold their values in. */
	BoundedSemiring<Object> semiring() {
		return semiring;
	}

	/**
	 * The anonymous master's starting package: fresh, caller-agnostic body
	 * state (running value reset to 1), derived from the first caller's
	 * package, whose substitutions carry the call pattern.
	 */
	Knowledge bodyState(Knowledge callerPkg) {
		return weightWriter.apply(callerPkg, semiring.one());
	}

	/**
	 * The reader's state after taking in one piece of a cached answer: the
	 * piece's region was imposed by the delivery's restate, and its value
	 * is multiplied into the running value here.
	 */
	Knowledge absorb(Knowledge unifiedPkg, Object pieceValue) {
		return weightWriter.apply(unifiedPkg, semiring.times(weightReader.apply(unifiedPkg), pieceValue));
	}

	/**
	 * The body derived an answer: what the cell caches for its term. One
	 * derivation is one piece, the region it holds in at the running value
	 * it carries; a ground answer at the ring's 1 is the cell's 1.
	 */
	WeightedCondition<Object> capture(Knowledge answerPkg, Residues residues) {
		return WeightedCondition.of(semiring, residues, weightReader.apply(answerPkg));
	}
}
