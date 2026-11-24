package org.clauseway.logic.tabling.table;

// ABOUTME: Maps tabled goal calls to their table entries for the duration of one solve.
// ABOUTME: Rides the package's store map; a solve reads and grows it through Tabling.

import org.clauseway.logic.solving.Call;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.goals.Packaged;
import org.clauseway.logic.tabling.Tabling;
import org.clauseway.logic.solving.Residues;
import org.clauseway.logic.solving.Condition;
import org.clauseway.logic.solving.Measures;
import org.clauseway.logic.tabling.subsumption.SubsumptionMap;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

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
 * below waits for the seal. The value is the package's running
 * {@link Measures}, which combine themselves measure by measure. Every
 * measure's ring being bounded is the termination guarantee, not a
 * convenience: {@code a* = 1} makes cyclic re-derivation stationary, so
 * streaming through a loop converges. A merely idempotent semiring
 * (provenance) would amplify around the loop forever, so a measure does
 * not carry one. PLAIN tabling is presence alone: the package threads no
 * running value.
 * {@link Tabling} asks the table at each step.
 *
 * <p>It is a {@link Packaged} payload — not a constraint store — so constraint
 * processing ignores it; the store map is only its transport.
 */
public class Table implements Packaged {

	/** Map from calls to their table entries */
	private final ConcurrentHashMap<Call<?>, TableEntry> entries = new ConcurrentHashMap<>();

	/**
	 * Per relation, every entry's argument pattern retrievable by subsumption
	 * (general covers specific). Partitioning by relation lives HERE — the map
	 * itself is one relation-agnostic key space, keyed by the call's identity
	 * token whatever its type.
	 */
	private final ConcurrentHashMap<Object, SubsumptionMap<TableEntry>> subsumption =
			new ConcurrentHashMap<>();

	/** A table with no entry yet. */
	public static Table empty() {
		return new Table();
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
		return callerPkg.updateStore(Measures.class, Measures::one).putStore(InBody.MARKER);
	}

	/**
	 * The body derived an answer: what the cell caches for its term. One
	 * derivation is one piece, the region it holds in at the running value
	 * it carries, presence alone when the package threads none; a ground
	 * answer with every measure at its best is the cell's 1.
	 */
	public Condition capture(Knowledge answerPkg, Residues residues) {
		return Condition.of(residues, answerPkg.getStores().get(Measures.class)
				.map(Measures.class::cast)
				.getOrElse(Measures.PRESENCE));
	}

	// ---- entries ----

	/**
	 * Get or create a table entry for the given call.
	 * If this is the first time we've seen this call, a new TableEntry is created.
	 */
	public TableEntry getOrCreateEntry(Call<?> call) {
		return entries.computeIfAbsent(call, c -> {
			TableEntry entry = new TableEntry(c);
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
	public TableEntry reusableSubsumer(Call<?> key) {
		TableEntry exact = getEntry(key);
		if (exact != null) {
			return exact;
		}
		SubsumptionMap<TableEntry> patterns = subsumption.get(key.getRelation());
		if (patterns == null) {
			return null;
		}
		for (TableEntry e : patterns.subsumers(key.getArguments())) {
			if (e.getCall().subsumes(key)) {
				return e;
			}
		}
		return null;
	}

	/**
	 * Get an existing table entry, or null if the call hasn't been tabled yet.
	 */
	public Collection<TableEntry> entries() {
		return entries.values();
	}

	/**
	 * A SEALED entry whose call subsumes {@code key}, or null. Retrieval by the
	 * subsumption trie ({@link SubsumptionMap}); runs only on exact misses.
	 */
	public TableEntry findSealedSubsumer(Call<?> key) {
		SubsumptionMap<TableEntry> patterns = subsumption.get(key.getRelation());
		if (patterns == null) {
			return null;
		}
		for (TableEntry e : patterns.subsumers(key.getArguments())) {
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

	public TableEntry getEntry(Call<?> call) {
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
