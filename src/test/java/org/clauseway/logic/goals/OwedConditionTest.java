package org.clauseway.logic.goals;

// ABOUTME: Pins what a closed read does with an owed condition: the enclosing
// ABOUTME: branch's are set aside on entry, its own refuse at exit.

import static org.clauseway.logic.unification.terms.LVar.lvar;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.logic.constraints.Subsolve;
import org.clauseway.logic.projection.Projection;
import org.clauseway.logic.unification.terms.Unifiable;
import org.junit.Test;

public class OwedConditionTest {

	@Test
	public void aClosedReadRefusesItsOwnOwedConditionAndSetsTheEnclosingOnesAside() {
		Unifiable<Integer> z = lvar();
		Knowledge[] under = new Knowledge[1];
		Projection.project(z, v -> Goal.success()).apply(Knowledge.empty()).apply(k -> {
			under[0] = k;
			return Fiber.done(Nothing.nothing());
		}).ground();

		assertThat(Subsolve.closed(Goal.success(), Watermark.now()).collect(under[0]).ground()).hasSize(1);

		// the read's own: a variable born inside the mark, projected and never bound
		Watermark mark = Watermark.now();
		Unifiable<Integer> y = lvar();
		Goal owes = Projection.project(y, v -> Goal.success());
		assertThatThrownBy(() -> Subsolve.closed(owes, mark).collect(Knowledge.empty()).ground())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("owed condition");
	}
}
