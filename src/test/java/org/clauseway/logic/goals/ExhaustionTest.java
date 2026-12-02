package org.clauseway.logic.goals;

// ABOUTME: A collection to exhaustion under a name: a wait that can never end is refused
// ABOUTME: with the name of who waits.

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.functional.fibers.interpreter.Channel;
import org.clauseway.logic.solving.Condition;
import org.junit.Test;

public class ExhaustionTest {

	@Test(timeout = 5000)
	public void aCollectionThatCannotEndIsRefusedByTheNameOfItsReader() {
		Channel<Condition> silent = new Channel<>(Condition.ZERO, "silent");
		Cont<Condition, Nothing> waiting = k -> Fiber.await(silent, Condition::isOne).flatMap(woken -> k.apply(Condition.ONE));

		assertThatThrownBy(() -> Exhaustion.collected("the reader", waiting).ground())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("blocked at unsealed")
				.hasMessageContaining("the reader");
	}
}
