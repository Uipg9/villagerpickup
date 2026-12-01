package dev.brian.villagerpickup;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A villager in item form. Right-click a block to put it back with all its data. */
public class VillagerItem extends Item {
	public VillagerItem(Properties properties) {
		super(properties);
	}

	/**
	 * Saves the villager into a new item stack. Server side only. Frees its workstation, bed and
	 * meeting point first so others can claim them (vanilla only does that when a villager dies).
	 */
	public static ItemStack capture(Villager villager, ServerLevel level) {
		// Wake it first: otherwise its bed stays OCCUPIED and the saved sleeping pos pulls it back there.
		if (villager.isSleeping()) {
			villager.stopSleeping();
		}
		if (villager.isLeashed()) {
			villager.dropLeash(); // the lead drops here instead of vanishing with the villager
		}
		for (MemoryModuleType<GlobalPos> poi : Villager.POI_MEMORIES.keySet()) {
			villager.releasePoi(poi);
			villager.getBrain().eraseMemory(poi);
		}
		villager.stopRiding();
		// Offers are generated lazily and only saved once generated, so generate them before saving:
		// otherwise the tooltip (which calls getOffers) would show trades the restored villager never gets.
		villager.getOffers();
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		villager.saveWithoutId(out);
		CompoundTag tag = out.buildResult();
		tag.remove("UUID"); // a fresh UUID on release avoids duplicate-UUID clashes
		ItemStack stack = new ItemStack(ModItems.itemFor(villager.isBaby()));
		stack.set(ModItems.STORED_VILLAGER, StoredVillager.of(villager, tag));
		return stack;
	}

	/** Recreates the stored villager at the bottom centre of {@code pos}. Returns null if it could not. */
	public static Villager release(StoredVillager stored, ServerLevel level, BlockPos pos, float yaw) {
		Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
		if (villager == null) {
			return null;
		}
		villager.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), stored.entity()));
		villager.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
		villager.setYHeadRot(yaw);
		villager.setDeltaMovement(Vec3.ZERO);
		villager.resetFallDistance();
		return level.addFreshEntity(villager) ? villager : null;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		StoredVillager stored = stack.get(ModItems.STORED_VILLAGER);
		if (stored == null) {
			return InteractionResult.PASS;
		}
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		BlockPos clicked = context.getClickedPos();
		// Like spawn eggs: into a passable block (grass, snow layer) directly, else in front of the face.
		BlockPos pos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty()
			? clicked : clicked.relative(context.getClickedFace());
		double x = pos.getX() + 0.5;
		double y = pos.getY();
		double z = pos.getZ() + 0.5;
		AABB box = stored.baby()
			? EntityTypes.VILLAGER.getDimensions().scale(0.5F).makeBoundingBox(x, y, z) // vanilla baby scale
			: EntityTypes.VILLAGER.getSpawnAABB(x, y, z);
		if (!level.noCollision(box)) {
			return InteractionResult.FAIL; // would suffocate (under a block, in a 1-high gap): keep the item
		}
		Player player = context.getPlayer();
		float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
		if (release(stored, level, pos, yaw) == null) {
			return InteractionResult.FAIL;
		}
		stack.consume(1, player); // no-op in creative
		level.playSound(null, pos, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.0F);
		level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
			Consumer<Component> tooltip, TooltipFlag flag) {
		StoredVillager stored = stack.get(ModItems.STORED_VILLAGER);
		if (stored == null) {
			tooltip.accept(Component.translatable("tooltip.villagerpickup.empty").withStyle(ChatFormatting.GRAY));
			return;
		}
		stored.name().ifPresent(name -> tooltip.accept(name.copy().withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC)));
		VillagerData data = stored.data();
		String profession = data.profession().value().name().getString();
		String level = Component.translatableWithFallback(TooltipFormat.levelKey(data.level()),
			TooltipFormat.levelName(data.level())).getString();
		tooltip.accept(Component.literal(TooltipFormat.title(profession, level,
			TooltipFormat.hasLevel(data.profession().getRegisteredName()))).withStyle(ChatFormatting.GOLD));
		tooltip.accept(Component.translatable("tooltip.villagerpickup.type",
			TooltipFormat.prettyId(data.type().getRegisteredName())).withStyle(ChatFormatting.GRAY));
		if (stored.baby()) {
			tooltip.accept(Component.translatable("tooltip.villagerpickup.baby").withStyle(ChatFormatting.GRAY));
		}
		if (!stored.offers().isEmpty()) {
			tooltip.accept(Component.translatable("merchant.trades").withStyle(ChatFormatting.YELLOW));
		}
		for (StoredVillager.Offer offer : stored.offers()) {
			String line = TooltipFormat.offerLine(name(offer.costA()), offer.costA().getCount(),
				offer.costB().isEmpty() ? null : name(offer.costB()), offer.costB().getCount(),
				name(offer.result()), offer.result().getCount(), offer.outOfStock());
			tooltip.accept(Component.literal(" " + line)
				.withStyle(offer.outOfStock() ? ChatFormatting.DARK_GRAY : ChatFormatting.GRAY));
		}
	}

	/** Item name, plus the enchantments for enchanted books (the main reason to move a librarian). */
	private static String name(ItemStack stack) {
		String name = stack.getHoverName().getString();
		ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
		if (stored == null || stored.isEmpty()) {
			return name;
		}
		StringBuilder out = new StringBuilder(name).append(" (");
		boolean first = true;
		for (var entry : stored.entrySet()) {
			if (!first) {
				out.append(", ");
			}
			out.append(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString());
			first = false;
		}
		return out.append(')').toString();
	}
}
