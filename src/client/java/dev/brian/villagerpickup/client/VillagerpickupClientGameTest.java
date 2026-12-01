package dev.brian.villagerpickup.client;

import com.terraformersmc.modmenu.ModMenu;
import com.terraformersmc.modmenu.gui.ModsScreen;
import dev.brian.villagerpickup.ModItems;
import dev.brian.villagerpickup.StoredVillager;
import dev.brian.villagerpickup.VillagerItem;
import dev.brian.villagerpickup.Villagerpickup;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * In-game test: boots the client, joins a world, picks villagers up with real sneak + right-click and puts
 * them back with a real right-click, asserting the stored data survives the round trip.
 * Run with {@code .\gradlew.bat runClientGameTest}; screenshots land in
 * {@code build\run\clientGameTest\screenshots}.
 */
public class VillagerpickupClientGameTest implements FabricClientGameTest {
	private static final BlockPos MOB_POS = new BlockPos(3, 101, 6);
	private static final BlockPos FLOOR = MOB_POS.below();
	private static final AABB AREA = new AABB(-2, 95, -2, 12, 110, 12);
	private static final String LIBRARIAN = "summon minecraft:villager 3.5 101 6.5 {NoAI:1b,Rotation:[180f,0f],"
		+ "CustomName:\"Bob\",Xp:15,VillagerData:{profession:\"minecraft:librarian\",level:2,type:\"minecraft:taiga\"},"
		+ "Offers:{Recipes:["
		+ "{buy:{id:\"minecraft:paper\",count:24},sell:{id:\"minecraft:emerald\",count:1},maxUses:16},"
		+ "{buy:{id:\"minecraft:emerald\",count:5},buyB:{id:\"minecraft:book\",count:1},"
		+ "sell:{id:\"minecraft:enchanted_book\",count:1,components:{\"minecraft:stored_enchantments\":{\"minecraft:mending\":1}}},"
		+ "maxUses:12,uses:12}]}}";

