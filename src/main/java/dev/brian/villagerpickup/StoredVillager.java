package dev.brian.villagerpickup;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Item data component holding a picked-up villager.
 *
 * @param entity full entity save (without UUID), used to restore the villager exactly
 * @param data profession, type and level, kept separately so the client tooltip can read them
 * @param baby whether it was a baby
 * @param name custom name, if any
 * @param offers trade summary for the tooltip (the real offers live in {@code entity})
 */
public record StoredVillager(CompoundTag entity, VillagerData data, boolean baby, Optional<Component> name,
		List<Offer> offers) {
	public static final Codec<StoredVillager> CODEC = RecordCodecBuilder.create(i -> i.group(
		CustomData.COMPOUND_TAG_CODEC.fieldOf("entity").forGetter(StoredVillager::entity),
		VillagerData.CODEC.fieldOf("villager_data").forGetter(StoredVillager::data),
		Codec.BOOL.optionalFieldOf("baby", false).forGetter(StoredVillager::baby),
		ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(StoredVillager::name),
		Offer.CODEC.listOf().optionalFieldOf("offers", List.of()).forGetter(StoredVillager::offers)
	).apply(i, StoredVillager::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, StoredVillager> STREAM_CODEC =
		ByteBufCodecs.fromCodecWithRegistries(CODEC);

	public static StoredVillager of(Villager villager, CompoundTag entity) {
		List<Offer> offers = villager.getOffers().stream().map(Offer::of).toList();
		return new StoredVillager(entity, villager.getVillagerData(), villager.isBaby(),
			Optional.ofNullable(villager.getCustomName()), offers);
	}

	/** One trade as shown in the tooltip: the current price, the result, and whether it is used up. */
	public record Offer(ItemStack costA, ItemStack costB, ItemStack result, boolean outOfStock) {
		public static final Codec<Offer> CODEC = RecordCodecBuilder.create(i -> i.group(
			ItemStack.OPTIONAL_CODEC.fieldOf("cost_a").forGetter(Offer::costA),
			ItemStack.OPTIONAL_CODEC.optionalFieldOf("cost_b", ItemStack.EMPTY).forGetter(Offer::costB),
			ItemStack.OPTIONAL_CODEC.fieldOf("result").forGetter(Offer::result),
			Codec.BOOL.optionalFieldOf("out_of_stock", false).forGetter(Offer::outOfStock)
		).apply(i, Offer::new));

		static Offer of(MerchantOffer offer) {
			return new Offer(offer.getCostA().copy(), offer.getCostB().copy(), offer.getResult().copy(),
				offer.isOutOfStock());
		}

		// ItemStack has identity equality; components need value equality to avoid needless resyncs.
		@Override
		public boolean equals(Object o) {
			return o instanceof Offer other && outOfStock == other.outOfStock
				&& ItemStack.matches(costA, other.costA) && ItemStack.matches(costB, other.costB)
				&& ItemStack.matches(result, other.result);
		}

		@Override
		public int hashCode() {
			int h = ItemStack.hashItemAndComponents(costA);
			h = 31 * h + ItemStack.hashItemAndComponents(costB);
			h = 31 * h + ItemStack.hashItemAndComponents(result);
			return 31 * h + Boolean.hashCode(outOfStock);
		}
	}
}
