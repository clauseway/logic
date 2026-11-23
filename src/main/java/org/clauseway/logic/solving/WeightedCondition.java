package org.clauseway.logic.solving;

// ABOUTME: A value that carries a bounded value per region: pieces kept in one
// ABOUTME: normal form, so equal knowledge is an equal value.

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.PartialOrder;
import org.clauseway.functional.algebra.Semilattice;
import org.clauseway.vavr.Tuple;
import org.clauseway.vavr.Tuple2;
import org.clauseway.vavr.collection.HashMap;
import org.clauseway.vavr.collection.Vector;

/**
 * What has been proven about a term, and how good each proof is: a set of
 * PIECES, each a region {@code R} with a value of a bounded semiring
 * {@code W}. A point of the term's space is worth the ⊕ of the values of
 * every piece whose region holds it.
 *
 * <p>A region type brings its containment order ({@code leq}), its
 * intersection ({@code combine}) and a top region that holds every point.
 * The engine's regions are {@link Residues}.
 *
 * <p>The NORMAL FORM makes that reading the value's identity:
 * <ul>
 * <li>a piece carries the ⊕ of its own value and the values of every wider
 * piece, because its points lie in those too;</li>
 * <li>a piece is dropped when the wider pieces together already give that
 * value, and when its value is 0.</li>
 * </ul>
 * ⊕ is the union of pieces, normalized. ⊗ is the cross product of region
 * intersections with the values multiplied, normalized. 1 is the top region
 * at {@code W}'s 1, and it absorbs every piece because {@code W} is bounded:
 * the ring of weighted conditions is bounded exactly because {@code W} is.
 *
 * <p>With every value at 1 this is {@link Condition}: the same conjuncts in
 * the same order.
 *
 * <p>Values are made by their {@link Ring}. Equality is the pieces as a map,
 * not their arrival order.
 */
