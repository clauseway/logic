package org.clauseway.logic.constraints;

import org.clauseway.logic.solving.Query;
import org.clauseway.logic.constraints.store.Atom;
import org.clauseway.logic.constraints.store.Constraint;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.clauseway.functional.fibers.Fiber;
import org.clauseway.functional.fibers.schedulers.BreadthFirstScheduler;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.logic.constraints.store.Factor;
import org.clauseway.logic.constraints.store.Renaming;
import org.clauseway.logic.constraints.store.Theory;
import org.clauseway.logic.constraints.store.Revision;
import org.clauseway.logic.constraints.store.Suspension;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.goals.Packaged;
import org.clauseway.logic.tabling.table.Table;
import org.clauseway.logic.unification.terms.LVar;
import org.clauseway.logic.unification.Prefix;
import org.clauseway.logic.unification.terms.Term;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.vavr.collection.LinkedHashSet;
import java.util.Collections;
import java.util.function.BiFunction;
import org.junit.Test;

/**
 * Pins the driver's revision-routing guarantees
 * (docs/reference/constraint-kernel.md): contradictory inferred
 * bindings fail the branch instead of silently keeping the first, agreeing
 * bindings apply once, narrowed payloads broadcast to every store, runs splice
 * only after quiescence, and the agenda never leaks into answers.
 */
public class CapabilityDriverTest {

	/** A test-only constraint domain that emits configured inferences on every prefix. */
	private static abstract class EmittingFactor implements Factor<EmittingFactor> {
		final BiFunction<Prefix, Knowledge, Revision> reaction;
		final BiFunction<Term<?>, Knowledge, Revision> enforcement;

		EmittingFactor(BiFunction<Prefix, Knowledge, Revision> reaction) {
			this(reaction, (x, state) -> Revision.unchanged());
		}

		EmittingFactor(BiFunction<Prefix, Knowledge, Revision> reaction,
				BiFunction<Term<?>, Knowledge, Revision> enforcement) {
			this.reaction = reaction;
			this.enforcement = enforcement;
		}

		@Override
		public Fiber<Revision> normalize(Theory<EmittingFactor> incoming, Prefix prefix, Knowledge state) {
			return Fiber.done(reaction.apply(prefix, state));
		}

		@Override
		public <T> Fiber<Revision> enforce(Theory<EmittingFactor> theory, Term<T> x, Knowledge state) {
			return Fiber.done(enforcement.apply(x, state));
		}

		@Override
		public <A> Term<A> reify(Theory<EmittingFactor> incoming, Term<A> unifiable, Renaming renaming, Knowledge p) {
			return unifiable;
		}

		@Override
		public Fiber<Revision> normalize(Theory<EmittingFactor> incoming,
				LinkedHashSet<Atom<EmittingFactor>> focus, Knowledge state) {
			return null;
		}
	}

	// two distinct classes: the store map is keyed by class
	private static final class FactorA extends EmittingFactor {
		FactorA(BiFunction<Prefix, Knowledge, Revision> r) {
			super(r);
		}

		FactorA(BiFunction<Prefix, Knowledge, Revision> r, BiFunction<Term<?>, Knowledge, Revision> enforcement) {
			super(r, enforcement);
		}
	}

