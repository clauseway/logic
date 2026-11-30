package org.clauseway.logic.solving;

// ABOUTME: A cell value in the constraint semiring: an answer's proven regions, each
// ABOUTME: with the value it holds at, kept in one normal form; ground truth is 1.

import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semilattice;
import org.clauseway.logic.constraints.store.Atom;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.vavr.Tuple;
import org.clauseway.vavr.Tuple2;
import org.clauseway.vavr.collection.HashMap;
import org.clauseway.vavr.collection.Vector;
import org.clauseway.vavr.control.Option;

/**
 * What an entry has PROVEN about a term, and how good each proof is: a set
 * of PIECES, each a {@link Residues} region — one derivation's conjunct —
 * with the {@link Measures} it holds at. A point of the term's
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
 * normalized. 1 is the TRUE region with every measure at its best — a
 * GROUND answer nothing can improve — and it absorbs every piece because
 * every measure's ring is bounded: a value that reached 1 can never move,
 * which is why ground answers stream and conditional answers wait for
 * their seal. A condition knows its measures from its pieces, so it
 * answers {@link #isOne()} by itself; the condition with no piece holds
 * no measure and is 0 whatever is computed.
 *
 * <p>Over {@link Measures#PRESENCE} every piece holds the same value,
 * and the normal form is ABSORPTION ({@code a ∨ (a ∧ b) = a}): a dominated
 * conjunct contributes nothing and drops, a dominating newcomer evicts
 * what it covers. {@link #ONE}, {@link #RING} and {@link #of(Residues)}
 * are that case.
 *
 * <p>Equality is the pieces as a map — knowledge, not arrival order. The
 * operational ⊗ runs through the package ({@link Residues#restate} +
 * propagation); {@link #and} is that same conjunction as a value, for the
 * algebra and its laws.
 */
public final class Condition implements Semilattice<Condition> {

	/** TRUE — the single empty conjunct, a ground answer, the absorbing top. */
	public static final Condition ONE = new Condition(Vector.of(Tuple.of(Residues.TRUE, Measures.PRESENCE)));

	/** FALSE — no region proven; the answer is absent. */
	public static final Condition ZERO = new Condition(Vector.empty());

	/** The constraint semiring over presence; bounded because 1 ⊕ a = 1 is absorption itself. */
	public static final BoundedSemiring<Condition> RING = new Ring(ONE);

	/** Pieces in arrival order — iteration and delivery read here. */
	private final Vector<Tuple2<Residues, Measures>> pieces;
	/** The same pieces as knowledge — equality reads here. */
	private final HashMap<Residues, Measures> members;

	private Condition(Vector<Tuple2<Residues, Measures>> pieces) {
		this(pieces, HashMap.ofEntries(pieces));
	}

	private Condition(Vector<Tuple2<Residues, Measures>> pieces, HashMap<Residues, Measures> members) {
		this.pieces = pieces;
		this.members = members;
	}

	/** One derivation's region, present; the TRUE conjunct is {@link #ONE}. */
	public static Condition of(Residues residues) {
		return of(residues, Measures.PRESENCE);
	}

	/** One derivation: its region and its value. A value of 0 is no piece. */
	public static Condition of(Residues region, Measures value) {
		if (region.isTrue() && value.equals(Measures.PRESENCE)) {
			return ONE;
		}
		return ZERO.orPiece(region, value);
	}

	/**
	 * What one derivation proves: the region it holds in, at the running
	 * value its package carries — presence alone when the package threads
	 * none.
	 */
	public static Condition capture(Knowledge answerPkg, Residues region) {
		return of(region, answerPkg.getStores().get(Measures.class)
				.map(Measures.class::cast)
				.getOrElse(Measures.PRESENCE));
	}

	/**
	 * The semiring of conditions that hold {@code measures}: its 1 is the
	 * TRUE region with each of them at its best.
	 */
	public static BoundedSemiring<Condition> ring(Measures measures) {
		return new Ring(of(Residues.TRUE, measures.one()));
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
		Condition result = ZERO;
		for (Tuple2<Residues, Measures> a : pieces) {
			for (Tuple2<Residues, Measures> b : other.pieces) {
				result = result.orPiece(a._1.meet(b._1), a._2.times(b._2));
			}
		}
		return result;
	}

	/** The value hit the top: no future ⊕ can move it — final on arrival. */
	public boolean isOne() {
		return pieces.size() == 1 && pieces.get(0)._1.isTrue()
				&& pieces.get(0)._2.isOne();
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
		return pieces.map(piece -> piece._2).reduceOption(Measures::plus)
				.map(best -> of(Residues.TRUE, best))
				.getOrElse(this);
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
		return pieces.forAll(mine -> other.gives(mine._1, mine._2));
	}