public final class WeightedCondition<R extends Semilattice<R> & PartialOrder<R>, W>
		implements Semilattice<WeightedCondition<R, W>> {

	private final Ring<R, W> ring;
	/** Pieces in arrival order — iteration and delivery read here. */
	private final Vector<Tuple2<R, W>> pieces;
	/** The same pieces as knowledge — equality reads here. */
	private final HashMap<R, W> members;

	private WeightedCondition(Ring<R, W> ring, Vector<Tuple2<R, W>> pieces) {
		this.ring = ring;
		this.pieces = pieces;
		this.members = HashMap.ofEntries(pieces);
	}

	/**
	 * The semiring of weighted conditions over regions under {@code top},
	 * with values in {@code values}; bounded because {@code values} is.
	 */
	public static <R extends Semilattice<R> & PartialOrder<R>, W> Ring<R, W> ring(R top, BoundedSemiring<W> values) {
		return new Ring<>(top, values);
	}

	/** ⊕: the union of pieces in normal form. Identity-preserving when absorbed. */
	public WeightedCondition<R, W> or(WeightedCondition<R, W> other) {
		WeightedCondition<R, W> result = this;
		for (Tuple2<R, W> piece : other.pieces) {
			result = result.orPiece(piece._1, piece._2);
		}
		return result;
	}

	/** ⊗: the cross product of region intersections, values multiplied, in normal form. */
	public WeightedCondition<R, W> and(WeightedCondition<R, W> other) {
		WeightedCondition<R, W> result = ring.zero();
		for (Tuple2<R, W> a : pieces) {
			for (Tuple2<R, W> b : other.pieces) {
				result = result.orPiece(a._1.combine(b._1), ring.values.times(a._2, b._2));
			}
		}
		return result;
	}

	/** The value hit the top: no future ⊕ can move it — final on arrival. */
	public boolean isOne() {
		return pieces.size() == 1 && same(pieces.get(0)._1, ring.top)
				&& pieces.get(0)._2.equals(ring.values.one());
	}

	public Vector<Tuple2<R, W>> pieces() {
		return pieces;
	}

	@Override
	public WeightedCondition<R, W> combine(WeightedCondition<R, W> other) {
		return or(other);
	}

	/**
	 * One more piece into a value already in normal form. Only the new
	 * piece and the pieces narrower than it can change: the rest neither
	 * lie inside its region nor are covered by it.
	 */
	private WeightedCondition<R, W> orPiece(R region, W arriving) {
		BoundedSemiring<W> values = ring.values;
		int at = pieces.indexWhere(piece -> same(piece._1, region));
		// what a point of this region is worth before the arrival
		W covered = at >= 0 ? pieces.get(at)._2 : sumOfSubsumers(pieces, region);
		W value = values.plus(covered, arriving);
		if (value.equals(covered)) {
			return this;
		}
		Vector<Tuple2<R, W>> grown = at >= 0
				? pieces.update(at, Tuple.of(pieces.get(at)._1, value))
				: pieces.append(Tuple.of(region, value));
		Vector<Tuple2<R, W>> kept = Vector.empty();
		for (Tuple2<R, W> piece : grown) {
			if (narrower(piece._1, region)) {
				// a narrower piece lies inside the arrival's region, so it takes the arrival in;
				// it may have wider pieces already: it stays while it is better than
				// them, and drops once they give its value
				W inside = values.plus(piece._2, arriving);
				if (!inside.equals(sumOfSubsumers(grown, piece._1))) {
					kept = kept.append(Tuple.of(piece._1, inside));
				}
			} else {
				kept = kept.append(piece);
			}
		}
		return new WeightedCondition<>(ring, kept);
	}

	/** The ⊕ of the values of every piece strictly wider than {@code region}. */
	private W sumOfSubsumers(Vector<Tuple2<R, W>> candidates, R region) {
		return candidates.toJavaStream()
				.filter(candidate -> narrower(region, candidate._1))
				.map(Tuple2::_2)
				.reduce(ring.values.zero(), ring.values::plus);
	}

	/** Strictly inside: contained, and not the same region. */
	private boolean narrower(R inner, R outer) {
		return inner.leq(outer) && !outer.leq(inner);
	}

	private boolean same(R a, R b) {
		return a.equals(b) || a.leq(b) && b.leq(a);
	}

	/**
	 * The ring of weighted conditions over one region type and one value
	 * ring, and the maker of its values; star is degenerate through
	 * {@link BoundedSemiring}.
	 */
	public static final class Ring<R extends Semilattice<R> & PartialOrder<R>, W>
			implements BoundedSemiring<WeightedCondition<R, W>> {

		private final R top;
		private final BoundedSemiring<W> values;
		private final WeightedCondition<R, W> zero;
		private final WeightedCondition<R, W> one;

		private Ring(R top, BoundedSemiring<W> values) {
			this.top = top;
			this.values = values;
			this.zero = new WeightedCondition<>(this, Vector.empty());
			this.one = of(top, values.one());
		}

		/** One derivation: its region and its value. A value of 0 is no piece. */
		public WeightedCondition<R, W> of(R region, W value) {
			return zero.orPiece(region, value);
		}

		/** The ring the values of the pieces live in. */
		public BoundedSemiring<W> values() {
			return values;
		}

		/** FALSE — no piece; the answer is absent. */
		@Override
		public WeightedCondition<R, W> zero() {
			return zero;
		}

		/** The top region at the best value — nothing can improve it, the absorbing top. */
		@Override
		public WeightedCondition<R, W> one() {
			return one;
		}

		@Override
		public WeightedCondition<R, W> plus(WeightedCondition<R, W> a, WeightedCondition<R, W> b) {
			return a.or(b);
		}

		@Override
		public WeightedCondition<R, W> times(WeightedCondition<R, W> a, WeightedCondition<R, W> b) {
			return a.and(b);
		}
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof WeightedCondition)) {
			return false;
		}
		return members.equals(((WeightedCondition<?, ?>) o).members);
	}

	@Override
	public int hashCode() {
		return members.hashCode();
	}

	@Override
	public String toString() {
		return pieces.isEmpty() ? "0" : pieces
				.map(piece -> piece._1 + " : " + piece._2)
				.mkString(" ∨ ");
	}
}
