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

	/**
	 * Sneak + use picks up; a plain use stays vanilla trading. {@code sneaking} is the player's synced
	 * shift state, so it does not matter whether a keyboard or a controller (Controlify) set it.
	 */
	public static boolean canPickUp(Target target, boolean alive, boolean trading, boolean spectator,
			boolean sneaking) {
		return target == Target.VILLAGER && alive && !trading && !spectator && sneaking;
	}

	/** The use event fires per hand; handling only the main hand means one pickup per click. */
	public static boolean isPickupHand(boolean mainHand) {
		return mainHand;
	}

	/** Item registry path: babies get their own item so they can have their own texture. */
	public static String itemPath(boolean baby) {
		return baby ? "baby_villager" : "villager";
	}
}
