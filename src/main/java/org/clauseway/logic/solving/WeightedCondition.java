package org.clauseway.logic.solving;

// ABOUTME: A cell value that carries a bounded value per proven region: pieces kept
// ABOUTME: in one normal form, so equal knowledge is an equal value.

import java.util.stream.Stream;
import org.clauseway.functional.Exceptions;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semilattice;
import org.clauseway.vavr.Tuple;
import org.clauseway.vavr.Tuple2;
import org.clauseway.vavr.collection.HashMap;
import org.clauseway.vavr.collection.Vector;

/**
 * What an entry has proven about a term, and how good each proof is: a set
 * of PIECES, each a {@link Residues} region with a value of a bounded
 * semiring {@code W}. A point of the term's space is worth the ⊕ of the
 * values of every piece whose region holds it.
 *
 * <p>The NORMAL FORM makes that reading the value's identity:
 * <ul>
 * <li>a piece carries the ⊕ of its own value and the values of every wider
 * piece, because its points lie in those too;</li>
 * <li>a piece is dropped when the wider pieces together already give that
 * value, and when its value is 0.</li>
 * </ul>
 * ⊕ is the union of pieces, normalized. ⊗ is the cross product of region
 * meets with the values multiplied, normalized. 1 is the TRUE region at
 * {@code W}'s 1, and it absorbs every piece because {@code W} is bounded:
 * the ring of weighted conditions is bounded exactly because {@code W} is.
 *
 * <p>With every value at 1 this is {@link Condition}: the same conjuncts in
 * the same order.
 *
 * <p>Equality is the pieces as a map, not their arrival order.
 */
public final class WeightedCondition<W> implements Semilattice<WeightedCondition<W>> {

	private final BoundedSemiring<W> semiring;
	/** Pieces in arrival order — iteration and delivery read here. */
	private final Vector<Tuple2<Residues, W>> pieces;
	/** The same pieces as knowledge — equality reads here. */
	private final HashMap<Residues, W> members;

	private WeightedCondition(BoundedSemiring<W> semiring, Vector<Tuple2<Residues, W>> pieces) {
		this.semiring = semiring;
		this.pieces = pieces;
		this.members = HashMap.ofEntries(pieces);
	}

	/** FALSE — no piece; the answer is absent. */
	public static <W> WeightedCondition<W> zero(BoundedSemiring<W> semiring) {
		return new WeightedCondition<>(semiring, Vector.empty());
	}

	/** TRUE at the best value — a ground answer nothing can improve, the absorbing top. */
	public static <W> WeightedCondition<W> one(BoundedSemiring<W> semiring) {
		return of(semiring, Residues.TRUE, semiring.one());
	}

	/** One derivation: its region and its value. A value of 0 is no piece. */
	public static <W> WeightedCondition<W> of(BoundedSemiring<W> semiring, Residues region, W value) {
		return normal(semiring, Vector.of(Tuple.of(region, value)));
	}

	/** The semiring of weighted conditions over {@code semiring}; bounded because {@code semiring} is. */
	public static <W> BoundedSemiring<WeightedCondition<W>> ring(BoundedSemiring<W> semiring) {
		return new Ring<>(semiring);
	}

	/** ⊕: the union of pieces in normal form. Identity-preserving when absorbed. */
	public WeightedCondition<W> or(WeightedCondition<W> other) {
		WeightedCondition<W> result = this;
		for (Tuple2<Residues, W> piece : other.pieces) {
			result = result.orPiece(piece._1, piece._2);
		}
		return result;
	}

	/** ⊗: the cross product of region meets, values multiplied, in normal form. */
	public WeightedCondition<W> and(WeightedCondition<W> other) {
		Vector<Tuple2<Residues, W>> product = Vector.empty();
		for (Tuple2<Residues, W> a : pieces) {
			for (Tuple2<Residues, W> b : other.pieces) {
				product = product.append(Tuple.of(a._1.meet(b._1), semiring.times(a._2, b._2)));
			}
		}
		return normal(semiring, product);
	}

