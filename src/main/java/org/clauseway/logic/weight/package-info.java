// ABOUTME: Semiring-weighted search: per-branch weights carried in the package,
// ABOUTME: folded over answers, and threaded through tabled calls under a bounded ring.

/**
 * Weighted inference over semirings from {@code org.clauseway.functional.algebra}.
 * {@link org.clauseway.logic.weight.Weights} is the entry point:
 * {@code Weights.factor(ring, weight)} is a goal that multiplies a weight into
 * the running value of its ring, and {@code solve}, {@code solveEach} and
 * {@code solveBounded} run a goal and fold or stream the per-answer weights.
 * {@link org.clauseway.logic.solving.SemiringStore} is the {@code Packaged}
 * value that carries one running value per participating ring; its
 * {@code product} builds the componentwise semiring the solves operate on,
 * and its {@code table} methods build the tabling {@code Table} for a ring
 * ({@code org.clauseway.logic.solving.Query#weighted} seeds both). Only a
 * bounded ring threads its values through tabled calls; the table of any
 * other ring refuses a tabled call.
 */
package org.clauseway.logic.weight;
