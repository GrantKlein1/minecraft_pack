package com.voidarsenal.test;

import com.voidarsenal.client.dawnblade.DawnbladeClientVfx;
import com.voidarsenal.client.sword.VoidSwordClientVfx;
import com.voidarsenal.entity.HaloSentinelEntity;
import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.entity.ModEntityTypes;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.sword.VoidRiftEntity;
import com.voidarsenal.sword.VoidRiftRegistration;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import org.apache.commons.lang3.function.FailableConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;

@SuppressWarnings("UnstableApiUsage")
public final class VoidArsenalClientMixinGameTest implements FabricClientGameTest {
	public static final String TITLE_SCREEN_MARKER = "voidarsenal: client gametest reached title screen";
	public static final String RIFT_RENDER_MARKER = "voidarsenal: client gametest void rift render step";
	public static final String HALO_SENTINEL_RENDER_MARKER = "voidarsenal: client gametest halo sentinel render step";
	private static final Logger LOGGER = LoggerFactory.getLogger(VoidArsenalClientMixinGameTest.class);
	private static final int RENDER_FRAME_TICKS = 8;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitForScreen(TitleScreen.class);
		LOGGER.info(TITLE_SCREEN_MARKER);
		MixinEnvironment.getCurrentEnvironment().audit();

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			var connection = singleplayer.getConnection();
			var server = singleplayer.getServer();

			runOnServerUnchecked(server, minecraftServer -> VoidRiftRegistration.ensureRegistered());

			runOnServerUnchecked(server, minecraftServer -> {
				ServerLevel level = connection.getServerLevel();
				ServerPlayer player = connection.getServerPlayer();
				BlockPos spawnPos = BlockPos.containing(player.position());

				HollowStalkerEntity stalker = ModEntityTypes.HOLLOW_STALKER.create(
					level,
					null,
					spawnPos,
					EntitySpawnReason.COMMAND,
					false,
					false
				);
				if (stalker == null) {
					throw new IllegalStateException("Failed to spawn Hollow Stalker in client gametest");
				}
				stalker.setPos(spawnPos.getX() + 1.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
				level.addFreshEntity(stalker);

				HaloSentinelEntity sentinel = ModEntityTypes.HALO_SENTINEL.create(
					level,
					null,
					spawnPos,
					EntitySpawnReason.COMMAND,
					false,
					false
				);
				if (sentinel == null) {
					throw new IllegalStateException("Failed to spawn Halo Sentinel in client gametest");
				}
				sentinel.setPos(spawnPos.getX() - 1.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
				level.addFreshEntity(sentinel);

				Vec3 riftCenter = player.position().add(2.0, 0.0, 0.0);
				VoidRiftEntity rift = new VoidRiftEntity(level, player, riftCenter, player.getLookAngle());
				level.addFreshEntity(rift);
			});

			connection.waitForClientboundEntityUpdates(
				ModEntityTypes.HOLLOW_STALKER,
				ModEntityTypes.HALO_SENTINEL,
				VoidRiftRegistration.VOID_RIFT
			);
			connection.waitForChunksRender();
			context.waitTicks(RENDER_FRAME_TICKS);
			context.takeScreenshot("voidarsenal-mod-entities");
			context.waitTicks(2);
			context.takeScreenshot("voidarsenal-mod-entities-frame-2");

			runOnClientUnchecked(context, client -> {
				EntityRenderDispatcher dispatcher = client.getEntityRenderDispatcher();
				for (Entity entity : connection.getClientLevel().entitiesForRendering()) {
					if (!isModEntity(entity)) {
						continue;
					}
					if (dispatcher.getRenderer(entity) == null) {
						throw new IllegalStateException(
							"Missing EntityRenderer for " + entity.getType().getDescription().getString()
						);
					}
				}
			});

			LOGGER.info(RIFT_RENDER_MARKER);
			LOGGER.info(HALO_SENTINEL_RENDER_MARKER);

			runOnServerUnchecked(server, minecraftServer -> {
				ServerPlayer player = connection.getServerPlayer();
				player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(ModItems.VOID_SWORD));
			});
			context.waitTicks(6);
			runOnClientUnchecked(context, client -> {
				if (client.player != null) {
					VoidSwordClientVfx.runHeldEffectSelfTest(client.player);
				}
			});
			context.waitTicks(4);
			LOGGER.info(VoidSwordClientVfx.HELD_EFFECT_GAMETEST_MARKER);

			runOnServerUnchecked(server, minecraftServer -> {
				ServerPlayer player = connection.getServerPlayer();
				player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(ModItems.DAWNBLADE));
			});
			context.waitTicks(6);
			runOnClientUnchecked(context, client -> {
				if (client.player != null) {
					DawnbladeClientVfx.runHeldEffectSelfTest(client.player);
				}
			});
			context.waitTicks(4);
			LOGGER.info(DawnbladeClientVfx.HELD_EFFECT_GAMETEST_MARKER);
		}
	}

	private static void runOnServerUnchecked(TestServerContext server, FailableConsumer<MinecraftServer, ?> action) {
		try {
			server.runOnServer(action);
		} catch (Throwable throwable) {
			throw new AssertionError("Client gametest server step failed", throwable);
		}
	}

	private static void runOnClientUnchecked(ClientGameTestContext context, FailableConsumer<Minecraft, ?> action) {
		try {
			context.runOnClient(action);
		} catch (Throwable throwable) {
			throw new AssertionError("Client gametest client step failed", throwable);
		}
	}

	private static boolean isModEntity(Entity entity) {
		return entity.getType() == ModEntityTypes.HOLLOW_STALKER
			|| entity.getType() == ModEntityTypes.HALO_SENTINEL
			|| entity.getType() == VoidRiftRegistration.VOID_RIFT;
	}
}