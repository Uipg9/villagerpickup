package dev.brian.villagerpickup;

/** Who may be picked up, and into which item. Pure Java so it is unit-tested without Minecraft. */
public final class PickupRules {
	/** What the player hit. Only plain villagers qualify; the rest are named so the rule is explicit. */
	public enum Target {
		VILLAGER,
		WANDERING_TRADER,
		ZOMBIE_VILLAGER,
		OTHER
	}

	private PickupRules() {
	}

	public static boolean canPickUp(Target target, boolean alive, boolean trading, boolean spectator) {
		return target == Target.VILLAGER && alive && !trading && !spectator;
	}

	/** Item registry path: babies get their own item so they can have their own texture. */
	public static String itemPath(boolean baby) {
		return baby ? "baby_villager" : "villager";
	}
}
