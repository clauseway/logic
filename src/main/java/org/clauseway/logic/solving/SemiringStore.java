package org.clauseway.logic.solving;

// ABOUTME: One accumulated value per participating semiring, keyed by the ring
// ABOUTME: itself — the product semiring reified, so one pass computes many things.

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
 * participating {@link Semiring} keeps its own running value, keyed by the ring
 * instance (a computation IS its semiring — holding two of the same makes no
 * sense). Rides the {@link Packaged package} so branches carry independent
 * weights for free.
 *
 * <p>The store is operated on by the PRODUCT semiring ({@link #product}), whose
 * ⊕/⊗ act componentwise. Every store in circulation is COMPLETE — it holds a
 * value for every ring in its product — because they all descend from the
 * product's {@link Semiring#one() one}/{@link Semiring#zero() zero} and its
 * componentwise operations. Build a factor-site weight from {@code one()} and
 * override the rings it speaks to; the rest stay at their neutral {@code one()},
 * so a site says nothing about the computations it does not mention.
 */
@RequiredArgsConstructor
@EqualsAndHashCode
public final class SemiringStore implements Packaged {

	/**
	 * The product of presence alone: a store that says only that a region is
	 * proven. The ring of a query that computes no value.
	 */
	public static final BoundedSemiring<SemiringStore> PRESENCE = boundedProduct(Semirings.BOOLEAN);

	private final LinkedHashMap<Semiring<?>, Object> values;

	/** The value {@code ring} has accumulated in this store. */
	@SuppressWarnings("unchecked")
	public <S> S get(Semiring<S> ring) {
		return (S) values.get(ring)
				.getOrElseThrow(() -> new IllegalArgumentException(
						"store holds no value for " + ring));
	}

	/** This store with {@code ring}'s value replaced by {@code value}. */
	public <S> SemiringStore with(Semiring<S> ring, S value) {
		return new SemiringStore(values.put(ring, value));
	}

	@Override
	public String toString() {
		return values.values().toString();
	}

	/**
	 * The product semiring over {@code rings}: elements are stores holding one
	 * value per ring, combined componentwise. Lawful whenever each ring is
	 * (a product of semirings is a semiring).
	 */
	public static Semiring<SemiringStore> product(Semiring<?>... rings) {
		return new Product(Array.of(rings));
	}

	/**
	 * The table a weighted solve seeds — how tabled calls treat weights under
	 * this ring. A plain semiring cannot thread weights through tabled calls,
	 * so its table refuses tabling outright.
	 */
	public static Table table(Semiring<SemiringStore> ring) {
		return Table.refusingTabling(
				"weighted tabling needs solveBounded; "
						+ "solve/solveEach do not thread weights through tabled calls");
	}

	/** A table whose cell folds by {@code product} and whose running value is the store. */
	public static Table table(BoundedSemiring<SemiringStore> product) {
		return Table.weighted(
				product,
				p -> p.getStores().get(SemiringStore.class).map(SemiringStore.class::cast).getOrElse(product.one()),
				(p, v) -> p.putStore(v));
	}

	/**
	 * The product as an {@link IdempotentSemiring} — its ⊕ is idempotent
	 * because every component's is, which is what tabling's answer cell demands
	 * (a non-idempotent component would never let the fixpoint converge).
	 */
	public static IdempotentSemiring<SemiringStore> idempotentProduct(IdempotentSemiring<?>... rings) {
		Array<Semiring<?>> asSemirings = Array.empty();
		for (IdempotentSemiring<?> ring : rings) {
			asSemirings = asSemirings.append(ring);
		}
		return new IdempotentProduct(asSemirings);
	}

	/**
	 * The product as a {@link BoundedSemiring} — bounded because every component
	 * is (1 is the top componentwise), so its star is the degenerate {@code a* =
	 * 1} and streaming tabling terminates. The type {@code solveBounded} demands.
	 */
	public static BoundedSemiring<SemiringStore> boundedProduct(BoundedSemiring<?>... rings) {
		Array<Semiring<?>> asSemirings = Array.empty();
		for (BoundedSemiring<?> ring : rings) {
			asSemirings = asSemirings.append(ring);
		}
		return new BoundedProduct(asSemirings);
	}

	private static class Product implements Semiring<SemiringStore> {
		private final Array<Semiring<?>> rings;
		private final SemiringStore zero;
		private final SemiringStore one;

		Product(Array<Semiring<?>> rings) {
			this.rings = rings;
			this.zero = seed(false);
			this.one = seed(true);
		}

		@Override
		public SemiringStore zero() {
			return zero;
		}

		@Override
		public SemiringStore one() {
			return one;
		}

		@Override
		public SemiringStore plus(SemiringStore a, SemiringStore b) {
			LinkedHashMap<Semiring<?>, Object> m = LinkedHashMap.empty();
			for (Semiring<?> ring : rings) {
				m = m.put(ring, plusEntry(ring, a, b));
			}
			return new SemiringStore(m);
		}

		@Override
		public SemiringStore times(SemiringStore a, SemiringStore b) {
			LinkedHashMap<Semiring<?>, Object> m = LinkedHashMap.empty();
			for (Semiring<?> ring : rings) {
				m = m.put(ring, timesEntry(ring, a, b));
			}
			return new SemiringStore(m);
		}

		private SemiringStore seed(boolean one) {
			LinkedHashMap<Semiring<?>, Object> m = LinkedHashMap.empty();
			for (Semiring<?> ring : rings) {
				m = m.put(ring, one ? ring.one() : ring.zero());
			}
			return new SemiringStore(m);
		}
	}

	private static final class IdempotentProduct extends Product implements IdempotentSemiring<SemiringStore> {
		IdempotentProduct(Array<Semiring<?>> rings) {
			super(rings);
		}
	}

	private static final class BoundedProduct extends Product implements BoundedSemiring<SemiringStore> {
		BoundedProduct(Array<Semiring<?>> rings) {
			super(rings);
		}
	}

	private static <S> S plusEntry(Semiring<S> ring, SemiringStore a, SemiringStore b) {
		return ring.plus(a.get(ring), b.get(ring));
	}

	private static <S> S timesEntry(Semiring<S> ring, SemiringStore a, SemiringStore b) {
		return ring.times(a.get(ring), b.get(ring));
	}
}