	@Override
	public void runTest(ClientGameTestContext context) {
		expect(FabricLoader.getInstance().isModLoaded(Villagerpickup.MOD_ID), Villagerpickup.MOD_ID + " is not loaded");

		context.waitForScreen(TitleScreen.class);
		context.waitTicks(60); // let the menu fade-in finish so the screenshot is clean

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(100);
			boolean inWorld = context.computeOnClient(mc -> mc.player != null && mc.level != null);
			expect(inWorld, "player/level missing after world creation");

			for (String path : new String[] {"villager", "baby_villager"}) {
				expect(BuiltInRegistries.ITEM.containsKey(Villagerpickup.id(path)), "item not registered: " + path);
			}
			pass("registration");

			// Stage: stone platform, survival, player facing +Z towards where the villagers stand.
			world.getServer().runCommand("gamemode survival @p");
			world.getServer().runCommand("fill -2 100 -2 10 100 10 stone");
			world.getServer().runCommand("fill -2 101 -2 10 105 10 air");
			world.getServer().runCommand("kill @e[type=!minecraft:player]");
			world.getServer().runCommand("tp @p 3.5 101 4.5 0 0");
			world.getServer().runCommand("time set day");
			context.waitTicks(10);

			// (0) without sneaking, right-click still opens vanilla trading and left-click still hits
			world.getServer().runCommand(LIBRARIAN);
			context.waitTicks(5);
			context.getInput().lookAt(MOB_POS);
			context.waitTicks(3);
			// Left-click first: right after a screen closes, the first click may only re-grab the mouse.
			leftClick(context);
			float health = world.getServer().computeOnServer(server -> villagers(server).getFirst().getHealth());
			expect(villagerCount(world) == 1 && health < 20.0F, "left-click should hit the villager (health " + health + ")");
			pass("left-click hits");
			rightClick(context);
			context.waitTicks(5);
			boolean trade = context.computeOnClient(mc -> mc.gui.screen() instanceof MerchantScreen);
			expect(trade, "plain right-click should open the trade screen");
			expect(villagerCount(world) == 1, "plain right-click must not pick the villager up");
			context.takeScreenshot("plain_use_trades");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(10);
			pass("plain right-click trades");
			world.getServer().runCommand("kill @e[type=minecraft:villager]");
			context.waitTicks(30); // dead mobs stay targetable during the death animation

			// (a) adult librarian: sneak + right-click picks it up into the inventory with all its data
			world.getServer().runCommand(LIBRARIAN);
			context.waitTicks(5);
			UUID original = world.getServer().computeOnServer(server -> villagers(server).getFirst().getUUID());
			context.getInput().lookAt(MOB_POS);
			context.waitTicks(3);
			context.takeScreenshot("before_pickup");
			sneakUse(context);
			expect(villagerCount(world) == 0, "villager should be gone after sneak + right-click");
			boolean noScreen = context.computeOnClient(mc -> mc.gui.screen() == null);
			expect(noScreen, "sneak pickup must not open the trade screen");
			String held = world.getServer().computeOnServer(server -> {
				ItemStack stack = player(server).getMainHandItem();
				StoredVillager stored = stack.get(ModItems.STORED_VILLAGER);
				if (stored == null) {
					return "no stored villager in " + stack;
				}
				return BuiltInRegistries.ITEM.getKey(stack.getItem()) + "|" + stored.data().profession().getRegisteredName()
					+ "|" + stored.data().level() + "|" + stored.data().type().getRegisteredName() + "|" + stored.baby()
					+ "|" + stored.name().map(Component::getString).orElse("-") + "|" + stored.offers().size()
					+ "|" + stored.offers().get(1).outOfStock() + "|" + stack.getCount();
			});
			expect(held.equals("villagerpickup:villager|minecraft:librarian|2|minecraft:taiga|false|Bob|2|true|1"),
				"picked-up item data: " + held);
			pass("adult pickup");

			// (b) tooltip text, read on the client from the synced component
			List<String> tooltip = context.computeOnClient(mc -> mc.player.getMainHandItem()
				.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL)
				.stream().map(Component::getString).toList());
			for (String line : new String[] {"Bob", "Librarian - Apprentice", "Type: Taiga", "24x Paper -> 1x Emerald",
					"5x Emerald + 1x Book -> 1x Enchanted Book (Mending) (out of stock)"}) {
				expect(tooltip.stream().anyMatch(l -> l.contains(line)), "tooltip lacks '" + line + "': " + tooltip);
			}
			pass("tooltip text");

