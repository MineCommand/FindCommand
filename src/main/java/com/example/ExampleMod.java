package com.example;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;

public class ExampleMod implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("findcommand")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("from", BlockPosArgument.blockPos())
                .then(Commands.argument("to", BlockPosArgument.blockPos())
                .then(Commands.argument("text", StringArgumentType.greedyString())
                .executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    ServerLevel world = source.getLevel();

                    BlockPos pos1 = BlockPosArgument.getLoadedBlockPos(ctx, "from");
                    BlockPos pos2 = BlockPosArgument.getLoadedBlockPos(ctx, "to");
                    String query = StringArgumentType.getString(ctx, "text").toLowerCase();

                    int minX = Math.min(pos1.getX(), pos2.getX());
                    int minY = Math.min(pos1.getY(), pos2.getY());
                    int minZ = Math.min(pos1.getZ(), pos2.getZ());
                    int maxX = Math.max(pos1.getX(), pos2.getX());
                    int maxY = Math.max(pos1.getY(), pos2.getY());
                    int maxZ = Math.max(pos1.getZ(), pos2.getZ());

                    long count = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
                    if (count > 1000000) {
                        source.sendFailure(Component.literal("Слишком большая область: " + count + " блоков (макс. 1 000 000)."));
                        return 0;
                    }

                    source.sendSystemMessage(Component.literal("Поиск \"" + query + "\" среди " + count + " блоков..."));

                    int found = 0;
                    for (int x = minX; x <= maxX; x++) {
                        for (int y = minY; y <= maxY; y++) {
                            for (int z = minZ; z <= maxZ; z++) {
                                BlockPos p = new BlockPos(x, y, z);
                                BlockEntity be = world.getBlockEntity(p);
                                if (be instanceof CommandBlockEntity cb) {
                                    String cmd = cb.getCommandBlock().getCommand();
                                    if (cmd.toLowerCase().contains(query)) {
                                        found++;
                                        source.sendSystemMessage(Component.literal("§6[" + x + ", " + y + ", " + z + "] §f" + cmd));
                                    }
                                }
                            }
                        }
                    }

                    source.sendSystemMessage(Component.literal("§aНайдено совпадений: " + found));
                    return found;
                })))));
        });
    }
}
