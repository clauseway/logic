package org.clauseway.logic.lattice;

// ABOUTME: The grounding discipline a lattice store's enforce shares: the narrowest
// ABOUTME: survivor grounds first, only it is asked how, and the store is asked again.

import static org.assertj.core.api.Assertions.assertThat;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.TestSchedulers;
import org.clauseway.logic.constraints.store.Constraint;
import org.clauseway.logic.constraints.store.Revision;
import org.clauseway.logic.constraints.store.Suspension;
import org.clauseway.logic.constraints.store.Theory;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.lattice.LatticeFactorTest.FlatSet;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.terms.LVar;
import org.clauseway.logic.unification.terms.Term;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.vavr.Tuple2;
import org.junit.Test;

public class GroundNarrowestFirstTest {

	/** A store whose enforce grounds each variable still holding several values. */
	static final class Choices extends LatticeFactor<FlatSet, Choices> {
		final List<Term<?>> asked = new ArrayList<>();
		final List<Term<?>> grounded = new ArrayList<>();

		@Override
		public <T> Fiber<Revision> enforce(Theory<Choices> theory, Term<T> x, Knowledge state) {
			List<Tuple2<Long, Supplier<Fiber<Revision>>>> survivors = impositions(theory)
					.filter(held -> state.walk(held.getTarget()).asVar().isPresent())
					.map(held -> new Tuple2<Long, Supplier<Fiber<Revision>>>(
							(long) held.getValue().getValues().size(),
							() -> grounding(theory, held.getTarget(), held.getValue())))
					.collect(Collectors.toList());
			return groundNarrowestFirst(x, survivors);
		}

		private Fiber<Revision> grounding(Theory<Choices> theory, Term<?> target, FlatSet values) {
			asked.add(target);
			Goal mark = s -> {
				grounded.add(target);
				return Cont.just(s);
			};
			return Fiber.done(Revision.updated(Constraint.of(spent(theory, target), this))
					.withSuspend(Suspension.of(Collections.emptyList(), ripe -> true,
							mark.and(values.getValues().toJavaStream()
									.map(value -> unified(target, value))
									.reduce(Goal::or)
									.get()))));
		}

		@SuppressWarnings("unchecked")
		private static Goal unified(Term<?> target, Object value) {
			return s -> ((LVar<Object>) s.walk(target).asVar().get()).unifies(value).apply(s);
		}
	}

	private static List<Object> pairs(Goal goal, Unifiable<Integer> x, Unifiable<Integer> y) {
		return Query.of(goal).on(TestSchedulers.factory())
				.select(x, y).rows()
				.map(row -> Tuple.of(row.get(x), row.get(y)).toString())
				.collect(Collectors.toList());
	}

	@Test(timeout = 5000)
	public void everySurvivorIsGroundedOneAfterAnother() {
		Choices choices = new Choices();
		Unifiable<Integer> x = lvar();
		Unifiable<Integer> y = lvar();

		List<Object> answers = pairs(choices.impose(x, FlatSet.of(1, 2))
				.and(choices.impose(y, FlatSet.of(7, 8, 9))), x, y);

		assertThat(answers).hasSize(6);
	}

	@Test(timeout = 5000)
	public void theNarrowestSurvivorGroundsFirst() {
		Choices choices = new Choices();
		Unifiable<Integer> wide = lvar();
		Unifiable<Integer> narrow = lvar();

		pairs(choices.impose(wide, FlatSet.of(7, 8, 9))
				.and(choices.impose(narrow, FlatSet.of(1, 2))), wide, narrow);

		assertThat(choices.grounded.get(0)).isEqualTo(narrow);
	}

	@Test(timeout = 5000)
	public void onlyTheNarrowestIsAskedHowItGrounds() {
		Choices choices = new Choices();
		Unifiable<Integer> wide = lvar();
		Unifiable<Integer> narrow = lvar();

		pairs(choices.impose(wide, FlatSet.of(7, 8, 9))
				.and(choices.impose(narrow, FlatSet.of(1, 2))), wide, narrow);

		// once for the narrow one, then once for the wide one in each of its two branches
		assertThat(choices.asked).containsExactly(narrow, wide, wide);
	}

	@Test(timeout = 5000)
	public void aStoreWithNoSurvivorLetsTheAnswerLeave() {
		Choices choices = new Choices();
		Unifiable<Integer> x = lvar();
		Unifiable<Integer> y = lvar();

		List<Object> answers = pairs(choices.impose(x, FlatSet.of(1, 2)).and(x.unifies(1)).and(y.unifies(7)), x, y);

		assertThat(answers).hasSize(1);
		assertThat(choices.asked).isEmpty();
	}
}
