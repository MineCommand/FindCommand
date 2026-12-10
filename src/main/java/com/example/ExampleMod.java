package com.example;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ExampleMod implements ModInitializer {

    private record FoundBlock(int x, int y, int z, String command) {}

    private static final Map<UUID, BlockPos> POS1_MAP = new HashMap<>();
    private static final Map<UUID, BlockPos> POS2_MAP = new HashMap<>();
    private static final UUID CONSOLE_UUID = new UUID(0L, 0L);

    @Override
    public void onInitialize() {
        FindCommandConfig.load();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("findcommand")
                .then(Commands.literal("pos1")
                    .executes(ctx -> setPos(ctx.getSource(), BlockPos.containing(ctx.getSource().getPosition()), true))
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(ctx -> setPos(ctx.getSource(), BlockPosArgument.getBlockPos(ctx, "pos"), true))))
                .then(Commands.literal("pos2")
                    .executes(ctx -> setPos(ctx.getSource(), BlockPos.containing(ctx.getSource().getPosition()), false))
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(ctx -> setPos(ctx.getSource(), BlockPosArgument.getBlockPos(ctx, "pos"), false))))
                .then(Commands.literal("search")
                    .then(Commands.argument("text", MessageArgument.message())
                        .executes(this::executePosSearch)))
                .then(Commands.argument("from", BlockPosArgument.blockPos())
                    .then(Commands.argument("to", BlockPosArgument.blockPos())
                        .then(Commands.argument("text", MessageArgument.message())
                            .executes(this::executeRangeSearch))))
            );
        });
    }

    private UUID getSenderId(CommandSourceStack source) {
        return source.getEntity() != null ? source.getEntity().getUUID() : CONSOLE_UUID;
    }

    private int setPos(CommandSourceStack source, BlockPos pos, boolean isFirst) {
        UUID id = getSenderId(source);
        if (isFirst) {
            POS1_MAP.put(id, pos);
        } else {
            POS2_MAP.put(id, pos);
        }
        String key = isFirst ? "findcommand.msg.pos1_set" : "findcommand.msg.pos2_set";
        FindCommandConfig cfg = FindCommandConfig.get();
        source.sendSystemMessage(
            Component.translatable(key, pos.getX(), pos.getY(), pos.getZ())
                .withStyle(cfg.getHeaderFormatting())
        );
        return 1;
    }

    private int executePosSearch(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        UUID id = getSenderId(source);
        BlockPos p1 = POS1_MAP.get(id);
        BlockPos p2 = POS2_MAP.get(id);

        if (p1 == null || p2 == null) {
            source.sendFailure(Component.translatable("findcommand.msg.pos_not_set"));
            return 0;
        }

        List<ParsedCommandNode<CommandSourceStack>> nodes = ctx.getNodes();
        String rawQuery = nodes.get(nodes.size() - 1).getRange().get(ctx.getInput());
        return runSearch(source, p1, p2, rawQuery);
    }

    private int executeRangeSearch(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos1 = BlockPosArgument.getBlockPos(ctx, "from");
        BlockPos pos2 = BlockPosArgument.getBlockPos(ctx, "to");
        List<ParsedCommandNode<CommandSourceStack>> nodes = ctx.getNodes();
        String rawQuery = nodes.get(nodes.size() - 1).getRange().get(ctx.getInput());
        return runSearch(source, pos1, pos2, rawQuery);
    }

    private int runSearch(CommandSourceStack source, BlockPos pos1, BlockPos pos2, String rawQuery) {
        FindCommandConfig cfg = FindCommandConfig.get();
        ServerLevel world = source.getLevel();

        int minX = Math.min(pos1.getX(), pos2.getX());
        int minY = Math.min(pos1.getY(), pos2.getY());
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int maxY = Math.max(pos1.getY(), pos2.getY());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());

        long count = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (cfg.maxBlocks > 0 && count > cfg.maxBlocks) {
            source.sendFailure(Component.translatable("findcommand.msg.too_large", count, cfg.maxBlocks));
            return 0;
        }

        ChatFormatting headerColor = cfg.getHeaderFormatting();
        ChatFormatting coordColor = cfg.getCoordFormatting();
        ChatFormatting matchColor = cfg.getMatchFormatting();
        ChatFormatting snippetColor = cfg.getSnippetFormatting();

        String coordsRange = minX + " " + minY + " " + minZ + " ~ " + maxX + " " + maxY + " " + maxZ;
        MutableComponent underlinedCoords = Component.literal(coordsRange)
            .withStyle(style -> style.withColor(headerColor).withUnderlined(true));
        MutableComponent underlinedQuery = Component.literal(rawQuery)
            .withStyle(style -> style.withColor(headerColor).withUnderlined(true));

        source.sendSystemMessage(
            Component.translatable("findcommand.msg.searching", underlinedCoords, underlinedQuery)
                .withStyle(headerColor)
        );

        String preparedQuery = cfg.caseSensitive ? rawQuery : rawQuery.toLowerCase(Locale.ROOT);
        List<FoundBlock> matches = new ArrayList<>();

        // Быстрый поиск по загруженным чанкам вместо перебора каждого блока
        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk chunk = world.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;

                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof CommandBlockEntity cb) {
                        BlockPos p = cb.getBlockPos();
                        if (p.getX() >= minX && p.getX() <= maxX &&
                            p.getY() >= minY && p.getY() <= maxY &&
                            p.getZ() >= minZ && p.getZ() <= maxZ) {

                            String cmd = cb.getCommandBlock().getCommand();
                            String haystack = cfg.caseSensitive ? cmd : cmd.toLowerCase(Locale.ROOT);
                            if (haystack.contains(preparedQuery)) {
                                matches.add(new FoundBlock(p.getX(), p.getY(), p.getZ(), cmd));
                            }
                        }
                    }
                }
            }
        }

        MutableComponent underlinedCount = Component.literal(String.valueOf(matches.size()))
            .withStyle(style -> style.withColor(headerColor).withUnderlined(true));
        source.sendSystemMessage(
            Component.translatable("findcommand.msg.matched", underlinedCount)
                .withStyle(headerColor)
        );

        for (FoundBlock block : matches) {
            String tpCmd = "/tp @s " + block.x() + " " + block.y() + " " + block.z();

            MutableComponent line = Component.empty();
            MutableComponent coordText = Component.literal("[" + block.x() + " " + block.y() + " " + block.z() + "]")
                .withStyle(style -> style
                    .withColor(coordColor)
                    .withClickEvent(new ClickEvent.SuggestCommand(tpCmd))
                );

            line.append(coordText);
            line.append(Component.literal(" "));
            line.append(buildHighlightedSnippet(block.command(), preparedQuery, cfg.caseSensitive, cfg.prefixChars, cfg.suffixChars, snippetColor, matchColor));

            source.sendSystemMessage(line);
        }

        return matches.size();
    }

    private static MutableComponent buildHighlightedSnippet(
        String fullCommand,
        String preparedQuery,
        boolean caseSensitive,
        int prefixLen,
        int suffixLen,
        ChatFormatting snippetColor,
        ChatFormatting matchColor
    ) {
        String haystack = caseSensitive ? fullCommand : fullCommand.toLowerCase(Locale.ROOT);
        int idx = haystack.indexOf(preparedQuery);
        if (idx == -1) {
            return Component.literal(fullCommand).withStyle(snippetColor);
        }

        int matchEnd = idx + preparedQuery.length();

        String prefix;
        if (prefixLen <= 0) {
            prefix = idx > 0 ? "..." : "";
        } else if (idx > prefixLen) {
            prefix = "..." + fullCommand.substring(idx - prefixLen, idx);
        } else {
            prefix = fullCommand.substring(0, idx);
        }

        String matched = fullCommand.substring(idx, matchEnd);

        String suffix;
        int remainingAfter = fullCommand.length() - matchEnd;
        if (suffixLen <= 0) {
            suffix = remainingAfter > 0 ? "..." : "";
        } else if (remainingAfter > suffixLen) {
            suffix = fullCommand.substring(matchEnd, matchEnd + suffixLen) + "...";
        } else {
            suffix = fullCommand.substring(matchEnd);
        }

        MutableComponent result = Component.empty();
        if (!prefix.isEmpty()) {
            result.append(Component.literal(prefix).withStyle(snippetColor));
        }
        result.append(Component.literal(matched).withStyle(matchColor));
        if (!suffix.isEmpty()) {
            result.append(Component.literal(suffix).withStyle(snippetColor));
        }
        return result;
    }
}
