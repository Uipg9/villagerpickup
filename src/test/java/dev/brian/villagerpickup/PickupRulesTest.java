package dev.brian.villagerpickup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.brian.villagerpickup.PickupRules.Target;
import org.junit.jupiter.api.Test;

class PickupRulesTest {
	@Test
	void idleVillagerCanBePickedUp() {
		assertTrue(PickupRules.canPickUp(Target.VILLAGER, true, false, false));
	}

	@Test
	void otherMerchantsAndZombieVillagersCannot() {
		assertFalse(PickupRules.canPickUp(Target.WANDERING_TRADER, true, false, false));
		assertFalse(PickupRules.canPickUp(Target.ZOMBIE_VILLAGER, true, false, false));
		assertFalse(PickupRules.canPickUp(Target.OTHER, true, false, false));
	}

	@Test
	void tradingVillagerCannotBePickedUp() {
		assertFalse(PickupRules.canPickUp(Target.VILLAGER, true, true, false));
	}

	@Test
	void spectatorCannotPickUp() {
		assertFalse(PickupRules.canPickUp(Target.VILLAGER, true, false, true));
	}

	@Test
	void deadVillagerCannotBePickedUp() {
		assertFalse(PickupRules.canPickUp(Target.VILLAGER, false, false, false));
	}

	@Test
	void babyGetsTheBabyItem() {
		assertEquals("villager", PickupRules.itemPath(false));
		assertEquals("baby_villager", PickupRules.itemPath(true));
	}
}
