package dev.brian.villagerpickup;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class ModItems {
	/** The villager inside a villager item. Persistent and synced so the client tooltip can show it. */
	public static final DataComponentType<StoredVillager> STORED_VILLAGER = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE, Villagerpickup.id("stored_villager"),
		DataComponentType.<StoredVillager>builder()
			.persistent(StoredVillager.CODEC)
			.networkSynchronized(StoredVillager.STREAM_CODEC)
			.cacheEncoding()
			.build());

	public static final VillagerItem VILLAGER = register(PickupRules.itemPath(false));
	public static final VillagerItem BABY_VILLAGER = register(PickupRules.itemPath(true));

	private ModItems() {
	}

	private static VillagerItem register(String path) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Villagerpickup.id(path));
		// Fire resistant: a dropped villager item must not burn up in lava or fire.
		return Registry.register(BuiltInRegistries.ITEM, key,
			new VillagerItem(new Item.Properties().setId(key).stacksTo(1).fireResistant()));
	}

	public static VillagerItem itemFor(boolean baby) {
		return baby ? BABY_VILLAGER : VILLAGER;
	}

	/** Touching this class runs the static registrations above. */
	public static void initialize() {
	}
}
