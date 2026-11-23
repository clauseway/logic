// ABOUTME: The answer table of one solve: entries per tabled call, their answer
// ABOUTME: cells, and the readers that consume them.

/**
 * The table a solve carries in its package.
 * {@link org.clauseway.logic.tabling.table.Table} maps each tabled
 * {@code Call} (relation plus reified arguments) to its
 * {@link org.clauseway.logic.tabling.table.TableEntry} and holds the weight
 * ring the cells fold by; {@code Table.empty()} builds the plain table,
 * {@code Table.weighted} one over a bounded ring, and
 * {@code org.clauseway.logic.solving.Query#tabled} seeds it into the root
 * package. A {@code TableEntry} is the answer cell of one call: a
 * {@code JoinMap} from reified answer terms to their folded values (each a
 * {@code WeightedCondition}: the regions the answer holds in, with their
 * values), the
 * channel consumers park at, and the seal that marks it complete. A
 * {@link org.clauseway.logic.tabling.table.Reader} bundles a consuming
 * frame's continuation, state, arguments and log cursor. The package-private
 * {@code Streaming} holds the ring and the accessors of the running value. The
 * master/consumer skeleton that drives these types is
 * {@code org.clauseway.logic.tabling.Tabling}.
 */
package org.clauseway.logic.tabling.table;