			// (c) screenshot: hover the item in the survival inventory so the tooltip renders
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitForScreen(InventoryScreen.class);
			context.waitTicks(5);
			hoverHotbarSlot(context, 0);
			context.waitTicks(5);
			boolean hovered = context.computeOnClient(mc -> {
				Slot slot = (Slot) readField(mc.gui.screen(), "hoveredSlot");
				return slot != null && slot.getItem().is(ModItems.VILLAGER);
			});
			expect(hovered, "mouse is not over the villager item slot");
			context.takeScreenshot("tooltip_villager");
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);

			// (d) right-click the floor: the same villager comes back, the item is used up
			context.getInput().lookAt(FLOOR);
			context.waitTicks(3);
			rightClick(context);
			String placed = world.getServer().computeOnServer(server -> {
				List<Villager> list = villagers(server);
				if (list.size() != 1) {
					return "villagers: " + list.size();
				}
				Villager v = list.getFirst();
				return v.blockPosition().toShortString() + "|" + v.getVillagerData().profession().getRegisteredName()
					+ "|" + v.getVillagerData().level() + "|" + v.getVillagerData().type().getRegisteredName()
					+ "|" + v.getVillagerXp() + "|" + v.getCustomName().getString() + "|" + v.getOffers().size()
					+ "|" + BuiltInRegistries.ITEM.getKey(v.getOffers().get(0).getResult().getItem())
					+ "|" + v.getOffers().get(1).isOutOfStock()
					+ "|" + v.isNoAi() + "|" + v.isBaby() + "|" + !v.getUUID().equals(original)
					+ "|" + player(server).getMainHandItem().isEmpty();
			});
			expect(placed.equals("3, 101, 6|minecraft:librarian|2|minecraft:taiga|15|Bob|2|minecraft:emerald|true|true|false|true|true"),
				"placed villager: " + placed);
			pass("adult placed back with data, item consumed");
			context.getInput().lookAt(MOB_POS);
			context.waitTicks(5);
			context.takeScreenshot("placed_back");
			world.getServer().runCommand("kill @e[type=minecraft:villager]");
			context.waitTicks(30); // dead mobs stay targetable during the death animation

			// (e) baby: picked up into the baby item, comes back as a baby
			world.getServer().runCommand("summon minecraft:villager 3.5 101 6.5 {NoAI:1b,Age:-24000}");
			context.waitTicks(5);
			context.getInput().lookAt(MOB_POS);
			context.waitTicks(3);
			sneakUse(context);
			expect(villagerCount(world) == 0, "baby villager should be gone after sneak + right-click");
			expectHeld(world, "villagerpickup:baby_villager");
			context.getInput().lookAt(FLOOR);
			context.waitTicks(3);
			rightClick(context);
			boolean baby = world.getServer().computeOnServer(server -> {
				List<Villager> list = villagers(server);
				return list.size() == 1 && list.getFirst().isBaby();
			});
			expect(baby, "the baby item should place a baby villager");
			pass("baby round trip");
			world.getServer().runCommand("kill @e[type=minecraft:villager]");
			context.waitTicks(30); // dead mobs stay targetable during the death animation

			// (f) wandering traders are not picked up
			world.getServer().runCommand("summon minecraft:wandering_trader 3.5 101 6.5 {NoAI:1b}");
			context.waitTicks(5);
			context.getInput().lookAt(MOB_POS);
			context.waitTicks(3);
			sneakUse(context);
			context.getInput().pressKey(InputConstants.KEY_ESCAPE); // vanilla trading may have opened
			context.waitTicks(5);
			int traders = world.getServer().computeOnServer(server -> server.overworld()
				.getEntitiesOfClass(Entity.class, AREA, e -> e.getType() == EntityTypes.WANDERING_TRADER).size());
			expect(traders == 1, "wandering trader must not be picked up");
			expectHeld(world, "minecraft:air");
			pass("wandering trader ignored");
			world.getServer().runCommand("kill @e[type=minecraft:wandering_trader]");
			context.waitTicks(30);

			// (g) creative: pickup works, placing does not use the item up
			world.getServer().runCommand("gamemode creative @p");
			world.getServer().runCommand(LIBRARIAN);
			context.waitTicks(5);
			context.getInput().lookAt(MOB_POS);
			context.waitTicks(3);
			sneakUse(context);
			expectHeld(world, "villagerpickup:villager");
			context.getInput().lookAt(FLOOR);
			context.waitTicks(3);
			rightClick(context);
			expect(villagerCount(world) == 1, "creative placement should spawn the villager");
			expectHeld(world, "villagerpickup:villager");
			pass("creative keeps the item");

			// sneak + right-click on a villager while holding a villager item picks up (entity use wins)
			context.getInput().lookAt(MOB_POS);
			context.waitTicks(3);
			sneakUse(context);
			expect(villagerCount(world) == 0, "holding a villager item, sneak-use should still pick up");
			int items = world.getServer().computeOnServer(server -> (int) player(server).getInventory()
				.getNonEquipmentItems().stream().filter(s -> s.is(ModItems.VILLAGER)).count());
			expect(items == 2, "expected 2 villager items after picking up while holding one, got " + items);
			pass("pickup while holding a villager item");
			world.getServer().runCommand("gamemode survival @p");

			// (i) villager items do not burn
			boolean fireproof = world.getServer().computeOnServer(server -> {
				ItemStack stack = player(server).getMainHandItem();
				ServerLevel level = server.overworld();
				return stack.is(ModItems.VILLAGER) && !stack.canBeHurtBy(level.damageSources().lava())
					&& !stack.canBeHurtBy(level.damageSources().inFire());
			});
			expect(fireproof, "villager items should be fire resistant");
			pass("fire resistant");

			// (j) placing into a 1-high gap fails and keeps the item (it would suffocate)
			world.getServer().runCommand("setblock 3 102 6 stone");
			context.waitTicks(3);
			context.getInput().lookAt(FLOOR);
			context.waitTicks(3);
			rightClick(context);
			expect(villagerCount(world) == 0, "placing into a 1-high gap must not spawn the villager");
			expectHeld(world, "villagerpickup:villager");
			pass("no placement into a 1-high gap");
			world.getServer().runCommand("setblock 3 102 6 air");
			context.waitTicks(3);

			// (k) never-opened librarian: the trades shown in the tooltip are the ones it comes back with
			String offers = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				Villager v = spawnVillager(level, new BlockPos(7, 101, 8));
				v.setVillagerData(v.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.LIBRARIAN));
				ItemStack stack = VillagerItem.capture(v, level);
				v.discard();
				StoredVillager stored = stack.get(ModItems.STORED_VILLAGER);
				Villager back = VillagerItem.release(stored, level, new BlockPos(7, 101, 8), 0.0F);
				if (back == null) {
					return "release failed";
				}
				List<StoredVillager.Offer> restored = back.getOffers().stream().map(o -> new StoredVillager.Offer(
					o.getCostA().copy(), o.getCostB().copy(), o.getResult().copy(), o.isOutOfStock())).toList();
				back.discard();
				if (stored.offers().isEmpty()) {
					return "no offers stored";
				}
				return restored.equals(stored.offers()) ? "ok" : "stored " + stored.offers() + " but restored " + restored;
			});
			expect(offers.equals("ok"), "unopened librarian offers: " + offers);
			pass("unopened offers match tooltip");

			// (l) sleeping villager: capture frees the bed and the released villager does not go back to it
			world.getServer().runCommand("setblock 8 101 3 minecraft:red_bed[facing=south,part=foot]");
			world.getServer().runCommand("setblock 8 101 4 minecraft:red_bed[facing=south,part=head]");
			context.waitTicks(3);
			String sleep = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos bed = new BlockPos(8, 101, 4);
				Villager v = spawnVillager(level, new BlockPos(8, 101, 2));
				v.startSleeping(bed);
				if (!v.isSleeping() || !level.getBlockState(bed).getValue(BlockStateProperties.OCCUPIED)) {
					return "setup: villager not asleep in the bed";
				}
				ItemStack stack = VillagerItem.capture(v, level);
				v.discard();
				boolean occupied = level.getBlockState(bed).getValue(BlockStateProperties.OCCUPIED);
				Villager back = VillagerItem.release(stack.get(ModItems.STORED_VILLAGER), level, new BlockPos(7, 101, 8), 0.0F);
				if (back == null) {
					return "release failed";
				}
				String result = occupied + "|" + back.isSleeping() + "|" + back.getSleepingPos().isPresent();
				back.discard();
				return result;
			});
			expect(sleep.equals("false|false|false"), "sleeping capture (occupied|sleeping|sleepingPos): " + sleep);
			pass("sleeping villager frees its bed");
			world.getServer().runCommand("fill 8 101 3 8 101 4 air");

			// (m) leashed villager: the lead drops where it was picked up, the stored villager is not leashed
			String leash = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				Villager v = spawnVillager(level, new BlockPos(7, 101, 8));
				v.setLeashedTo(player(server), true);
				if (!v.isLeashed()) {
					return "setup: not leashed";
				}
				ItemStack stack = VillagerItem.capture(v, level);
				v.discard();
				int leads = level.getEntitiesOfClass(ItemEntity.class, AREA, e -> e.getItem().is(Items.LEAD)).size();
				Villager back = VillagerItem.release(stack.get(ModItems.STORED_VILLAGER), level, new BlockPos(7, 101, 8), 0.0F);
				if (back == null) {
					return "release failed";
				}
				String result = leads + "|" + back.isLeashed();
				back.discard();
				return result;
			});
			expect(leash.equals("1|false"), "leashed capture (dropped leads|leashed): " + leash);
			pass("leash dropped on pickup");
			world.getServer().runCommand("kill @e[type=minecraft:item]");

			// (h) both item textures in the hotbar, next to the vanilla spawn egg
			world.getServer().runCommand("kill @e[type=minecraft:villager]");
			context.waitTicks(30); // dead mobs stay targetable during the death animation
			world.getServer().runCommand("item replace entity @p hotbar.1 with villagerpickup:baby_villager");
			world.getServer().runCommand("item replace entity @p hotbar.2 with minecraft:villager_spawn_egg");
			context.getInput().lookAt(0f, 20f);
			context.waitTicks(10);
			context.takeScreenshot("hotbar_items");

			// Mod Menu (dev-only): the mod must be registered in its list and the Mods screen must open.
			boolean listed = context.computeOnClient(mc -> ModMenu.MODS.containsKey(Villagerpickup.MOD_ID));
			expect(listed, Villagerpickup.MOD_ID + " is not listed in Mod Menu");
			context.setScreen(() -> new ModsScreen(null));
			context.waitTicks(20);
			context.takeScreenshot("mod_menu");
			pass("mod menu");
		}
	}

	private static void leftClick(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyAttack);
		context.waitTicks(5);
	}

	/** Hold sneak (synced to the server like any sneak input), then use: the pickup gesture. */
	private static void sneakUse(ClientGameTestContext context) {
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(5);
	}

	private static void rightClick(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
	}

	/** Moves the real cursor onto a hotbar slot of the open container screen. */
	private static void hoverHotbarSlot(ClientGameTestContext context, int hotbarIndex) {
		double[] pos = context.computeOnClient(mc -> {
			if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
				return null;
			}
			Slot target = screen.getMenu().slots.stream()
				.filter(s -> s.container == mc.player.getInventory() && s.getContainerSlot() == hotbarIndex)
				.findFirst().orElseThrow();
			int left = (int) readField(screen, "leftPos");
			int top = (int) readField(screen, "topPos");
			double scale = mc.getWindow().getGuiScale();
			return new double[] {(left + target.x + 8) * scale, (top + target.y + 8) * scale};
		});
		expect(pos != null, "no container screen open");
		context.getInput().setCursorPos(pos[0], pos[1]);
	}

	/** Test-only access to protected screen fields (names are stable: the game is unobfuscated). */
	private static Object readField(Object target, String name) {
		for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f.get(target);
			} catch (NoSuchFieldException ignored) {
				// keep walking up
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		}
		throw new AssertionError("field " + name + " not found on " + target.getClass());
	}

	/** A fresh, AI-less villager standing at {@code pos} (server thread only). */
	private static Villager spawnVillager(ServerLevel level, BlockPos pos) {
		Villager v = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
		v.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
		v.setNoAi(true);
		level.addFreshEntity(v);
		return v;
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static List<Villager> villagers(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(Villager.class, AREA, Entity::isAlive);
	}

	private static int villagerCount(TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> villagers(server).size());
	}

	private static void expectHeld(TestSingleplayerContext world, String id) {
		String actual = world.getServer().computeOnServer(server ->
			BuiltInRegistries.ITEM.getKey(player(server).getMainHandItem().getItem()).toString());
		expect(actual.equals(id), "expected " + id + " in the main hand but held " + actual);
	}

	private static void pass(String step) {
		System.out.println("[villagerpickup-gametest] PASS " + step);
	}

	private static void expect(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
