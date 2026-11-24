package org.clauseway.logic.solving;

// ABOUTME: Pins the Answer artifact, Call's dual: value equality over the
// ABOUTME: whole triple and unconditional() dropping the guard and keeping the value.

import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.assertj.core.api.Assertions.assertThat;

import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.unification.terms.Reified;
import org.junit.Test;

public class AnswerTest {

	private static final Condition GUARDED = Condition.of(Span.factor(3L, 6L));

	@Test
	public void equalityIsTheWholeTriple() {
		Answer<String> one = Answer.of("rel", (Reified<?>) lval(Tuple.of("alice", "bob")), Condition.ONE);
		Answer<String> two = Answer.of("rel", (Reified<?>) lval(Tuple.of("alice", "bob")), Condition.ONE);
		assertThat(one).isEqualTo(two);
		assertThat(one.hashCode()).isEqualTo(two.hashCode());
		assertThat(one).isNotEqualTo(
				Answer.of("rel", (Reified<?>) lval(Tuple.of("alice", "bob")), GUARDED));
		assertThat(one).isNotEqualTo(
				Answer.of("other", (Reified<?>) lval(Tuple.of("alice", "bob")), Condition.ONE));
	}

	@Test
	public void unconditionalDropsTheGuard() {
		Answer<String> guarded = Answer.of("rel", (Reified<?>) lval(Tuple.of("alice")), GUARDED);
		Answer<String> stripped = guarded.unconditional();
		assertThat(stripped.getCondition()).isSameAs(Condition.ONE);
		assertThat(stripped.getRelation()).isEqualTo("rel");
		assertThat(stripped.getReified()).isEqualTo(guarded.getReified());
	}

	@Test
	public void unconditionalKeepsTheBestValueOfTheRegions() {
		Measure<Long> cost = Measure.of(AnswerTest.class, "cost", Semirings.MIN_PLUS);
		BoundedSemiring<Measures> costs = Measures.boundedProduct(cost);
		Condition dearInOneWindow = Condition.of(costs, Span.factor(3L, 6L), costs.one().with(cost, 300L));
		Condition cheapInAnother = Condition.of(costs, Span.factor(20L, 30L), costs.one().with(cost, 250L));
		Answer<String> guarded = Answer.of("rel", (Reified<?>) lval(Tuple.of("alice")),
				dearInOneWindow.or(cheapInAnother));

		assertThat(guarded.unconditional().getCondition())
				.isEqualTo(Condition.of(costs, Residues.TRUE, costs.one().with(cost, 250L)));
	}

	@Test
	public void unweightedDropsTheValuesAndKeepsTheRegions() {
		Measure<Long> cost = Measure.of(AnswerTest.class, "cost", Semirings.MIN_PLUS);
		BoundedSemiring<Measures> costs = Measures.boundedProduct(cost);
		Residues morning = Span.factor(3L, 6L);
		Residues evening = Span.factor(20L, 30L);
		Answer<String> valued = Answer.of("rel", (Reified<?>) lval(Tuple.of("alice")),
				Condition.of(costs, morning, costs.one().with(cost, 300L))
						.or(Condition.of(costs, evening, costs.one().with(cost, 250L))));

		assertThat(valued.unweighted().getCondition())
				.isEqualTo(Condition.of(morning).or(Condition.of(evening)));
		assertThat(valued.unconditional().unweighted().getCondition()).isEqualTo(Condition.ONE);
	}

	@Test
	public void unweightedOfAPlainAnswerIsItself() {
		Answer<String> guarded = Answer.of("rel", (Reified<?>) lval(Tuple.of("alice")), GUARDED);
		assertThat(guarded.unweighted()).isEqualTo(guarded);
	}

	@Test
	public void unconditionalOfOneIsItself() {
		Answer<String> plain = Answer.of("rel", (Reified<?>) lval(Tuple.of("alice")), Condition.ONE);
		assertThat(plain.unconditional()).isEqualTo(plain);
	}
}
