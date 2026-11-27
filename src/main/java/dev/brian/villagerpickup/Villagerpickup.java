package dev.brian.villagerpickup;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Villagerpickup implements ModInitializer {
	public static final String MOD_ID = "villagerpickup";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModItems.initialize();
		AttackEntityCallback.EVENT.register(Villagerpickup::onAttack);
	}

	/**
	 * Left-clicking a villager picks it up instead of hurting it. Runs on both sides: the client
	 * returns SUCCESS so it skips its own attack (Fabric still sends the attack packet), and the
	 * server, which knows the real trading state, does the pickup.
	 */
	public static InteractionResult onAttack(Player player, Level level, InteractionHand hand, Entity entity,
			EntityHitResult hit) {
		boolean trading = entity instanceof Villager v && v.isTrading();
		if (!PickupRules.canPickUp(targetOf(entity), entity.isAlive(), trading, player.isSpectator())) {
			return InteractionResult.PASS;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}
		Villager villager = (Villager) entity;
		ItemStack stack = VillagerItem.capture(villager, serverLevel);
		villager.discard();
		// Adds to the inventory, drops whatever does not fit at the player's feet.
		player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
		level.playSound(null, villager.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	static PickupRules.Target targetOf(Entity entity) {
		if (entity instanceof Villager) {
			return PickupRules.Target.VILLAGER;
		}
		if (entity instanceof WanderingTrader) {
			return PickupRules.Target.WANDERING_TRADER;
		}
		if (entity instanceof ZombieVillager) {
			return PickupRules.Target.ZOMBIE_VILLAGER;
		}
		return PickupRules.Target.OTHER;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Translation key following the vanilla convention: {@code category.modid.path}. */
	public static String langKey(String category, String path) {
		return category + "." + MOD_ID + "." + path;
	}
}
