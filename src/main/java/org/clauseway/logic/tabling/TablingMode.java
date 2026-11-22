package org.clauseway.logic.tabling;

// ABOUTME: The per-phase decisions that distinguish streaming tabling (fold and hand
// ABOUTME: out by finality) from closed/star tabling (capture structure, solve at seal).

import org.clauseway.functional.algebra.IdempotentSemiring;
import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.solving.Condition;
import org.clauseway.logic.solving.Residues;
import org.clauseway.logic.tabling.table.Reader;
import org.clauseway.logic.tabling.table.TableEntry;
import org.clauseway.logic.unification.terms.Reified;
import org.clauseway.functional.tuples.Tuple2;
import java.util.List;

/**
 * The algorithm plugged into the shared tabling skeleton — anonymous master /
 * consumers / park / completion, which every mode walks identically. Two
 * halves: the DERIVATION ALGEBRA (per-derivation value transitions the
 * skeleton continues with) and the EMIT events:
 *
 * <pre>
 * EXPLORE   bodyState             the anonymous master's starting package
 *           absorb / capture      a reader takes in an answer / a derivation's
 *                                 contribution is captured for the cell
 * EMIT      pieces                the regions a cell value delivers under
 *           caughtUp              a straggler arrived after the seal
 * </pre>
 *
 * The CELL is one {@link org.clauseway.logic.solving.JoinMap JoinMap} for every mode: term → value in the mode's
 * {@link #cellSemiring}, and delivery timing is the VALUES' OWN FINALITY —
 * a value at ⊕'s top ({@code 1 ⊕ a = 1}, bounded) is final on arrival and
 * streams, anything below is provisional until the seal. {@code Streaming}
 * folds real values during explore (weighted conditions: each region with
 * its value in the weight ring, which for plain tabling is presence); the
 * weight package's closed mode
 * explores for structure only (every capture is 1), then solves the star
 * and replays each entry's readers. {@link Tabling} calls these hooks and
 * never branches on which mode it is.
 */
public interface TablingMode {

	/** The answer cell's ring: weighted conditions for streaming, conditions for closed. */
	IdempotentSemiring<Object> cellSemiring();

	/**
	 * The anonymous master's starting package: fresh, caller-agnostic body
	 * state (running value reset to ONE) — derived from the first caller's
	 * package, whose substitutions carry the call pattern.
	 */
	Knowledge bodyState(Knowledge callerPkg);

	/**
	 * The reader's state after taking in a cached answer it just unified
	 * against the call pattern; {@code cellValue} is the value of the piece
	 * this delivery came from (see {@link #pieces}). Streaming ⊗s it into
	 * the running value (the region was imposed by the delivery's restate).
	 * Closed: reading an OPEN entry
	 * records the loop and tags the delivery a pre-star fragment; reading a
	 * SOLVED entry ⊗s the solved value inline for a reader inside a body
	 * (its capture folds it in) and stays a fragment for a top-level one
	 * (the replay at its chain's end delivers).
	 */
	Knowledge absorb(Knowledge unifiedPkg, TableEntry<Object> entry, Reified<?> consumedAnswer,
			Object cellValue);

	/**
	 * The body derived an answer: the term and the VALUE the cell caches
	 * for it. Streaming caches one piece: the residues as its region, the
	 * running value read off the package as its value (ground at the ring's
	 * 1 is the cell's 1); closed refuses residues, captures the derivation's
	 * base/edge on the entry as a side effect and caches the
	 * {@link Condition}'s 1.
	 */
	Tuple2<Reified<?>, Object> capture(TableEntry<Object> entry, Knowledge answerPkg,
			Reified<?> answerTerm, Residues residues);

	/**
	 * What a cell value hands a reader: one delivery per piece, each the
	 * region to restate on the reader and the value {@link #absorb} then
	 * takes in. Regions are alternatives, so the deliveries fork.
	 */
	List<Tuple2<Residues, Object>> pieces(Object cellValue);

	/**
	 * A consumer caught up with the already-sealed entry — the end of its
	 * chain, arriving after the seal's drain. A finished branch for
	 * streaming; closed tabling replays it with the solved values, now or
	 * when the solve lands.
	 */
	Fiber<Nothing> caughtUp(TableEntry<Object> entry, Reader reader);
}
