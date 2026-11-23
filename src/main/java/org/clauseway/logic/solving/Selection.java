package org.clauseway.logic.solving;

// ABOUTME: The middle of the select pipeline, where the user chooses the
// ABOUTME: reading: extraction (enforced default, raw explicit) and
// ABOUTME: multiplicity (distinct default, all explicit); stream() delivers values, rows() rows.

import static org.clauseway.logic.unification.terms.LVal.lval;

import org.clauseway.functional.Exceptions;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.constraints.Constraints;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.unification.terms.Reified;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.logic.weight.SemiringStore;
import org.clauseway.vavr.Tuple2;
import org.clauseway.vavr.collection.Vector;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * A {@link Query#select} with its reading still open — the two switches are
 * the user's, because different consumers want different answers from the
 * same question:
 *
 * <ul>
 * <li>EXTRACTION — {@code enforced} (default): stores commit their
 * constraints about the selected variables before capture, the same stage a
 * regular reify runs; domains label into ground rows, surviving residues
 * guard them. {@link #raw()}: capture the REGION each derivation denotes,
 * labelling deferred — the produce seam's reading (caches, data planes).</li>
 * <li>MULTIPLICITY — {@code distinct} (default): alpha-equal images fold
 * into one row, conditions joined by ⊕. {@link #all()}: one row per
 * derivation, duplicates included — the derivation view, streamed lazily.</li>
 * </ul>
 *
 * {@link #stream()} delivers under the query's driver; closing the stream
 * closes the driver. The distinct reading needs exhaustion, so its stream
 * is computed at the call; the all reading stays lazy. What streams is the
 * solution itself for {@link Query#select(Unifiable, Unifiable...)}, or the
 * value a {@link Selector} builds from it for {@link Query#select(Selector)};
 * {@link #rows()} is the same selection unmapped, for a reading the
 * selector's is not.
 *
 * @param <D> what one solution streams as
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class Selection<D> {

	private final Query query;
	private final List<Unifiable<?>> keys;
	private final List<String> names;
	private final boolean raw;
	private final boolean bag;
	private final Function<Row, D> reading;

	/** Capture regions instead of enforcing: the produce seam's reading. */
	public Selection<D> raw() {
		return new Selection<>(query, keys, names, true, bag, reading);
	}

	/** One row per derivation, duplicates included: the derivation view. */
	public Selection<D> all() {
		return new Selection<>(query, keys, names, raw, true, reading);
	}

	/** The rows, under the chosen reading. */
	public Stream<D> stream() {
		return rows().map(reading);
	}

	/** The rows unmapped, under the chosen reading. */
	public Stream<Row> rows() {
		Unifiable<Object> anchor = lval(Tuple.ofAll(
				keys.stream().map(Unifiable::getObjectTerm).toArray()));
		Cont<Derivation, Nothing> derivations = Cont.suspend(k -> query.run()
				.apply(world -> extracted(world, anchor, k)));
		if (bag) {
			return Query.harvest(derivations, query.factory())
					.map(d -> new Row(keys, names, d.answer, d.pieces()));
		}
		try (Stream<Derivation> all = Query.harvest(derivations, query.factory())) {
			return query.bounded() == null
					? regions(all, anchor)
					: valued(all, anchor, query.bounded());
		}
	}

	/** The distinct reading of a solve that carries no bounded value: regions joined per image. */
	private Stream<Row> regions(Stream<Derivation> all, Unifiable<Object> anchor) {
		JoinMap<Reified<?>, Condition> folded = all.reduce(
				JoinMap.empty(Condition.RING),
				(map, d) -> map.append(d.answer.getReified(), d.answer.getCondition()).getOrElse(map),
				Exceptions.throwingBiOp(UnsupportedOperationException::new));
		return IntStream.range(0, folded.size())
				.mapToObj(folded::get)
				.map(entry -> new Row(keys, names,
						Answer.of(anchor, entry._1, entry._2), Vector.empty()))
				.collect(Collectors.toList())
				.stream();
	}

	/**
	 * The distinct reading under a bounded ring: the query is one more
	 * cell. Each derivation is a piece, its region at its value, and the
	 * pieces of one image fold by ⊕, so an image derived at several values
	 * is one row at the best of them.
	 */
	private Stream<Row> valued(Stream<Derivation> all, Unifiable<Object> anchor,
			BoundedSemiring<SemiringStore> ring) {
		JoinMap<Reified<?>, WeightedCondition<SemiringStore>> folded = all.reduce(
				JoinMap.empty(WeightedCondition.ring(ring)),
				(map, d) -> d.answer.getCondition().conjuncts().foldLeft(map,
						(grown, region) -> grown.append(d.answer.getReified(),
								WeightedCondition.of(ring, region, d.value)).getOrElse(grown)),
				Exceptions.throwingBiOp(UnsupportedOperationException::new));
		return IntStream.range(0, folded.size())
				.mapToObj(folded::get)
				// a derivation at the ring's 0 is no piece: the image is absent
				.filter(entry -> !entry._2.pieces().isEmpty())
				.map(entry -> new Row(keys, names,
						Answer.of(anchor, entry._1, entry._2.pieces().foldLeft(Condition.ZERO,
								(regions, piece) -> regions.or(Condition.of(piece._1)))),
						entry._2.pieces()))
				.collect(Collectors.toList())
				.stream();
	}

	private Fiber<Nothing> extracted(Knowledge world, Unifiable<Object> anchor,
			Fiber.Fn<Derivation, Nothing> k) {
		if (raw) {
			return captured(world, anchor, k);
		}
		return Constraints.enforced(world, anchor)
				.apply(committed -> captured(committed, anchor, k));
	}

	private static Fiber<Nothing> captured(Knowledge world, Unifiable<Object> anchor,
			Fiber.Fn<Derivation, Nothing> k) {
		SemiringStore value = world.getStores().get(SemiringStore.class)
				.map(SemiringStore.class::cast).getOrElse((SemiringStore) null);
		return Answer.<Unifiable<?>> capture(anchor, world, anchor)
				.flatMap(answer -> k.apply(new Derivation(answer, value)));
	}

	/** One derivation at the query's output: its answer, and the value its world carries when the solve is weighed. */
	@RequiredArgsConstructor
	private static final class Derivation {
		private final Answer<Unifiable<?>> answer;
		private final SemiringStore value;

		/** The answer's regions, each at this derivation's value; none when the solve is not weighed. */
		Vector<Tuple2<Residues, SemiringStore>> pieces() {
			return value == null
					? Vector.empty()
					: answer.getCondition().conjuncts().map(region -> org.clauseway.vavr.Tuple.of(region, value));
		}
	}
}
