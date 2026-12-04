package com.voidarsenal.test;

import com.voidarsenal.entity.HaloSentinelEntity;
import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.entity.ModEntityTypes;
import com.voidarsenal.item.ModItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class ModSpawnEggGameTest {
	@GameTest
	public void hollowStalkerSpawnEggSpawnsMob(GameTestHelper helper) {
		assertEggSpawns(helper, ModItems.HOLLOW_STALKER_SPAWN_EGG, HollowStalkerEntity.class);
	}

	@GameTest
	public void haloSentinelSpawnEggSpawnsMob(GameTestHelper helper) {
		assertEggSpawns(helper, ModItems.HALO_SENTINEL_SPAWN_EGG, HaloSentinelEntity.class);
	}

	private static <T extends net.minecraft.world.entity.Entity> void assertEggSpawns(
		GameTestHelper helper,
		net.minecraft.world.item.Item eggItem,
		Class<T> expectedClass
	) {
		ServerLevel level = helper.getLevel();
		BlockPos place = helper.absolutePos(new BlockPos(2, 1, 2));
		AABB box = AABB.ofSize(Vec3.atCenterOf(place), 8.0D, 8.0D, 8.0D);
		int before = level.getEntitiesOfClass(expectedClass, box, e -> true).size();

		Player player = helper.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atCenterOf(place));
		ItemStack stack = new ItemStack(eggItem);
		UseOnContext context = new UseOnContext(
			level,
			player,
			InteractionHand.MAIN_HAND,
			stack,
			new BlockHitResult(Vec3.atCenterOf(place), Direction.UP, place, false)
		);
		var result = stack.useOn(context);
		if (!result.consumesAction()) {
			helper.fail(Component.literal("Spawn egg useOn did not consume"), place);
			return;
		}
		int after = level.getEntitiesOfClass(expectedClass, box, e -> true).size();
		if (after <= before) {
			helper.fail(Component.literal("Expected mob to spawn from egg"), place);
			return;
		}
		helper.succeed();
	}
}