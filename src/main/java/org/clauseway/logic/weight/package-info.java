// ABOUTME: Where rules state values: a factor multiplies a weight into one measure
// ABOUTME: of the derivation's running values.

/**
 * Weighted inference over bounded semirings from
 * {@code org.clauseway.functional.algebra}.
 * {@code Weights.factor(measure, weight)} is a goal that multiplies a weight
 * into the running value of its measure. A
 * {@link org.clauseway.logic.solving.Measure} names one value and its ring;
 * {@link org.clauseway.logic.solving.Measures} is the {@code Packaged} value
 * that carries one running value per measure.
 * {@code org.clauseway.logic.solving.Query#weighted} names the measures a
 * solve computes, threads their values through tabled calls, and each row of
 * its {@code select} states the best value of its answer.
 */
package org.clauseway.logic.weight;