	private static class FactorB extends EmittingFactor {
		FactorB(BiFunction<Prefix, Knowledge, Revision> r) {
			super(r);
		}
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static Knowledge root(Packaged... stores) {
		Knowledge p = Knowledge.empty().withStore(Table.empty());
		for (Packaged s : stores) {
			p = s instanceof Factor
					? p.putStore(s.getClass(), Constraint.of((Theory) Theory.empty(), (Factor) s))
					: p.putStore(s);
		}
		return p;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static Revision.Updated updated(Factor<?> replacement) {
		return Revision.updated(Constraint.of((Theory) Theory.empty(), (Factor) replacement));
	}

	private static long solutions(Knowledge root) {
		Unifiable<Long> x = lvar();
		return Query.of(x.unifies(0L)).from(root).on(BreadthFirstScheduler::new).solve(x)
				.count();
	}

	@Test(timeout = 5000)
	public void aRevisionMayOnlyReplaceItsOwnFactor() {
		// FactorA answers revise with a FactorB replacement: a
		// cross-family swap the driver must refuse by name - putStore would
		// otherwise silently overwrite ANOTHER family's factor
		Knowledge root = root(
				new FactorA((prefix, state) -> updated(
						new FactorB((pf, st) -> Revision.unchanged()))));

		assertThatThrownBy(() -> solutions(root))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("FactorA")
				.hasMessageContaining("FactorB");
	}

	@Test(timeout = 5000)
	public void contradictoryInferredBindingsFailTheBranch() {
		LVar<Long> q = LVar.<Long> lvar().asVar().get();

		Knowledge root = root(
				new FactorA((prefix, state) -> updated(new FactorA((pf, st) -> Revision.unchanged()))
						.withInferred(Prefix.binding(state.substitution(), q, lval(1L)).get())),
				new FactorB((prefix, state) -> updated(new FactorB((pf, st) -> Revision.unchanged()))
						.withInferred(Prefix.binding(state.substitution(), q, lval(2L)).get())));

		// two stores infer q=1 and q=2 in one pass: the branch is inconsistent and
		// must DIE — the silent keep-first would instead emit a wrong answer
		assertThat(solutions(root)).isEqualTo(0);
	}

	@Test(timeout = 5000)
	public void agreeingInferredBindingsApplyOnce() {
		LVar<Long> q = LVar.<Long> lvar().asVar().get();

		Knowledge root = root(
				new FactorA((prefix, state) -> updated(new FactorA((pf, st) -> Revision.unchanged()))
						.withInferred(Prefix.binding(state.substitution(), q, lval(1L)).get())),
				new FactorB((prefix, state) -> updated(new FactorB((pf, st) -> Revision.unchanged()))
						.withInferred(Prefix.binding(state.substitution(), q, lval(1L)).get())));

		assertThat(solutions(root)).isEqualTo(1);
	}

	@Test(timeout = 5000)
	public void agendaNeverLeaksIntoAnswers() {
		LVar<Long> q = LVar.<Long> lvar().asVar().get();
		Knowledge[] answer = new Knowledge[1];
		Goal probe = s -> {
			answer[0] = s;
			return Cont.just(s);
		};

		Knowledge root = root(
				new FactorA((prefix, state) -> updated(new FactorA((pf, st) -> Revision.unchanged()))
						.withInferred(Prefix.binding(state.substitution(), q, lval(1L)).get())));

		Unifiable<Long> x = lvar();
		long count = Query.of(x.unifies(0L)
				.and(probe)).from(root).on(BreadthFirstScheduler::new).solve(x)
				.count();

		assertThat(count).isEqualTo(1);
		// quiescence removes the agenda; a leaked store would ride every
		// subsequent package of the branch
		assertThat(answer[0].getStores().keySet().toJavaStream()
				.anyMatch(c -> c.getSimpleName().equals("Agenda")))
				.as("the agenda must be removed at quiescence")
				.isFalse();
	}

	@Test(timeout = 5000)
	public void runPayloadSplicesAfterQuiescence() {
		Knowledge[] seen = new Knowledge[1];
		Goal probe = s -> {
			seen[0] = s;
			return Cont.just(s);
		};

		Knowledge root = root(
				new FactorA((prefix, state) ->
						updated(new FactorA((pf, st) -> Revision.unchanged()))
								.withSuspend(Suspension.of(
										Collections.emptyList(), st -> true, probe))));

		assertThat(solutions(root)).isEqualTo(1);
		assertThat(seen[0]).as("the run goal must execute").isNotNull();
		// runs splice only after the drain quiesces and the agenda is removed
		assertThat(seen[0].getStores().keySet().toJavaStream()
				.anyMatch(c -> c.getSimpleName().equals("Agenda")))
				.as("a spliced run sees no agenda")
				.isFalse();
	}

	private static FactorA quiet() {
		return new FactorA((prefix, state) -> Revision.unchanged());
	}

	@Test(timeout = 5000)
	public void aBindingEnforceInfersReachesTheAnswer() {
		Unifiable<Long> q = lvar();

		Knowledge root = root(new FactorA((prefix, state) -> Revision.unchanged(),
				(x, state) -> updated(quiet())
						.withInferred(Prefix.binding(state.substitution(), q.asVar().get(), lval(1L)).get())));

		assertThat(Query.of(Goal.success()).from(root).on(BreadthFirstScheduler::new).solve(q)
				.map(Term::get))
				.containsExactly(1L);
	}

	@Test(timeout = 5000)
	public void enforceReplacesItsOwnEntryAndItsRunBranchesTheAnswer() {
		Unifiable<Long> q = lvar();
		Knowledge[] seen = new Knowledge[1];
		Goal probe = s -> {
			seen[0] = s;
			return Cont.just(s);
		};
		FactorA replacement = quiet();

		Knowledge root = root(new FactorA((prefix, state) -> Revision.unchanged(),
				(x, state) -> updated(replacement)
						.withSuspend(Suspension.of(Collections.emptyList(), st -> true,
								probe.and(q.unifies(1L).or(q.unifies(2L)))))));

		assertThat(Query.of(Goal.success()).from(root).on(BreadthFirstScheduler::new).solve(q)
				.map(Term::get))
				.containsExactlyInAnyOrder(1L, 2L);
		// the run saw the entry the revision named, and no agenda
		assertThat(((Constraint<?>) seen[0].getStores().get(FactorA.class).get()).getFactor()).isSameAs(replacement);
		assertThat(seen[0].getStores().keySet().toJavaStream()
				.anyMatch(c -> c.getSimpleName().equals("Agenda")))
				.isFalse();
	}

	@Test(timeout = 5000)
	public void enforceThatFailsEndsTheBranch() {
		Knowledge root = root(new FactorA((prefix, state) -> Revision.unchanged(),
				(x, state) -> Revision.fail()));

		assertThat(solutions(root)).isEqualTo(0);
	}

	@Test(timeout = 5000)
	public void enforceIsRefusedWhilePropagationIsInFlight() {
		Unifiable<Long> q = lvar();
		Knowledge inFlight = root(quiet()).putStore(Propagation.Agenda.empty());

		assertThatThrownBy(() -> Propagation.enforce(FactorA.class, q).apply(inFlight))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("in flight");
	}
}
