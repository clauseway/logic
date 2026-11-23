package org.clauseway.logic.tabling.table;

// ABOUTME: Maps tabled goal calls to their table entries for the duration of one solve.
// ABOUTME: Rides the package's store map and holds the weight ring its cells fold by.

import org.clauseway.logic.solving.Call;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.goals.Packaged;
import org.clauseway.logic.tabling.Tabling;
import org.clauseway.logic.solving.Residues;
import org.clauseway.logic.solving.WeightedCondition;
import org.clauseway.logic.tabling.subsumption.SubsumptionMap;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The table that maps tabled goal calls to their table entries.
 *
 * Each unique call (identified by goal name and reified arguments) gets its
 * own {@link TableEntry} where answers are cached. The table is scoped to a
 * single solve: {@link org.clauseway.logic.solving.Query#root() Query.root()} seeds a fresh one into the root package's
 * store map, and all packages derived during the search share it.
 *
 * <p>Tabling is STREAMING: each answer's value is folded into its cell and
 * handed out by FINALITY — a value at ⊕'s top streams on arrival, anything
 * below waits for the seal. The table carries the weight ring the cells
 * fold by and the accessors of the derivation's running value. Holding a
 * {@link BoundedSemiring} is the termination guarantee, not a convenience:
 * {@code a* = 1} makes cyclic re-derivation stationary, so streaming
 * through a loop converges. A merely idempotent semiring (provenance) would
 * amplify around the loop forever, so tabling does not carry one. PLAIN
 * tabling is the ring of presence, with no running value to thread.
 * {@link Tabling} asks the table at each step.
 *
 * <p>It is a {@link Packaged} payload — not a constraint store — so constraint
 * processing ignores it; the store map is only its transport.
 */
public class Table implements Packaged {

	/** Map from calls to their table entries */
	private final ConcurrentHashMap<Call<?>, TableEntry<Object>> entries = new ConcurrentHashMap<>();

	/**
	 * Per relation, every entry's argument pattern retrievable by subsumption
	 * (general covers specific). Partitioning by relation lives HERE — the map
	 * itself is one relation-agnostic key space, keyed by the call's identity
	 * token whatever its type.
	 */
	private final ConcurrentHashMap<Object, SubsumptionMap<TableEntry<Object>>> subsumption =
			new ConcurrentHashMap<>();

	/** The weight ring: the value a derivation carries and a piece holds. */
	private final BoundedSemiring<Object> semiring;
	/** The cells' ring: each region an answer holds in, with its value in the weight ring. */
	private final WeightedCondition.Ring<Residues, Object> cells;
	private final Function<Knowledge, Object> weightReader;
	private final BiFunction<Knowledge, Object, Knowledge> weightWriter;

	/** Why tabling is refused under this table, or null when it is allowed. */
	private final String tablingForbidden;

	private Table(BoundedSemiring<Object> semiring,
			Function<Knowledge, Object> weightReader,
			BiFunction<Knowledge, Object, Knowledge> weightWriter,
			String tablingForbidden) {
		this.semiring = semiring;
		this.cells = WeightedCondition.ring(Residues.TRUE, semiring);
		this.weightReader = weightReader;
		this.weightWriter = weightWriter;
		this.tablingForbidden = tablingForbidden;
	}

	/** Plain tabling: regions present or absent, and no running value to thread. */
	public static Table empty() {
		return plain(null);
	}

	@SuppressWarnings("unchecked")
	private static Table plain(String tablingForbidden) {
		return new Table((BoundedSemiring<Object>) (BoundedSemiring<?>) Semirings.BOOLEAN,
				p -> true, (p, v) -> p, tablingForbidden);
	}

	/**
	 * Weighted tabling: the answer cell folds by {@code semiring}, and the
	 * accessors read and set the derivation's running value on the package.
	 * Bounded is streaming's termination guarantee ({@code a* = 1}); tabling
	 * carries no ring that is not.
	 */
	public static Table weighted(BoundedSemiring<Object> semiring,
			Function<Knowledge, Object> weightReader,
			BiFunction<Knowledge, Object, Knowledge> weightWriter) {
		return new Table(semiring, weightReader, weightWriter, null);
	}

	/**
	 * A weighted solve that CANNOT thread weights through tabling — the plain
	 * {@code solve}/{@code solveEach}, whose semiring may be non-idempotent or
	 * unbounded. It presents as a plain table but refuses an actual tabled
	 * call, so dropped weights fail loudly instead of silently miscomputing.
	 */
	public static Table refusingTabling(String reason) {
		return plain(reason);
	}

	/** Loud failure when a tabled call runs under a table that cannot support it. */
	public void assertTablingAllowed() {
		if (tablingForbidden != null) {
			throw new IllegalStateException(tablingForbidden);
		}
	}

	// ---- the per-step decisions ----

	/**
	 * The anonymous master's starting package: fresh, caller-agnostic body
	 * state (running value reset to 1), derived from the first caller's
	 * package, whose substitutions carry the call pattern, and stamped as a
	 * body.
	 */
	public Knowledge initialize(Knowledge callerPkg) {
		// the delivery-boundary bit: every body package says so (InBody)
		return weightWriter.apply(callerPkg, semiring.one()).putStore(InBody.MARKER);
	}

	/**
	 * The reader's state after taking in one piece of a cached answer: the
	 * piece's region was imposed by the delivery's restate, and its value
	 * is multiplied into the running value here.
	 */
	public Knowledge absorb(Knowledge unifiedPkg, Object pieceValue) {
		return weightWriter.apply(unifiedPkg, semiring.times(weightReader.apply(unifiedPkg), pieceValue));
	}

	/**
	 * The body derived an answer: what the cell caches for its term. One
	 * derivation is one piece, the region it holds in at the running value
	 * it carries; a ground answer at the ring's 1 is the cell's 1.
	 */
	public WeightedCondition<Residues, Object> capture(Knowledge answerPkg, Residues residues) {
		return cells.of(residues, weightReader.apply(answerPkg));
	}

	// ---- entries ----

	/**
	 * Get or create a table entry for the given call.
	 * If this is the first time we've seen this call, a new TableEntry is created.
	 */
	public TableEntry<Object> getOrCreateEntry(Call<?> call) {
		return entries.computeIfAbsent(call, c -> {
			TableEntry<Object> entry = new TableEntry<>(c, cells);
			subsumption.computeIfAbsent(c.getRelation(), relation -> new SubsumptionMap<>())
					.put(c.getArguments(), entry);
			return entry;
		});
	}

	/**
	 * An entry whose region CONTAINS {@code key}'s, to consume instead of
	 * minting a fresh master: the exact hit first (tightest, O(1)), else any
	 * containing entry — OPEN included, since joining a wider in-progress
	 * entry is sound mid-stream by the subset property. The entry's answers
	 * are a superset filtered by consumption (unify + the caller's own state).
	 */
	public TableEntry<Object> reusableSubsumer(Call<?> key) {
		TableEntry<Object> exact = getEntry(key);
		if (exact != null) {
			return exact;
		}
		SubsumptionMap<TableEntry<Object>> patterns = subsumption.get(key.getRelation());
		if (patterns == null) {
			return null;
		}
		for (TableEntry<Object> e : patterns.subsumers(key.getArguments())) {
			if (e.getCall().subsumes(key)) {
				return e;
			}
		}
		return null;
	}

	/**
	 * Get an existing table entry, or null if the call hasn't been tabled yet.
	 */
	public Collection<TableEntry<Object>> entries() {
		return entries.values();
	}

	/**
	 * A SEALED entry whose call subsumes {@code key}, or null. Retrieval by the
	 * subsumption trie ({@link SubsumptionMap}); runs only on exact misses.
	 */
	public TableEntry<Object> findSealedSubsumer(Call<?> key) {
		SubsumptionMap<TableEntry<Object>> patterns = subsumption.get(key.getRelation());
		if (patterns == null) {
			return null;
		}
		for (TableEntry<Object> e : patterns.subsumers(key.getArguments())) {
			// the trie prunes by TERM pattern only — the full gate (relation
			// identity, constraint-free-only residues) is Call.subsumes: a
			// constrained entry is NARROWER than its term pattern claims and
			// must never serve a wider caller (silent incompleteness)
			if (e.isComplete() && e.getCall().subsumes(key)) {
				return e;
			}
		}
		return null;
	}

	public TableEntry<Object> getEntry(Call<?> call) {
		return entries.get(call);
	}

	/**
	 * Get the number of distinct calls currently in the table.
	 */
	public int size() {
		return entries.size();
	}

	/**
	 * Check if the table contains an entry for the given call.
	 */
	public boolean contains(Call<?> call) {
		return entries.containsKey(call);
	}

	@Override
	public String toString() {
		return "Table{entries=" + entries.size() + "}";
	}
}