	/**
	 * Whether the points of {@code region} are already worth {@code value}
	 * here: the pieces that hold all of them, together, are not improved
	 * by it. No such piece means the region is not proven here.
	 */
	private boolean gives(Residues region, Measures value) {
		return sumOf(pieces, standingsTo(pieces, region), Standing::holds)
				.exists(worth -> worth.plus(value).equals(worth));
	}

	/**
	 * One more piece into a value already in normal form. Only the new
	 * piece and the pieces narrower than it can change: the rest neither
	 * lie inside its region nor are covered by it.
	 */
	private Condition orPiece(Residues region, Measures arriving) {
		if (arriving.isZero()) {
			return this;
		}
		// each held piece is compared with the region once; every question below reads the answer
		Vector<Standing> standings = standingsTo(pieces, region);
		int at = members.containsKey(region)
				? pieces.indexWhere(piece -> piece._1.equals(region))
				: standings.indexOf(Standing.SAME);
		return at >= 0 ? orHeld(at, arriving, standings) : orFresh(region, arriving, standings);
	}

	/** The region is held: its piece takes the arrival in, and nothing changes when that moves no value. */
	private Condition orHeld(int at, Measures arriving, Vector<Standing> standings) {
		Tuple2<Residues, Measures> held = pieces.get(at);
		Measures value = held._2.plus(arriving);
		if (value.equals(held._2)) {
			return this;
		}
		Tuple2<Residues, Measures> piece = Tuple.of(held._1, value);
		return grown(pieces.update(at, piece), piece, arriving, standings);
	}

	/**
	 * The region is not held: its points are worth what the wider pieces
	 * give, and it becomes a piece only when the arrival improves on that.
	 */
	private Condition orFresh(Residues region, Measures arriving, Vector<Standing> standings) {
		Option<Measures> covered = sumOf(pieces, standings, Standing.WIDER::equals);
		Measures value = covered.map(worth -> worth.plus(arriving)).getOrElse(arriving);
		if (covered.contains(value)) {
			return this;
		}
		Tuple2<Residues, Measures> piece = Tuple.of(region, value);
		return grown(pieces.append(piece), piece, arriving, standings);
	}

	/** The pieces with the arrival placed, every narrower piece taking it in. */
	private Condition grown(Vector<Tuple2<Residues, Measures>> grown, Tuple2<Residues, Measures> piece,
			Measures arriving, Vector<Standing> standings) {
		if (!standings.contains(Standing.NARROWER)) {
			return new Condition(grown, members.put(piece._1, piece._2));
		}
		return new Condition(grown.zipWithIndex().flatMap(held ->
				held._2 < standings.size() && standings.get(held._2) == Standing.NARROWER
						? takingIn(grown, held._1, arriving)
						: Vector.of(held._1)));
	}

	/**
	 * A narrower piece lies inside the arrival's region, so it takes the
	 * arrival in; it is dropped when the wider pieces already give that value.
	 */
	private static Vector<Tuple2<Residues, Measures>> takingIn(
			Vector<Tuple2<Residues, Measures>> grown, Tuple2<Residues, Measures> piece, Measures arriving) {
		Measures inside = piece._2.plus(arriving);
		return sumOf(grown, standingsTo(grown, piece._1), Standing.WIDER::equals).contains(inside)
				? Vector.empty()
				: Vector.of(Tuple.of(piece._1, inside));
	}

	/** How each of {@code held} stands to {@code region}, in the same order. */
	private static Vector<Standing> standingsTo(Vector<Tuple2<Residues, Measures>> held, Residues region) {
		return held.map(piece -> Standing.of(piece._1, region));
	}

	/** The ⊕ of the values of the pieces whose standing is {@code counted}; none when no piece's is. */
	private static Option<Measures> sumOf(Vector<Tuple2<Residues, Measures>> held, Vector<Standing> standings,
			Predicate<Standing> counted) {
		return held.zip(standings)
				.filter(piece -> counted.test(piece._2))
				.map(piece -> piece._1._2)
				.reduceOption(Measures::plus);
	}

	/** How a held region stands to another: the two containments, each asked once. */
	private enum Standing {
		SAME, WIDER, NARROWER, APART;

		static Standing of(Residues held, Residues region) {
			boolean covers = region.leq(held);
			boolean covered = held.leq(region);
			if (covers) {
				return covered ? SAME : WIDER;
			}
			return covered ? NARROWER : APART;
		}

		/** The held region holds every point of the other. */
		boolean holds() {
			return this == SAME || this == WIDER;
		}
	}

	/** The constraint ring whose 1 is {@code one}; star is degenerate through {@link BoundedSemiring}. */
	private static final class Ring implements BoundedSemiring<Condition> {

		private final Condition one;

		private Ring(Condition one) {
			this.one = one;
		}

		@Override
		public Condition zero() {
			return ZERO;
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
