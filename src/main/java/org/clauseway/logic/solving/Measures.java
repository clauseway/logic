package org.clauseway.logic.solving;

// ABOUTME: One accumulated value per measure a query computes — the product
// ABOUTME: semiring reified, so one pass computes many things.

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.IdempotentSemiring;
import org.clauseway.functional.algebra.Semiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.goals.Packaged;
import org.clauseway.logic.tabling.table.Table;
import org.clauseway.vavr.collection.Array;
import org.clauseway.vavr.collection.LinkedHashMap;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;

/**
 * A bundle of weighted computations threaded through one search: each
 * {@link Measure} keeps its own running value under its semiring. Rides the
 * {@link Packaged package} so branches carry independent values for free.
 *
 * <p>The bundle is operated on by the PRODUCT semiring ({@link #product}),
 * whose ⊕/⊗ act measure by measure. Every bundle in circulation is COMPLETE
 * — it holds a value for every measure of its product — because they all
 * descend from the product's {@link Semiring#one() one}/{@link Semiring#zero()
 * zero} and its operations. Build a factor-site value from {@code one()} and
 * override the measures it speaks to; the rest stay at their neutral
 * {@code one()}, so a site says nothing about the measures it does not
 * mention.
 */
@RequiredArgsConstructor
@EqualsAndHashCode
public final class Measures implements Packaged {

	/** Whether a region is proven at all. */
	public static final Measure<Boolean> PRESENT = Measure.of(Measures.class, "present", Semirings.BOOLEAN);

	/**
	 * The product of presence alone: a bundle that says only that a region is
	 * proven. The ring of a query that computes no value.
	 */
	public static final BoundedSemiring<Measures> PRESENCE = boundedProduct(PRESENT);

	private final LinkedHashMap<Measure<?>, Object> values;

	/** Whether this bundle keeps a value for {@code measure}. */
	public boolean holds(Measure<?> measure) {
		return values.containsKey(measure);
	}

	/** The value {@code measure} has accumulated in this bundle. */
	@SuppressWarnings("unchecked")
	public <S> S get(Measure<S> measure) {
		return (S) values.get(measure)
				.getOrElseThrow(() -> new IllegalArgumentException(
						"no value is computed for " + measure));
	}

	/** This bundle with {@code measure}'s value replaced by {@code value}. */
	public <S> Measures with(Measure<S> measure, S value) {
		return new Measures(values.put(measure, value));
	}

	/** Presence is all this bundle says: no value is computed. */
	public boolean computesNothing() {
		return values.keySet().forAll(PRESENT::equals);
	}

	/** The computed values by name; presence is left out. */
	@Override
	public String toString() {
		return values.toJavaStream()
				.filter(entry -> !PRESENT.equals(entry._1))
				.map(entry -> entry._1.getName() + ": " + entry._2)
				.collect(java.util.stream.Collectors.joining(", ", "{", "}"));
	}

	/**
	 * The product semiring over {@code measures}: elements are bundles holding
	 * one value per measure, combined measure by measure. Lawful whenever each
	 * measure's ring is (a product of semirings is a semiring).
	 */
	public static Semiring<Measures> product(Measure<?>... measures) {
		return new Product(distinct(measures));
	}

	/**
	 * The table a weighted solve seeds — how tabled calls treat values under
	 * this ring. A plain semiring cannot thread values through tabled calls,
	 * so its table refuses tabling outright.
	 */
	public static Table table(Semiring<Measures> ring) {
		return Table.refusingTabling(
				"weighted tabling needs solveBounded; "
						+ "solve/solveEach do not thread weights through tabled calls");
	}

	/** A table whose cell folds by {@code product} and whose running value is the bundle. */
	public static Table table(BoundedSemiring<Measures> product) {
		return Table.weighted(
				product,
				p -> p.getStores().get(Measures.class).map(Measures.class::cast).getOrElse(product.one()),
				(p, v) -> p.putStore(v));
	}

	/**
	 * The product as an {@link IdempotentSemiring} — its ⊕ is idempotent
	 * because every measure's is, which is what tabling's answer cell demands
	 * (a non-idempotent measure would never let the fixpoint converge).
	 */
	public static IdempotentSemiring<Measures> idempotentProduct(Measure<?>... measures) {
		return new IdempotentProduct(distinct(requiring(IdempotentSemiring.class, "idempotent", measures)));
	}

	/**
	 * The product as a {@link BoundedSemiring} — bounded because every measure
	 * is (1 is the top measure by measure), so its star is the degenerate
	 * {@code a* = 1} and streaming tabling terminates. The type
	 * {@code solveBounded} demands.
	 */
	public static BoundedSemiring<Measures> boundedProduct(Measure<?>... measures) {
		return new BoundedProduct(distinct(requiring(BoundedSemiring.class, "bounded", measures)));
	}

	/** The measures in order, refusing one identity stated twice. */
	private static Array<Measure<?>> distinct(Measure<?>... measures) {
		Array<Measure<?>> seen = Array.empty();
		for (Measure<?> measure : measures) {
			if (seen.contains(measure)) {
				throw new IllegalArgumentException("a product holds " + measure + " twice");
			}
			seen = seen.append(measure);
		}
		return seen;
	}

	private static Measure<?>[] requiring(Class<?> kind, String property, Measure<?>... measures) {
		for (Measure<?> measure : measures) {
			if (!kind.isInstance(measure.getRing())) {
				throw new IllegalArgumentException("the ring of " + measure + " is not " + property);
			}
		}
		return measures;
	}

	private static class Product implements Semiring<Measures> {
		private final Array<Measure<?>> measures;
		private final Measures zero;
		private final Measures one;

		Product(Array<Measure<?>> measures) {
			this.measures = measures;
			this.zero = seed(false);
			this.one = seed(true);
		}

		@Override
		public Measures zero() {
			return zero;
		}

		@Override
		public Measures one() {
			return one;
		}

		@Override
		public Measures plus(Measures a, Measures b) {
			LinkedHashMap<Measure<?>, Object> m = LinkedHashMap.empty();
			for (Measure<?> measure : measures) {
				m = m.put(measure, plusEntry(measure, a, b));
			}
			return new Measures(m);
		}

		@Override
		public Measures times(Measures a, Measures b) {
			LinkedHashMap<Measure<?>, Object> m = LinkedHashMap.empty();
			for (Measure<?> measure : measures) {
				m = m.put(measure, timesEntry(measure, a, b));
			}
			return new Measures(m);
		}

		private Measures seed(boolean one) {
			LinkedHashMap<Measure<?>, Object> m = LinkedHashMap.empty();
			for (Measure<?> measure : measures) {
				m = m.put(measure, one ? measure.getRing().one() : measure.getRing().zero());
			}
			return new Measures(m);
		}
	}

	private static final class IdempotentProduct extends Product implements IdempotentSemiring<Measures> {
		IdempotentProduct(Array<Measure<?>> measures) {
			super(measures);
		}
	}

	private static final class BoundedProduct extends Product implements BoundedSemiring<Measures> {
		BoundedProduct(Array<Measure<?>> measures) {
			super(measures);
		}
	}

	private static <S> S plusEntry(Measure<S> measure, Measures a, Measures b) {
		return measure.getRing().plus(a.get(measure), b.get(measure));
	}

	private static <S> S timesEntry(Measure<S> measure, Measures a, Measures b) {
		return measure.getRing().times(a.get(measure), b.get(measure));
	}
}
