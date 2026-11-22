package org.clauseway.logic.tabling.table;

// ABOUTME: Streaming tabling: fold each answer's value into the cell by ⊕ and hand
// ABOUTME: it out by finality. Plain (presence) and bounded-weighted are instances.

import static org.clauseway.functional.Nothing.nothing;
import static org.clauseway.functional.fibers.Fiber.done;

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.IdempotentSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.tabling.TablingMode;
import org.clauseway.logic.solving.WeightedCondition;
import org.clauseway.logic.solving.Residues;
import org.clauseway.logic.unification.terms.Reified;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.functional.tuples.Tuple2;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The streaming algorithm: an answer's value is folded into the cell and
 * handed on by FINALITY — a value at ⊕'s top streams on arrival, anything
 * below waits for the seal. Holding a {@link BoundedSemiring} is the
 * termination guarantee, not a convenience: {@code a* = 1} makes cyclic
 * re-derivation stationary, so streaming through a loop converges. A merely
 * idempotent semiring (provenance) would amplify around the loop forever —
 * that is the closed mode's job. The cell value is a
 * {@link WeightedCondition}: each region an answer was proven in, with its
 * value in the weight ring. A ground answer at the ring's 1 is the cell's 1
 * and streams; everything else sums toward the seal. PLAIN tabling is the
 * instance whose ring is presence, with no running value to thread.
 */
final class Streaming implements TablingMode {

	/** The weight ring: the value a derivation carries and a piece holds. */
	private final BoundedSemiring<Object> semiring;
	/** The cell's ring: weighted conditions over the weight ring. */
	private final IdempotentSemiring<Object> cells;
	private final Function<Knowledge, Object> weightReader;
	private final BiFunction<Knowledge, Object, Knowledge> weightWriter;

	@SuppressWarnings("unchecked")
	Streaming(BoundedSemiring<Object> semiring,
			Function<Knowledge, Object> weightReader,
			BiFunction<Knowledge, Object, Knowledge> weightWriter) {
		this.semiring = semiring;
		this.cells = (IdempotentSemiring<Object>) (IdempotentSemiring<?>) WeightedCondition.ring(semiring);
		this.weightReader = weightReader;
		this.weightWriter = weightWriter;
	}

	/** Plain tabling: a region is present or absent, and nothing rides the package. */
	@SuppressWarnings("unchecked")
	static Streaming plain() {
		return new Streaming((BoundedSemiring<Object>) (BoundedSemiring<?>) Semirings.BOOLEAN,
				p -> true, (p, v) -> p);
	}

	@Override
	public IdempotentSemiring<Object> cellSemiring() {
		return cells;
	}

	@Override
	public Knowledge bodyState(Knowledge callerPkg) {
		return weightWriter.apply(callerPkg, semiring.one());
	}

	@Override
	public Knowledge absorb(Knowledge unifiedPkg, TableEntry<Object> entry, Reified<?> consumedAnswer,
			Object cellValue) {
		// the piece's region was imposed by the delivery's restate; its value threads here
		return weightWriter.apply(unifiedPkg, semiring.times(weightReader.apply(unifiedPkg), cellValue));
	}

	@Override
	public Tuple2<Reified<?>, Object> capture(TableEntry<Object> entry, Knowledge answerPkg,
			Reified<?> answerTerm, Residues residues) {
		// one derivation is one piece: the region it holds in, at the value it carries
		return Tuple.of(answerTerm, WeightedCondition.of(semiring, residues, weightReader.apply(answerPkg)));
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<Tuple2<Residues, Object>> pieces(Object cellValue) {
		return ((WeightedCondition<Object>) cellValue).pieces()
				.map(piece -> Tuple.of(piece._1, piece._2))
				.toJavaList();
	}

	@Override
	public Fiber<Nothing> caughtUp(TableEntry<Object> entry, Reader reader) {
		// the answers already flowed inline or at the seal — a finished branch
		return done(nothing());
	}
}
