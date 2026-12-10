package com.example;

import com.mojang.brigadier.context.ParsedCommandNode;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;

import java.util.ArrayList;
import java.util.List;

public class ExampleMod implements ModInitializer {

    private record FoundBlock(int x, int y, int z, String command) {}

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("findcommand")
                .then(Commands.argument("from", BlockPosArgument.blockPos())
                .then(Commands.argument("to", BlockPosArgument.blockPos())
                .then(Commands.argument("text", MessageArgument.message())
                .executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    ServerLevel world = source.getLevel();

                    BlockPos pos1 = BlockPosArgument.getLoadedBlockPos(ctx, "from");
                    BlockPos pos2 = BlockPosArgument.getLoadedBlockPos(ctx, "to");

                    // Достаём сырой текст без подмены селекторов @a/@s
                    List<ParsedCommandNode<CommandSourceStack>> nodes = ctx.getNodes();
                    String rawQuery = nodes.get(nodes.size() - 1).getRange().get(ctx.getInput());
                    String lowerQuery = rawQuery.toLowerCase();

                    int minX = Math.min(pos1.getX(), pos2.getX());
                    int minY = Math.min(pos1.getY(), pos2.getY());
                    int minZ = Math.min(pos1.getZ(), pos2.getZ());
                    int maxX = Math.max(pos1.getX(), pos2.getX());
                    int maxY = Math.max(pos1.getY(), pos2.getY());
                    int maxZ = Math.max(pos1.getZ(), pos2.getZ());

                    long count = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
                    if (count > 1000000) {
                        source.sendFailure(Component.literal("§cСлишком большая область: " + count + " блоков (макс. 1 000 000)."));
                        return 0;
                    }

                    // 1. Поиск... (aqua, подчёркнуты координаты и искомый текст)
                    String coordsRange = minX + " " + minY + " " + minZ + " ~ " + maxX + " " + maxY + " " + maxZ;
                    source.sendSystemMessage(Component.literal("§bПоиск в координатах §n" + coordsRange + "§r§b со значением §n" + rawQuery + "§r§b..."));

                    // 2. Сбор всех совпадений
                    List<FoundBlock> matches = new ArrayList<>();
                    for (int x = minX; x <= maxX; x++) {
                        for (int y = minY; y <= maxY; y++) {
                            for (int z = minZ; z <= maxZ; z++) {
                                BlockPos p = new BlockPos(x, y, z);
                                BlockEntity be = world.getBlockEntity(p);
                                if (be instanceof CommandBlockEntity cb) {
                                    String cmd = cb.getCommandBlock().getCommand();
                                    if (cmd.toLowerCase().contains(lowerQuery)) {
                                        matches.add(new FoundBlock(x, y, z, cmd));
                                    }
                                }
                            }
                        }
                    }

                    // 3. Совпало: [число] (aqua, число подчёркнуто)
                    source.sendSystemMessage(Component.literal("§bСовпало: §n" + matches.size() + "§r§b"));

                    // 4. Список блоков
                    for (FoundBlock block : matches) {
                        String snippet = makeSnippet(block.command(), lowerQuery);
                        String tpCmd = "/tp @s " + block.x() + " " + block.y() + " " + block.z();

                        MutableComponent line = Component.empty();

                        // Лаймовые координаты с кликабельным вводом /tp в чат
                        MutableComponent coordText = Component.literal("§a[" + block.x() + " " + block.y() + " " + block.z() + "]")
                            .withStyle(style -> style.withClickEvent(new ClickEvent.SuggestCommand(tpCmd)));

                        line.append(coordText);
                        line.append(Component.literal(" §f" + snippet));

                        source.sendSystemMessage(line);
                    }

                    return matches.size();
                })))));
        });
    }

    private static String makeSnippet(String fullCommand, String lowerQuery) {
        String lowerCmd = fullCommand.toLowerCase();
        int idx = lowerCmd.indexOf(lowerQuery);
        if (idx == -1) {
            return fullCommand;
        }

        int matchEnd = idx + lowerQuery.length();

        // 5 символов ДО
        String prefix;
        if (idx > 5) {
            prefix = "..." + fullCommand.substring(idx - 5, idx);
        } else {
            prefix = fullCommand.substring(0, idx);
        }

        // Само найденное значение
        String matched = fullCommand.substring(idx, matchEnd);

        // 5 символов ПОСЛЕ
        String suffix;
        int remainingAfter = fullCommand.length() - matchEnd;
        if (remainingAfter > 5) {
            suffix = fullCommand.substring(matchEnd, matchEnd + 5) + "...";
        } else {
            suffix = fullCommand.substring(matchEnd);
        }

        return prefix + matched + suffix;
    }
}
