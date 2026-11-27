package dev.brian.villagerpickup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.brian.villagerpickup.PickupRules.Target;
import org.junit.jupiter.api.Test;

class PickupRulesTest {
	@Test
	void idleVillagerCanBePickedUp() {
		assertTrue(PickupRules.canPickUp(Target.VILLAGER, true, false, false, true));
	}

	@Test
	void withoutSneakingRightClickStaysVanillaTrading() {
		assertFalse(PickupRules.canPickUp(Target.VILLAGER, true, false, false, false));
	}

	@Test
	void onlyTheMainHandInteractionPicksUp() {
		assertTrue(PickupRules.isPickupHand(true));
		assertFalse(PickupRules.isPickupHand(false));
	}

	@Test
	void otherMerchantsAndZombieVillagersCannot() {
		assertFalse(PickupRules.canPickUp(Target.WANDERING_TRADER, true, false, false, true));
		assertFalse(PickupRules.canPickUp(Target.ZOMBIE_VILLAGER, true, false, false, true));
		assertFalse(PickupRules.canPickUp(Target.OTHER, true, false, false, true));
	}

	@Test
	void tradingVillagerCannotBePickedUp() {
		assertFalse(PickupRules.canPickUp(Target.VILLAGER, true, true, false, true));
	}

	@Test
	void spectatorCannotPickUp() {
		assertFalse(PickupRules.canPickUp(Target.VILLAGER, true, false, true, true));
	}

	@Test
	void deadVillagerCannotBePickedUp() {
		assertFalse(PickupRules.canPickUp(Target.VILLAGER, false, false, false, true));
	}

	@Test
	void babyGetsTheBabyItem() {
		assertEquals("villager", PickupRules.itemPath(false));
		assertEquals("baby_villager", PickupRules.itemPath(true));
	}
}