	/** The value hit the top: no future ⊕ can move it — final on arrival. */
	public boolean isOne() {
		return pieces.size() == 1 && pieces.get(0)._1.isTrue()
				&& pieces.get(0)._2.equals(semiring.one());
	}

	public Vector<Tuple2<Residues, W>> pieces() {
		return pieces;
	}

	@Override
	public WeightedCondition<W> combine(WeightedCondition<W> other) {
		return or(other);
	}

	/** The pieces one at a time, each added to the normal form of those before it. */
	private static <W> WeightedCondition<W> normal(BoundedSemiring<W> semiring, Vector<Tuple2<Residues, W>> raw) {
		WeightedCondition<W> result = new WeightedCondition<>(semiring, Vector.empty());
		for (Tuple2<Residues, W> piece : raw) {
			result = result.orPiece(piece._1, piece._2);
		}
		return result;
	}

	/**
	 * One more piece into a value already in normal form. Only the new
	 * piece and the pieces narrower than it can change: the rest neither
	 * lie inside its region nor are covered by it.
	 */
	private WeightedCondition<W> orPiece(Residues region, W arriving) {
		int at = pieces.indexWhere(piece -> same(piece._1, region));
		// what a point of this region is worth before the arrival
		W covered = at >= 0 ? pieces.get(at)._2 : sumOfSubsumers(pieces, region);
		W value = semiring.plus(covered, arriving);
		if (value.equals(covered)) {
			return this;
		}
		Vector<Tuple2<Residues, W>> grown = at >= 0
				? pieces.update(at, Tuple.of(pieces.get(at)._1, value))
				: pieces.append(Tuple.of(region, value));
		Vector<Tuple2<Residues, W>> kept = Vector.empty();
		for (Tuple2<Residues, W> piece : grown) {
			if (narrower(piece._1, region)) {
				// a narrower piece lies inside the arrival's region, so it takes the arrival in
				W inside = semiring.plus(piece._2, arriving);
				if (!inside.equals(sumOfSubsumers(grown, piece._1))) {
					kept = kept.append(Tuple.of(piece._1, inside));
				}
			} else {
				kept = kept.append(piece);
			}
		}
		return new WeightedCondition<>(semiring, kept);
	}

	/** The ⊕ of the values of every piece strictly wider than {@code region}. */
	private W sumOfSubsumers(Vector<Tuple2<Residues, W>> candidates, Residues region) {
		return candidates.toJavaStream()
				.filter(candidate -> narrower(region, candidate._1))
				.map(Tuple2::_2)
				.reduce(semiring.zero(), semiring::plus);
	}

	/** Strictly inside: contained, and not the same region. */
	private static boolean narrower(Residues inner, Residues outer) {
		return inner.leq(outer) && !outer.leq(inner);
	}

	private static boolean same(Residues a, Residues b) {
		return a.equals(b) || a.leq(b) && b.leq(a);
	}

	/** The weighted constraint ring; star is degenerate through {@link BoundedSemiring}. */
	private static final class Ring<W> implements BoundedSemiring<WeightedCondition<W>> {

		private final BoundedSemiring<W> semiring;

		private Ring(BoundedSemiring<W> semiring) {
			this.semiring = semiring;
		}

		@Override
		public WeightedCondition<W> zero() {
			return WeightedCondition.zero(semiring);
		}

		@Override
		public WeightedCondition<W> one() {
			return WeightedCondition.one(semiring);
		}

		@Override
		public WeightedCondition<W> plus(WeightedCondition<W> a, WeightedCondition<W> b) {
			return a.or(b);
		}

		@Override
		public WeightedCondition<W> times(WeightedCondition<W> a, WeightedCondition<W> b) {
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
		return members.equals(((WeightedCondition<?>) o).members);
	}

	@Override
	public int hashCode() {
		return members.hashCode();
	}

	@Override
	public String toString() {
		return pieces.isEmpty() ? "0" : pieces
				.map(piece -> (piece._1.isTrue() ? "true" : piece._1.toString()) + " : " + piece._2)
				.mkString(" ∨ ");
	}
}
