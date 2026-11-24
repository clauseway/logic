package org.clauseway.logic.solving;

// ABOUTME: A cell value in the constraint semiring: an answer's proven regions, each
// ABOUTME: with the value it holds at, kept in one normal form; ground truth is 1.

import java.util.stream.Collectors;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semilattice;
import org.clauseway.logic.constraints.store.Atom;
import org.clauseway.vavr.Tuple;
import org.clauseway.vavr.Tuple2;
import org.clauseway.vavr.collection.HashMap;
import org.clauseway.vavr.collection.Vector;

/**
 * What an entry has PROVEN about a term, and how good each proof is: a set
 * of PIECES, each a {@link Residues} region — one derivation's conjunct —
 * with a {@link Measures} of a bounded product. A point of the term's
 * space is worth the ⊕ of the values of every piece whose region holds it.
 *
 * <p>The NORMAL FORM makes that reading the value's identity:
 * <ul>
 * <li>a piece carries the ⊕ of its own value and the values of every wider
 * piece, because its points lie in those too;</li>
 * <li>a piece is dropped when the wider pieces together already give that
 * value, and when its value is 0.</li>
 * </ul>
 * ⊕ is the union of pieces, normalized. ⊗ is the cross product of region
 * meets ({@link Residues#meet} pointwise) with the values multiplied,
 * normalized. 1 is the TRUE region at the product's 1 — a GROUND answer
 * nothing can improve — and it absorbs every piece because the product is
 * bounded: a value that reached 1 can never move, which is why ground
 * answers stream and conditional answers wait for their seal.
 *
 * <p>Over {@link Measures#PRESENCE} every piece holds the same value,
 * and the normal form is ABSORPTION ({@code a ∨ (a ∧ b) = a}): a dominated
 * conjunct contributes nothing and drops, a dominating newcomer evicts
 * what it covers. {@link #ONE}, {@link #ZERO}, {@link #RING} and
 * {@link #of(Residues)} are that case.
 *
 * <p>Equality is the pieces as a map — knowledge, not arrival order. The
 * operational ⊗ runs through the package ({@link Residues#restate} +
 * propagation); {@link #and} is that same conjunction as a value, for the
 * algebra and its laws.
 */
public final class Condition implements Semilattice<Condition> {

	/** TRUE — the single empty conjunct, a ground answer, the absorbing top. */
	public static final Condition ONE = new Condition(Measures.PRESENCE,
			Vector.of(Tuple.of(Residues.TRUE, Measures.PRESENCE.one())));

	/** FALSE — no region proven; the answer is absent. */
	public static final Condition ZERO = new Condition(Measures.PRESENCE, Vector.empty());

	/** The constraint semiring over presence; bounded because 1 ⊕ a = 1 is absorption itself. */
	public static final BoundedSemiring<Condition> RING = new Ring(Measures.PRESENCE);

	private final BoundedSemiring<Measures> semiring;
	/** Pieces in arrival order — iteration and delivery read here. */
	private final Vector<Tuple2<Residues, Measures>> pieces;
	/** The same pieces as knowledge — equality reads here. */
	private final HashMap<Residues, Measures> members;

	private Condition(BoundedSemiring<Measures> semiring, Vector<Tuple2<Residues, Measures>> pieces) {
		this.semiring = semiring;
		this.pieces = pieces;
		this.members = HashMap.ofEntries(pieces);
	}

	/** FALSE over {@code semiring} — no piece; the answer is absent. */
	public static Condition zero(BoundedSemiring<Measures> semiring) {
		return new Condition(semiring, Vector.empty());
	}

	/** TRUE at {@code semiring}'s best value — the absorbing top. */
	public static Condition one(BoundedSemiring<Measures> semiring) {
		return of(semiring, Residues.TRUE, semiring.one());
	}

	/** One derivation's region, present; the TRUE conjunct is {@link #ONE}. */
	public static Condition of(Residues residues) {
		if (residues.isTrue()) {
			return ONE;
		}
		return of(Measures.PRESENCE, residues, Measures.PRESENCE.one());
	}

	/** One derivation: its region and its value. A value of 0 is no piece. */
	public static Condition of(BoundedSemiring<Measures> semiring, Residues region, Measures value) {
		if (semiring == Measures.PRESENCE && region.isTrue() && value.equals(semiring.one())) {
			return ONE;
		}
		return zero(semiring).orPiece(region, value);
	}

	/** The semiring of conditions over {@code semiring}; bounded because {@code semiring} is. */
	public static BoundedSemiring<Condition> ring(BoundedSemiring<Measures> semiring) {
		return new Ring(semiring);
	}

	/** ⊕: the union of pieces in normal form. Identity-preserving when absorbed. */
	public Condition or(Condition other) {
		Condition result = this;
		for (Tuple2<Residues, Measures> piece : other.pieces) {
			result = result.orPiece(piece._1, piece._2);
		}
		return result;
	}

