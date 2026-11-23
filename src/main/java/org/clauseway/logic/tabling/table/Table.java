package org.clauseway.logic.tabling.table;

// ABOUTME: Maps tabled goal calls to their table entries for the duration of one solve.
// ABOUTME: Rides the package's store map and delegates per-step decisions to its mode.

import org.clauseway.logic.solving.Call;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.goals.Packaged;
import org.clauseway.logic.tabling.Tabling;
import org.clauseway.logic.solving.Residues;
import org.clauseway.logic.solving.WeightedCondition;
import org.clauseway.logic.tabling.subsumption.SubsumptionMap;
import org.clauseway.logic.unification.terms.Reified;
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
 * handed out by finality. The table carries the weight ring the cells fold
 * by and the accessors of the derivation's running value; plain tabling is
 * the ring of presence. {@link Tabling} asks the table at each step.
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

	/** The weight ring and the running value's accessors. */
	private final Streaming mode;

	/** Why tabling is refused under this table, or null when it is allowed. */
	private final String tablingForbidden;

	private Table(Streaming mode, String tablingForbidden) {
		this.mode = mode;
		this.tablingForbidden = tablingForbidden;
	}

	/** Plain tabling: regions present or absent, and no running value to thread. */
	public static Table empty() {
		return new Table(Streaming.plain(), null);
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
		return new Table(new Streaming(semiring, weightReader, weightWriter), null);
	}

	/**
	 * A weighted solve that CANNOT thread weights through tabling — the plain
	 * {@code solve}/{@code solveEach}, whose semiring may be non-idempotent or
	 * unbounded. It presents as a plain table but refuses an actual tabled
	 * call, so dropped weights fail loudly instead of silently miscomputing.
	 */
	public static Table refusingTabling(String reason) {
		return new Table(Streaming.plain(), reason);
	}

	/** Loud failure when a tabled call runs under a table that cannot support it. */
	public void assertTablingAllowed() {
		if (tablingForbidden != null) {
			throw new IllegalStateException(tablingForbidden);
		}
	}

	// ---- the per-step decisions ----

	/** The anonymous master's starting package, stamped as a body. */
	public Knowledge bodyState(Knowledge callerPkg) {
		// the delivery-boundary bit: every body package says so (InBody)
		return mode.bodyState(callerPkg).putStore(InBody.MARKER);
	}

	/** The reader's state after taking in one piece of a cached answer, at that piece's value. */
	public Knowledge absorb(Knowledge unifiedPkg, Object pieceValue) {
		return mode.absorb(unifiedPkg, pieceValue);
	}

	/** What the cell caches for an answer the body derived: its region at its running value. */
	public WeightedCondition<Object> capture(Knowledge answerPkg, Residues residues) {
		return mode.capture(answerPkg, residues);
	}

	// ---- entries ----

	/**
	 * Get or create a table entry for the given call.
	 * If this is the first time we've seen this call, a new TableEntry is created.
	 */
	public TableEntry<Object> getOrCreateEntry(Call<?> call) {
		return entries.computeIfAbsent(call, c -> {
			TableEntry<Object> entry = new TableEntry<>(c, mode.semiring());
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
