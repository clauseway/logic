package org.clauseway.logic.solving;

// ABOUTME: A cell value that carries a bounded value per proven region: pieces kept
// ABOUTME: in one normal form, so equal knowledge is an equal value.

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

	private final BoundedSemiring<W> values;
	/** Pieces in arrival order — iteration and delivery read here. */
	private final Vector<Tuple2<Residues, W>> pieces;
	/** The same pieces as knowledge — equality reads here. */
	private final HashMap<Residues, W> members;

	private WeightedCondition(BoundedSemiring<W> values, Vector<Tuple2<Residues, W>> pieces) {
		this.values = values;
		this.pieces = pieces;
		this.members = HashMap.ofEntries(pieces);
	}

	/** FALSE — no piece; the answer is absent. */
	public static <W> WeightedCondition<W> zero(BoundedSemiring<W> values) {
		return new WeightedCondition<>(values, Vector.empty());
	}

	/** TRUE at the best value — a ground answer nothing can improve, the absorbing top. */
	public static <W> WeightedCondition<W> one(BoundedSemiring<W> values) {
		return of(values, Residues.TRUE, values.one());
	}

	/** One derivation: its region and its value. A value of 0 is no piece. */
	public static <W> WeightedCondition<W> of(BoundedSemiring<W> values, Residues region, W value) {
		return normal(values, Vector.of(Tuple.of(region, value)));
	}

	/** The semiring of weighted conditions over {@code values}; bounded because {@code values} is. */
	public static <W> BoundedSemiring<WeightedCondition<W>> ring(BoundedSemiring<W> values) {
		return new Ring<>(values);
	}

	/** ⊕: the union of pieces in normal form. Identity-preserving when absorbed. */
	public WeightedCondition<W> or(WeightedCondition<W> other) {
		WeightedCondition<W> result = normal(values, pieces.appendAll(other.pieces));
		return result.equals(this) ? this : result;
	}

	/** ⊗: the cross product of region meets, values multiplied, in normal form. */
	public WeightedCondition<W> and(WeightedCondition<W> other) {
		Vector<Tuple2<Residues, W>> product = Vector.empty();
		for (Tuple2<Residues, W> a : pieces) {
			for (Tuple2<Residues, W> b : other.pieces) {
				product = product.append(Tuple.of(a._1.meet(b._1), values.times(a._2, b._2)));
			}
		}
		return normal(values, product);
	}

	/** The value hit the top: no future ⊕ can move it — final on arrival. */
	public boolean isOne() {
		return pieces.size() == 1 && pieces.get(0)._1.isTrue()
				&& pieces.get(0)._2.equals(values.one());
	}

	public Vector<Tuple2<Residues, W>> pieces() {
		return pieces;
	}

	@Override
	public WeightedCondition<W> combine(WeightedCondition<W> other) {
		return or(other);
	}

	private static <W> WeightedCondition<W> normal(BoundedSemiring<W> values, Vector<Tuple2<Residues, W>> raw) {
		Vector<Tuple2<Residues, W>> regions = byRegion(values, raw);
		Vector<Tuple2<Residues, W>> kept = Vector.empty();
		for (Tuple2<Residues, W> piece : regions) {
			W around = values.zero();
			for (Tuple2<Residues, W> wider : regions) {
				if (wider != piece && piece._1.leq(wider._1)) {
					around = values.plus(around, wider._2);
				}
			}
			W value = values.plus(around, piece._2);
			if (!value.equals(around)) {
				kept = kept.append(Tuple.of(piece._1, value));
			}
		}
		return new WeightedCondition<>(values, kept);
	}

	/** One piece per region, in order of first arrival, its values summed. */
	private static <W> Vector<Tuple2<Residues, W>> byRegion(BoundedSemiring<W> values, Vector<Tuple2<Residues, W>> raw) {
		Vector<Tuple2<Residues, W>> regions = Vector.empty();
		for (Tuple2<Residues, W> piece : raw) {
			int at = regions.indexWhere(seen -> same(seen._1, piece._1));
			regions = at < 0
					? regions.append(piece)
					: regions.update(at, Tuple.of(regions.get(at)._1, values.plus(regions.get(at)._2, piece._2)));
		}
		return regions;
	}

	private static boolean same(Residues a, Residues b) {
		return a.equals(b) || a.leq(b) && b.leq(a);
	}

	/** The weighted constraint ring; star is degenerate through {@link BoundedSemiring}. */
	private static final class Ring<W> implements BoundedSemiring<WeightedCondition<W>> {

		private final BoundedSemiring<W> values;

		private Ring(BoundedSemiring<W> values) {
			this.values = values;
		}

		@Override
		public WeightedCondition<W> zero() {
			return WeightedCondition.zero(values);
		}

		@Override
		public WeightedCondition<W> one() {
			return WeightedCondition.one(values);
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
