package org.clauseway.logic.solving;

// ABOUTME: Condition's contract when its pieces compute a value: a region with a
// ABOUTME: store of a bounded product, kept in one normal form.

import static org.assertj.core.api.Assertions.assertThat;

import org.clauseway.functional.algebra.Semirings;
import org.clauseway.vavr.Tuple;
import org.junit.Test;

public class ConditionValuesTest {

	private static final Measure<Long> COST = Measure.of(ConditionValuesTest.class, "cost", Semirings.MIN_PLUS);

	private static final Measures COSTS = Measures.of(COST);

	private static final Residues WIDE = Span.factor(0L, 10L);
	private static final Residues NARROW = Span.factor(3L, 6L);
	private static final Residues APART = Span.factor(20L, 30L);
	private static final Residues LEFT = Span.factor(0L, 6L);
	private static final Residues RIGHT = Span.factor(3L, 10L);

	private static Measures cost(long cost) {
		return COSTS.one().with(COST, cost);
	}

	private static Condition piece(Residues region, long cost) {
		return Condition.of(region, cost(cost));
	}

	private static Condition pair(Residues region, long first, long second) {
		return Condition.of(region, MinPlusPair.cost(first, second));
	}

	@Test
	@SuppressWarnings("unchecked")
	public void aPieceIsARegionWithItsValue() {
		assertThat(piece(NARROW, 300L).pieces()).containsExactly(Tuple.of(NARROW, cost(300L)));
	}

	@Test
	public void theTrueRegionAtValueOneIsOne() {
		assertThat(piece(Residues.TRUE, 0L)).isEqualTo(Condition.ring(COSTS).one());
		assertThat(piece(Residues.TRUE, 0L).isOne()).isTrue();
		assertThat(piece(Residues.TRUE, 300L).isOne()).isFalse();
		assertThat(piece(NARROW, 0L).isOne()).isFalse();
	}

	@Test
	@SuppressWarnings("unchecked")
	public void theTrueRegionIsOnePieceHoweverManyValuesArrive() {
		assertThat(piece(Residues.TRUE, 300L).or(piece(Residues.TRUE, 250L)).pieces())
				.containsExactly(Tuple.of(Residues.TRUE, cost(250L)));
		// under a partial order neither value wins: the one piece holds the best of each measure
		assertThat(pair(Residues.TRUE, 1L, 5L).or(pair(Residues.TRUE, 5L, 1L)).pieces())
				.containsExactly(Tuple.of(Residues.TRUE, MinPlusPair.cost(1L, 1L)));
	}

	@Test
	public void aPieceAtValueZeroIsAbsent() {
		assertThat(Condition.of(NARROW, COSTS.zero())).isEqualTo(Condition.ZERO);
	}

	@Test
	public void theSameRegionCombinesItsValues() {
		assertThat(piece(NARROW, 300L).or(piece(NARROW, 250L))).isEqualTo(piece(NARROW, 250L));
	}

	@Test
	public void aNarrowerPieceThatIsNoBetterIsAbsorbed() {
		Condition wide = piece(WIDE, 250L);

		assertThat(wide.or(piece(NARROW, 300L))).isSameAs(wide);
		assertThat(wide.or(piece(NARROW, 250L))).isSameAs(wide);
	}

	@Test
	@SuppressWarnings("unchecked")
	public void aNarrowerPieceThatIsBetterStays() {
		// cheaper inside [3,6], dearer over the rest of [0,10]: both are knowledge
		assertThat(piece(WIDE, 300L).or(piece(NARROW, 250L)).pieces())
				.containsExactly(Tuple.of(WIDE, cost(300L)), Tuple.of(NARROW, cost(250L)));
	}

	@Test
	public void aWiderPieceThatIsAtLeastAsGoodEvicts() {
		assertThat(piece(NARROW, 300L).or(piece(WIDE, 250L))).isEqualTo(piece(WIDE, 250L));
	}

	@Test
	public void aBetterValueForARegionEvictsWhatItNowCovers() {
		Condition both = piece(WIDE, 300L).or(piece(NARROW, 250L));

		assertThat(both.or(piece(WIDE, 200L))).isEqualTo(piece(WIDE, 200L));
	}

	@Test
	@SuppressWarnings("unchecked")
	public void piecesKeepArrivalOrder() {
		assertThat(piece(NARROW, 300L).or(piece(APART, 250L)).pieces())
				.containsExactly(Tuple.of(NARROW, cost(300L)), Tuple.of(APART, cost(250L)));
	}