	/** ⊗: the cross product of region meets, values multiplied, in normal form. */
	public Condition and(Condition other) {
		Condition result = zero(semiring);
		for (Tuple2<Residues, Measures> a : pieces) {
			for (Tuple2<Residues, Measures> b : other.pieces) {
				result = result.orPiece(a._1.meet(b._1), semiring.times(a._2, b._2));
			}
		}
		return result;
	}

	/** The value hit the top: no future ⊕ can move it — final on arrival. */
	public boolean isOne() {
		return pieces.size() == 1 && pieces.get(0)._1.isTrue()
				&& pieces.get(0)._2.equals(semiring.one());
	}

	/** One piece that holds everywhere: the answer is ground, whatever its value. */
	public boolean isUnconditional() {
		return pieces.size() == 1 && pieces.get(0)._1.isTrue();
	}

	/**
	 * The regions dropped: one piece that holds everywhere, at the best
	 * value any region held. A condition with no piece stays absent.
	 */
	public Condition unconditional() {
		return of(semiring, Residues.TRUE, pieces.map(piece -> piece._2).fold(semiring.zero(), semiring::plus));
	}

	/** The values dropped: the same regions, each present and nothing more. */
	public Condition unweighted() {
		return pieces.map(piece -> of(piece._1)).fold(ZERO, Condition::or);
	}

	/** The regions with their values, in arrival order. */
	public Vector<Tuple2<Residues, Measures>> pieces() {
		return pieces;
	}

	/** The regions alone, in arrival order. */
	public Vector<Residues> conjuncts() {
		return pieces.map(Tuple2::_1);
	}

	@Override
	public Condition combine(Condition other) {
		return or(other);
	}

	/**
	 * Direct absorption: every piece of mine adds nothing to {@code other}
	 * — the ⊕ order answered without building the join.
	 */
	@Override
	public boolean absorbedBy(Condition other) {
		return pieces.forAll(mine -> other.orPiece(mine._1, mine._2) == other);
	}

	/**
	 * One more piece into a value already in normal form. Only the new
	 * piece and the pieces narrower than it can change: the rest neither
	 * lie inside its region nor are covered by it.
	 */
	private Condition orPiece(Residues region, Measures arriving) {
		int at = pieces.indexWhere(piece -> same(piece._1, region));
		// what a point of this region is worth before the arrival
		Measures covered = at >= 0 ? pieces.get(at)._2 : sumOfSubsumers(pieces, region);
		Measures value = semiring.plus(covered, arriving);
		if (value.equals(covered)) {
			return this;
		}
		Vector<Tuple2<Residues, Measures>> grown = at >= 0
				? pieces.update(at, Tuple.of(pieces.get(at)._1, value))
				: pieces.append(Tuple.of(region, value));
		Vector<Tuple2<Residues, Measures>> kept = Vector.empty();
		for (Tuple2<Residues, Measures> piece : grown) {
			if (narrower(piece._1, region)) {
				// a narrower piece lies inside the arrival's region, so it takes the arrival in
				Measures inside = semiring.plus(piece._2, arriving);
				if (!inside.equals(sumOfSubsumers(grown, piece._1))) {
					kept = kept.append(Tuple.of(piece._1, inside));
				}
			} else {
				kept = kept.append(piece);
			}
		}
		return new Condition(semiring, kept);
	}

	/** The ⊕ of the values of every piece strictly wider than {@code region}. */
	private Measures sumOfSubsumers(Vector<Tuple2<Residues, Measures>> candidates, Residues region) {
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

	/** The constraint ring over one product; star is degenerate through {@link BoundedSemiring}. */
	private static final class Ring implements BoundedSemiring<Condition> {

		private final Condition zero;
		private final Condition one;

		private Ring(BoundedSemiring<Measures> semiring) {
			boolean presence = semiring == Measures.PRESENCE;
			this.zero = presence ? ZERO : Condition.zero(semiring);
			this.one = presence ? ONE : Condition.one(semiring);
		}

		@Override
		public Condition zero() {
			return zero;
		}

		@Override
		public Condition one() {
			return one;
		}

		@Override
		public Condition plus(Condition a, Condition b) {
			return a.or(b);
		}

		@Override
		public Condition times(Condition a, Condition b) {
			return a.and(b);
		}
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Condition)) {
			return false;
		}
		return members.equals(((Condition) o).members);
	}

	@Override
	public int hashCode() {
		return members.hashCode();
	}

	/** Regions as their sorted atoms, each with the values it holds at when any are computed. */
	@Override
	public String toString() {
		return pieces.isEmpty() ? "0" : pieces
				.map(piece -> (piece._1.isTrue() ? "1" : atoms(piece._1)) + stated(piece._2))
				.mkString(" ∨ ");
	}

	/** The values as a suffix; nothing when presence is all there is. */
	static String stated(Measures value) {
		return value.computesNothing() ? "" : " " + value;
	}

	private static String atoms(Residues region) {
		return region.getTheories().values().toJavaStream()
				.flatMap(t -> t.atoms().toJavaStream())
				.map(Atom::toString)
				.sorted()
				.collect(Collectors.joining(" ∧ "));
	}
}
