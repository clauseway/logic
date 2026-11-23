package org.clauseway.logic.solving;

// ABOUTME: WeightedCondition's contract: pieces of a region with a bounded value,
// ABOUTME: kept in one normal form; with every value 1 it is Condition.

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.clauseway.functional.algebra.BoundedSemiring;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.vavr.Tuple;
import org.clauseway.vavr.Tuple2;
import org.junit.Test;

public class WeightedConditionTest {

	private static final BoundedSemiring<Long> COST = Semirings.MIN_PLUS;
	private static final WeightedCondition.Ring<Residues, Long> COSTS =
			WeightedCondition.ring(Residues.TRUE, COST);
	private static final WeightedCondition.Ring<Residues, Tuple2<Long, Long>> PAIRS =
			WeightedCondition.ring(Residues.TRUE, MinPlusPair.RING);
	private static final WeightedCondition.Ring<Residues, Boolean> PRESENT =
			WeightedCondition.ring(Residues.TRUE, Semirings.BOOLEAN);

	private static final Residues WIDE = Span.factor(0L, 10L);
	private static final Residues NARROW = Span.factor(3L, 6L);
	private static final Residues APART = Span.factor(20L, 30L);
	private static final Residues LEFT = Span.factor(0L, 6L);
	private static final Residues RIGHT = Span.factor(3L, 10L);

	private static WeightedCondition<Residues, Long> piece(Residues region, long cost) {
		return COSTS.of(region, cost);
	}

	private static WeightedCondition<Residues, Tuple2<Long, Long>> pair(Residues region, long first, long second) {
		return PAIRS.of(region, MinPlusPair.cost(first, second));
	}

	@Test
	@SuppressWarnings("unchecked")
	public void aPieceIsARegionWithItsValue() {
		assertThat(piece(NARROW, 300L).pieces()).containsExactly(Tuple.of(NARROW, 300L));
	}

	@Test
	public void theTrueRegionAtValueOneIsOne() {
		assertThat(piece(Residues.TRUE, 0L)).isEqualTo(COSTS.one());
		assertThat(piece(Residues.TRUE, 0L).isOne()).isTrue();
		assertThat(piece(Residues.TRUE, 300L).isOne()).isFalse();
		assertThat(piece(NARROW, 0L).isOne()).isFalse();
	}

	@Test
	public void aPieceAtValueZeroIsAbsent() {
		assertThat(piece(NARROW, COST.zero())).isEqualTo(COSTS.zero());
	}

	@Test
	public void theSameRegionCombinesItsValues() {
		assertThat(piece(NARROW, 300L).or(piece(NARROW, 250L))).isEqualTo(piece(NARROW, 250L));
	}

	@Test
	public void aNarrowerPieceThatIsNoBetterIsAbsorbed() {
		WeightedCondition<Residues, Long> wide = piece(WIDE, 250L);

		assertThat(wide.or(piece(NARROW, 300L))).isSameAs(wide);
		assertThat(wide.or(piece(NARROW, 250L))).isSameAs(wide);
	}

	@Test
	@SuppressWarnings("unchecked")
	public void aNarrowerPieceThatIsBetterStays() {
		// cheaper inside [3,6], dearer over the rest of [0,10]: both are knowledge
		assertThat(piece(WIDE, 300L).or(piece(NARROW, 250L)).pieces())
				.containsExactly(Tuple.of(WIDE, 300L), Tuple.of(NARROW, 250L));
	}

	@Test
	public void aWiderPieceThatIsAtLeastAsGoodEvicts() {
		assertThat(piece(NARROW, 300L).or(piece(WIDE, 250L))).isEqualTo(piece(WIDE, 250L));
	}

	@Test
	public void aBetterValueForARegionEvictsWhatItNowCovers() {
		WeightedCondition<Residues, Long> both = piece(WIDE, 300L).or(piece(NARROW, 250L));

		assertThat(both.or(piece(WIDE, 200L))).isEqualTo(piece(WIDE, 200L));
	}

	@Test
	@SuppressWarnings("unchecked")
	public void piecesKeepArrivalOrder() {
		assertThat(piece(NARROW, 300L).or(piece(APART, 250L)).pieces())
				.containsExactly(Tuple.of(NARROW, 300L), Tuple.of(APART, 250L));
	}

