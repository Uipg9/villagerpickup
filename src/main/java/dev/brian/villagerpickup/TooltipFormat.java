package dev.brian.villagerpickup;

import java.util.Locale;

/** Text pieces of the villager item tooltip. Pure Java (strings in, strings out) so it is unit-tested. */
public final class TooltipFormat {
	private static final String[] LEVEL_NAMES = {"Novice", "Apprentice", "Journeyman", "Expert", "Master"};

	private TooltipFormat() {
	}

	private static int clampLevel(int level) {
		return Math.max(1, Math.min(LEVEL_NAMES.length, level));
	}

	/** Vanilla translation key for a merchant level, e.g. {@code merchant.level.2}. */
	public static String levelKey(int level) {
		return "merchant.level." + clampLevel(level);
	}

	/** English fallback for {@link #levelKey(int)}. */
	public static String levelName(int level) {
		return LEVEL_NAMES[clampLevel(level) - 1];
	}

	/** Unemployed villagers and nitwits never level up, so their level is not shown. */
	public static boolean hasLevel(String professionId) {
		return !professionId.endsWith(":none") && !professionId.endsWith(":nitwit");
	}

	public static String title(String profession, String levelName, boolean showLevel) {
		return showLevel ? profession + " - " + levelName : profession;
	}

	/** {@code "5x Emerald + 1x Book -> 1x Enchanted Book"}; a null/empty second cost is left out. */
	public static String offerLine(String costA, int countA, String costB, int countB, String result,
			int resultCount, boolean outOfStock) {
		StringBuilder line = new StringBuilder().append(countA).append("x ").append(costA);
		if (costB != null && !costB.isEmpty() && countB > 0) {
			line.append(" + ").append(countB).append("x ").append(costB);
		}
		line.append(" -> ").append(resultCount).append("x ").append(result);
		if (outOfStock) {
			line.append(" (out of stock)");
		}
		return line.toString();
	}

	/** {@code "minecraft:snowy_plains"} to {@code "Snowy Plains"}. */
	public static String prettyId(String id) {
		String path = id.substring(id.indexOf(':') + 1);
		StringBuilder out = new StringBuilder();
		for (String word : path.split("_")) {
			if (word.isEmpty()) {
				continue;
			}
			if (!out.isEmpty()) {
				out.append(' ');
			}
			out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
		}
		return out.toString();
	}
}
