package dev.brian.villagerpickup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TooltipFormatTest {
	@Test
	void levelKeysMatchVanillaMerchantKeys() {
		assertEquals("merchant.level.1", TooltipFormat.levelKey(1));
		assertEquals("merchant.level.5", TooltipFormat.levelKey(5));
	}

	@Test
	void levelKeyIsClampedToValidRange() {
		assertEquals("merchant.level.1", TooltipFormat.levelKey(0));
		assertEquals("merchant.level.5", TooltipFormat.levelKey(9));
	}

	@Test
	void levelNamesAreTheVanillaEnglishNames() {
		assertEquals("Novice", TooltipFormat.levelName(1));
		assertEquals("Apprentice", TooltipFormat.levelName(2));
		assertEquals("Journeyman", TooltipFormat.levelName(3));
		assertEquals("Expert", TooltipFormat.levelName(4));
		assertEquals("Master", TooltipFormat.levelName(5));
		assertEquals("Master", TooltipFormat.levelName(7));
	}

	@Test
	void titleJoinsProfessionAndLevel() {
		assertEquals("Librarian - Apprentice", TooltipFormat.title("Librarian", "Apprentice", true));
		assertEquals("Nitwit", TooltipFormat.title("Nitwit", "Novice", false));
	}

	@Test
	void unemployedAndNitwitsHaveNoLevel() {
		assertFalse(TooltipFormat.hasLevel("minecraft:none"));
		assertFalse(TooltipFormat.hasLevel("minecraft:nitwit"));
		assertTrue(TooltipFormat.hasLevel("minecraft:librarian"));
	}

	@Test
	void offerWithOneCost() {
		assertEquals("24x Paper -> 1x Emerald",
			TooltipFormat.offerLine("Paper", 24, null, 0, "Emerald", 1, false));
	}

	@Test
	void offerWithTwoCosts() {
		assertEquals("5x Emerald + 1x Book -> 1x Enchanted Book",
			TooltipFormat.offerLine("Emerald", 5, "Book", 1, "Enchanted Book", 1, false));
	}

	@Test
	void emptySecondCostIsIgnored() {
		assertEquals("1x Emerald -> 4x Bookshelf",
			TooltipFormat.offerLine("Emerald", 1, "", 0, "Bookshelf", 4, false));
	}

	@Test
	void outOfStockIsMarked() {
		assertEquals("24x Paper -> 1x Emerald (out of stock)",
			TooltipFormat.offerLine("Paper", 24, null, 0, "Emerald", 1, true));
	}

	@Test
	void prettyIdTitleCasesThePath() {
		assertEquals("Plains", TooltipFormat.prettyId("minecraft:plains"));
		assertEquals("Snowy Plains", TooltipFormat.prettyId("snowy_plains"));
	}
}
