package com.example;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.CommandBlockBlockEntity;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ExampleMod implements ModInitializer {
    public static final String MOD_ID = "modid";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("FindCommand готов к работе!");

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("findcommand")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("from", BlockPosArgumentType.blockPos())
                .then(CommandManager.argument("to", BlockPosArgumentType.blockPos())
                .then(CommandManager.argument("text", StringArgumentType.greedyString())
                .executes(ctx -> {
                    ServerCommandSource source = ctx.getSource();
                    ServerWorld world = source.getWorld();

                    BlockPos pos1 = BlockPosArgumentType.getLoadedBlockPos(ctx, "from");
                    BlockPos pos2 = BlockPosArgumentType.getLoadedBlockPos(ctx, "to");
                    String query = StringArgumentType.getString(ctx, "text").toLowerCase();

                    int minX = Math.min(pos1.getX(), pos2.getX());
                    int minY = Math.min(pos1.getY(), pos2.getY());
                    int minZ = Math.min(pos1.getZ(), pos2.getZ());
                    int maxX = Math.max(pos1.getX(), pos2.getX());
                    int maxY = Math.max(pos1.getY(), pos2.getY());
                    int maxZ = Math.max(pos1.getZ(), pos2.getZ());

                    long count = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
                    if (count > 1000000) {
                        source.sendError(Text.literal("Слишком большая область (" + count + " блоков). Лимит: 1 000 000."));
                        return 0;
                    }

                    source.sendMessage(Text.literal("Поиск по фразе \"" + query + "\" среди " + count + " блоков...").formatted(Formatting.GRAY));

                    int found = 0;
                    for (int x = minX; x <= maxX; x++) {
                        for (int y = minY; y <= maxY; y++) {
                            for (int z = minZ; z <= maxZ; z++) {
                                BlockPos p = new BlockPos(x, y, z);
                                BlockEntity be = world.getBlockEntity(p);
                                if (be instanceof CommandBlockBlockEntity cb) {
                                    String cmd = cb.getCommandExecutor().getCommand();
                                    if (cmd.toLowerCase().contains(query)) {
                                        found++;
                                        source.sendMessage(Text.literal("§6[" + x + ", " + y + ", " + z + "] §f" + cmd));
                                    }
                                }
                            }
                        }
                    }

                    source.sendMessage(Text.literal("Найдено совпадений: " + found).formatted(Formatting.GREEN));
                    return found;
                })))));
        });
    }
}
