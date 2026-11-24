package org.clauseway.logic.solving;

// ABOUTME: One accumulated value per measure a query computes, combined
// ABOUTME: measure by measure, so one pass computes many things.

import java.util.function.Function;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.goals.Packaged;
import org.clauseway.vavr.collection.Array;
import org.clauseway.vavr.collection.LinkedHashMap;

/**
 * A bundle of weighted computations threaded through one search: each
 * {@link Measure} keeps its own running value under its semiring. Rides the
 * {@link Packaged package} so branches carry independent values for free.
 *
 * <p>Bundles combine themselves: {@link #plus} and {@link #times} act
 * measure by measure, each under its measure's own ring. Every ring is
 * bounded, so the bundle at {@link #one()} is the best there is and a
 * value that reached it cannot move. Build a factor-site value from
 * {@link #of} and override the measures it speaks to; the rest stay at
 * their neutral one, so a site says nothing about the measures it does not
 * mention.
 */
@RequiredArgsConstructor
@EqualsAndHashCode
public final class Measures implements Packaged {

	/** Whether a region is proven at all. */
	public static final Measure<Boolean> PRESENT = Measure.of(Measures.class, "present", Semirings.BOOLEAN);

	/** Presence alone: a bundle that says only that a region is proven. */
	public static final Measures PRESENCE = of(PRESENT);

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

	/**
	 * {@code pkg} with this value multiplied into its running value, measure
	 * by measure. A measure the running value does not hold is left out, and
	 * a package that computes nothing is left as it is.
	 */
	public Knowledge takenInto(Knowledge pkg) {
		return pkg.updateStore(Measures.class, running -> running.times(this));
	}

	/**
	 * A bundle of {@code measures}, each at its ring's one: where a
	 * derivation's running value starts.
	 */
	public static Measures of(Measure<?>... measures) {
		return new Measures(distinct(measures).toJavaStream()
				.collect(LinkedHashMap.collector(
						Function.identity(),
						measure -> measure.getRing().one())));
	}

	/** ⊕ measure by measure: the better value of each. Both bundles hold every measure of this one. */
	public Measures plus(Measures value) {
		return new Measures(values.keySet().toJavaStream()
				.collect(LinkedHashMap.collector(
						Function.identity(),
						measure -> plusEntry(measure, this, value))));
	}

	/** ⊗ measure by measure. A measure {@code value} does not hold stays as it is. */
	public Measures times(Measures value) {
		return new Measures(values.keySet().toJavaStream()
				.collect(LinkedHashMap.collector(
						Function.identity(),
						measure -> value.holds(measure) ? timesEntry(measure, this, value) : values.get(measure).get())));
	}

	/** The same measures, each at its ring's one: where a derivation's running value starts. */
	public Measures one() {
		return new Measures(values.keySet().toJavaStream()
				.collect(LinkedHashMap.collector(
						Function.identity(),
						m -> m.getRing().one())));
	}

	/** The same measures, each at its ring's zero: a value no derivation holds. */
	public Measures zero() {
		return new Measures(values.keySet().toJavaStream()
				.collect(LinkedHashMap.collector(
						Function.identity(),
						m -> m.getRing().zero())));
	}

	/** Every measure is at its best: no ⊕ can move this value. */
	public boolean isOne() {
		return values.forAll(entry -> entry._1.getRing().one().equals(entry._2));
	}

	/** Every measure is at its ring's zero. */
	public boolean isZero() {
		return values.forAll(entry -> entry._1.getRing().zero().equals(entry._2));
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
				.collect(java.util.stream.Collectors.joining(", ", "[", "]"));
	}

	/** The measures in order, refusing one identity stated twice. */
	private static Array<Measure<?>> distinct(Measure<?>... measures) {
		Array<Measure<?>> seen = Array.empty();
		for (Measure<?> measure : measures) {
			if (seen.contains(measure)) {
				throw new IllegalArgumentException("a bundle holds " + measure + " twice");
			}
			seen = seen.append(measure);
		}
		return seen;
	}

	private static <S> S plusEntry(Measure<S> measure, Measures a, Measures b) {
		return measure.getRing().plus(a.get(measure), b.get(measure));
	}

	private static <S> S timesEntry(Measure<S> measure, Measures a, Measures b) {
		return measure.getRing().times(a.get(measure), b.get(measure));
	}
}