	@Test
	public void equalityIsKnowledgeNotArrivalOrder() {
		assertThat(piece(NARROW, 300L).or(piece(APART, 250L)))
				.isEqualTo(piece(APART, 250L).or(piece(NARROW, 300L)));
	}

	@Test
	public void oneAbsorbsEverything() {
		Condition one = Condition.ring(COSTS).one();

		assertThat(piece(NARROW, 300L).or(piece(APART, 250L)).or(one)).isEqualTo(one);
		assertThat(one.or(piece(NARROW, 300L))).isSameAs(one);
	}

	@Test
	@SuppressWarnings("unchecked")
	public void aNarrowerPieceCarriesTheValueOfThePiecesAroundIt() {
		// inside [3,6] both costs are on offer: (1,5) from the piece, (5,1) from around it
		Condition grown = pair(NARROW, 1L, 5L).or(pair(WIDE, 5L, 1L));

		assertThat(grown.pieces()).containsExactly(
				Tuple.of(NARROW, MinPlusPair.cost(1L, 1L)),
				Tuple.of(WIDE, MinPlusPair.cost(5L, 1L)));
		assertThat(grown).isEqualTo(pair(NARROW, 1L, 1L).or(pair(WIDE, 5L, 1L)));
	}

	@Test
	public void aPieceIsAbsorbedByWiderPiecesTogether() {
		// [3,6] lies in both [0,6] and [3,10]; neither covers its value alone, the two do
		Condition around = pair(LEFT, 1L, 5L).or(pair(RIGHT, 5L, 1L));

		assertThat(around.or(pair(NARROW, 1L, 1L))).isSameAs(around);
		assertThat(around.or(pair(NARROW, 0L, 1L)).pieces()).hasSize(3);
	}

	@Test
	public void aConditionIsAbsorbedWhenNoPieceOfItImprovesTheOther() {
		assertThat(piece(NARROW, 300L).absorbedBy(piece(WIDE, 250L))).isTrue();
		assertThat(piece(NARROW, 300L).absorbedBy(piece(NARROW, 250L))).isTrue();
		assertThat(piece(NARROW, 250L).absorbedBy(piece(NARROW, 250L))).isTrue();
		assertThat(Condition.ZERO.absorbedBy(piece(NARROW, 250L))).isTrue();
	}

	@Test
	public void aConditionIsNotAbsorbedWhenAPieceOfItImprovesTheOther() {
		// a better value on the same region, on a narrower one, and a region the other does not cover
		assertThat(piece(NARROW, 100L).absorbedBy(piece(NARROW, 250L))).isFalse();
		assertThat(piece(NARROW, 100L).absorbedBy(piece(WIDE, 250L))).isFalse();
		assertThat(piece(WIDE, 300L).absorbedBy(piece(NARROW, 250L))).isFalse();
		assertThat(piece(APART, 300L).absorbedBy(piece(WIDE, 250L))).isFalse();
		assertThat(piece(NARROW, 300L).or(piece(APART, 300L)).absorbedBy(piece(WIDE, 250L))).isFalse();
	}

	@Test
	public void aConditionIsAbsorbedByWiderPiecesTogether() {
		Condition around = pair(LEFT, 1L, 5L).or(pair(RIGHT, 5L, 1L));

		assertThat(pair(NARROW, 1L, 1L).absorbedBy(around)).isTrue();
		assertThat(pair(NARROW, 0L, 1L).absorbedBy(around)).isFalse();
	}

	@Test
	public void aConditionIsAbsorbedByANarrowerPieceThatHoldsTheWiderValue() {
		// the narrow piece holds 100, and its points are worth no more from the wide piece
		Condition held = piece(WIDE, 250L).or(piece(NARROW, 100L));

		assertThat(piece(NARROW, 100L).absorbedBy(held)).isTrue();
		assertThat(piece(NARROW, 50L).absorbedBy(held)).isFalse();
	}

	@Test
	public void andMeetsRegionsAndMultipliesValues() {
		assertThat(piece(WIDE, 300L).and(piece(NARROW, 250L))).isEqualTo(piece(NARROW, 550L));
	}

	@Test
	public void oneIsTheProductIdentityAndZeroAnnihilates() {
		Condition one = Condition.ring(COSTS).one();
		Condition zero = Condition.ZERO;

		assertThat(piece(NARROW, 300L).and(one)).isEqualTo(piece(NARROW, 300L));
		assertThat(one.and(piece(NARROW, 300L))).isEqualTo(piece(NARROW, 300L));
		assertThat(piece(NARROW, 300L).and(zero)).isEqualTo(zero);
	}
}