	@Test
	public void equalityIsKnowledgeNotArrivalOrder() {
		assertThat(piece(NARROW, 300L).or(piece(APART, 250L)))
				.isEqualTo(piece(APART, 250L).or(piece(NARROW, 300L)));
	}

	@Test
	public void oneAbsorbsEverything() {
		WeightedCondition<Residues, Long> one = COSTS.one();

		assertThat(piece(NARROW, 300L).or(piece(APART, 250L)).or(one)).isEqualTo(one);
		assertThat(one.or(piece(NARROW, 300L))).isSameAs(one);
	}

	@Test
	@SuppressWarnings("unchecked")
	public void aNarrowerPieceCarriesTheValueOfThePiecesAroundIt() {
		// inside [3,6] both costs are on offer: (1,5) from the piece, (5,1) from around it
		WeightedCondition<Residues, Tuple2<Long, Long>> grown = pair(NARROW, 1L, 5L).or(pair(WIDE, 5L, 1L));

		assertThat(grown.pieces()).containsExactly(
				Tuple.of(NARROW, MinPlusPair.cost(1L, 1L)),
				Tuple.of(WIDE, MinPlusPair.cost(5L, 1L)));
		assertThat(grown).isEqualTo(pair(NARROW, 1L, 1L).or(pair(WIDE, 5L, 1L)));
	}

	@Test
	public void aPieceIsAbsorbedByWiderPiecesTogether() {
		// [3,6] lies in both [0,6] and [3,10]; neither covers its value alone, the two do
		WeightedCondition<Residues, Tuple2<Long, Long>> around = pair(LEFT, 1L, 5L).or(pair(RIGHT, 5L, 1L));

		assertThat(around.or(pair(NARROW, 1L, 1L))).isSameAs(around);
		assertThat(around.or(pair(NARROW, 0L, 1L)).pieces()).hasSize(3);
	}

	@Test
	public void andMeetsRegionsAndMultipliesValues() {
		assertThat(piece(WIDE, 300L).and(piece(NARROW, 250L))).isEqualTo(piece(NARROW, 550L));
	}

	@Test
	public void oneIsTheProductIdentityAndZeroAnnihilates() {
		WeightedCondition<Residues, Long> one = COSTS.one();
		WeightedCondition<Residues, Long> zero = COSTS.zero();

		assertThat(piece(NARROW, 300L).and(one)).isEqualTo(piece(NARROW, 300L));
		assertThat(one.and(piece(NARROW, 300L))).isEqualTo(piece(NARROW, 300L));
		assertThat(piece(NARROW, 300L).and(zero)).isEqualTo(zero);
	}

	@Test
	public void withEveryValueOneItIsCondition() {
		List<Condition> conditions = Arrays.asList(
				Condition.ZERO,
				Condition.ONE,
				Condition.of(WIDE),
				Condition.of(NARROW),
				Condition.of(APART),
				Condition.of(LEFT).or(Condition.of(RIGHT)),
				Condition.of(NARROW).or(Condition.of(APART)));

		for (Condition a : conditions) {
			assertThat(present(a).isOne()).isEqualTo(a.isOne());
			for (Condition b : conditions) {
				assertThat(regions(present(a).or(present(b)))).isEqualTo(a.or(b).conjuncts().toJavaList());
				assertThat(regions(present(a).and(present(b)))).isEqualTo(a.and(b).conjuncts().toJavaList());
				assertThat(present(a).absorbedBy(present(b))).isEqualTo(a.absorbedBy(b));
			}
		}
	}

	/** The condition as pieces that are each simply present. */
	private static WeightedCondition<Residues, Boolean> present(Condition condition) {
		WeightedCondition<Residues, Boolean> result = PRESENT.zero();
		for (Residues conjunct : condition.conjuncts()) {
			result = result.or(PRESENT.of(conjunct, true));
		}
		return result;
	}

	private static List<Residues> regions(WeightedCondition<Residues, Boolean> weighted) {
		return weighted.pieces().map(piece -> piece._1).toJavaList();
	}
}
