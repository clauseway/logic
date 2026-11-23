package org.clauseway.logic.tabling.table;

// ABOUTME: One tabled call's entry: its answer cell (what it has found) and its
// ABOUTME: production ledger (what is still working for it), behind one facade.

import org.clauseway.logic.solving.Call;
import org.clauseway.functional.fibers.interpreter.Channel;
import org.clauseway.logic.solving.JoinMap;
import org.clauseway.logic.solving.Residues;
import org.clauseway.logic.solving.WeightedCondition;
import org.clauseway.logic.unification.terms.Reified;
import org.clauseway.vavr.collection.Vector;
import lombok.Getter;

/**
 * A table entry for a specific tabled goal call — the call's notebook.
 *
 * The first invocation becomes the MASTER and executes the body, growing the
 * answer cell; later invocations are CONSUMERS reading its ascent log by
 * cursor, parking at its channel when they catch up. The entry IS a
 * {@link Channel} with this call's domain plugged in: the value is the
 * {@link JoinMap} from reified answer terms (alpha-equivalence rides their
 * equality) to their ⊕-folded cell values, each a {@link WeightedCondition}
 * over the weight ring {@code W}, a consumer is a frame awaiting
 * the cell with its log cursor as the readiness predicate, and the seal is
 * the keys-final flag, fired when the cell's workforce proves that nothing
 * working for this entry can ever grow it again.
 */
public class TableEntry<W> {
	/** The call being tabled */
	@Getter
	private final Call<?> call;

	/**
	 * The answer cell: KEYS-FINAL is its seal (docs/reference/table-completion.md
	 * §5 — upward-closed, racy reads sound: a stale false prices ∞).
	 */
	private final Channel<JoinMap<Reified<?>, WeightedCondition<Residues, W>>> cell;

	/** The cell's ring: weighted conditions over the weight ring. */
	private final WeightedCondition.Ring<Residues, W> semiring;

	public TableEntry(Call<?> call, WeightedCondition.Ring<Residues, W> semiring) {
		this.call = call;
		this.semiring = semiring;
		// consumers are frames awaiting the cell - growth and the seal wake
		// them through the runtime; the call names the channel, so a strand
		// refusal names the entry it starved at
		this.cell = new Channel<>(JoinMap.empty(semiring), call.toString());
	}

	/** The answer cell, as the channel consumers await. */
	public Channel<JoinMap<Reified<?>, WeightedCondition<Residues, W>>> channel() {
		return cell;
	}

	public boolean isComplete() {
		return cell.isSealed();
	}

	/**
	 * The answer as a singleton delta for the master's emit. Dedup is the
	 * cell join's own algebra: a duplicate is an inert fold, an entailed
	 * region is absorbed, a subsuming one evicts — an ascent, and the wake
	 * that goes with it.
	 */
	public JoinMap<Reified<?>, WeightedCondition<Residues, W>> answerDelta(Reified<?> term, WeightedCondition<Residues, W> value) {
		return JoinMap.<Reified<?>, WeightedCondition<Residues, W>> empty(semiring).append(term, value).get();
	}

	/** Answer terms in arrival order. */
	public Vector<Reified<?>> answerTerms() {
		return cell.read().order;
	}

	/** The answers as of now - the initial snapshot a subscription starts from. */
	public JoinMap<Reified<?>, WeightedCondition<Residues, W>> answers() {
		return cell.read();
	}

	/** Deliverable atoms: every answer term counts the pieces of its value. */
	public int getAnswerCount() {
		JoinMap<Reified<?>, WeightedCondition<Residues, W>> answers = cell.read();
		int count = 0;
		for (Reified<?> term : answers.order) {
			count += answers.members.get(term).get().pieces().size();
		}
		return count;
	}

	@Override
	public String toString() {
		return "TableEntry{" +
				"call=" + call +
				", answers=" + getAnswerCount() +
				'}';
	}
}
