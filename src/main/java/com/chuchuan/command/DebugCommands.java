package com.chuchuan.command;

import com.chuchuan.attachment.ModAttachments;
import com.chuchuan.event.DongjunAltarEvents;
import com.chuchuan.event.GuoshangAltarEvents;
import com.chuchuan.event.ShanguiAltarEvents;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 调试命令（/chuchuan …，需要权限等级 2，即开启作弊的单人/OP）：
 * - dongjun artifact <lidong|yanxing> <0~1>   调东君祭神器概率
 * - dongjun count <n>                         设自己的东君祭累计次数，并施加对应档位效果
 * - guoshang count <n>                        设自己的国殇祭累计次数，并施加对应档位力量
 * - shangui count <n>                         设自己的山鬼祭累计次数
 * - shangui platedrop <0~1>                   调供盘掉率
 * - hebo reset                                清空自己的河伯祭每日计数
 */
@EventBusSubscriber(modid = MOD_ID)
public final class DebugCommands {
    private DebugCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("chuchuan")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("dongjun")
                        .then(Commands.literal("artifact")
                                .then(Commands.argument("which", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(new String[]{"lidong", "yanxing"}, builder))
                                        .then(Commands.argument("chance", FloatArgumentType.floatArg(0.0f, 1.0f))
                                                .executes(ctx -> setArtifactChance(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "which"),
                                                        FloatArgumentType.getFloat(ctx, "chance"))))))
                        .then(Commands.literal("count")
                                .then(Commands.argument("n", IntegerArgumentType.integer(0))
                                        .executes(ctx -> setOwnCount(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "n"), "dongjun")))))
                .then(Commands.literal("guoshang")
                        .then(Commands.literal("count")
                                .then(Commands.argument("n", IntegerArgumentType.integer(0))
                                        .executes(ctx -> setOwnCount(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "n"), "guoshang")))))
                .then(Commands.literal("siming")
                        .then(Commands.literal("streak")
                                .then(Commands.argument("n", IntegerArgumentType.integer(-4, 4))
                                        .executes(ctx -> setSimingStreak(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "n"))))))
                .then(Commands.literal("shangui")
                        .then(Commands.literal("count")
                                .then(Commands.argument("n", IntegerArgumentType.integer(0))
                                        .executes(ctx -> setOwnCount(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "n"), "shangui"))))
                        .then(Commands.literal("platedrop")
                                .then(Commands.argument("chance", FloatArgumentType.floatArg(0.0f, 1.0f))
                                        .executes(ctx -> {
                                            float c = FloatArgumentType.getFloat(ctx, "chance");
                                            ShanguiAltarEvents.plateDropChance = c;
                                            ctx.getSource().sendSystemMessage(Component.literal("山鬼供盘掉率已设为 " + c));
                                            return 1;
                                        }))))
                .then(Commands.literal("hebo")
                        .then(Commands.literal("reset")
                                .executes(ctx -> resetHebo(ctx.getSource())))));
    }

    private static int setSimingStreak(CommandSourceStack source, int n) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendSystemMessage(Component.literal("该命令只能由玩家执行"));
            return 0;
        }
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        holder.setData(ModAttachments.SIMING_STREAK, n);
        source.sendSystemMessage(Component.literal("司命连对/连错计数已设为 " + n));
        return 1;
    }

    private static int setArtifactChance(CommandSourceStack source, String which, float chance) {
        switch (which) {
            case "lidong" -> {
                DongjunAltarEvents.lidongChance = chance;
                source.sendSystemMessage(Component.literal("离东概率已设为 " + chance));
            }
            case "yanxing" -> {
                DongjunAltarEvents.yanxingChance = chance;
                source.sendSystemMessage(Component.literal("湮星概率已设为 " + chance));
            }
            default -> {
                source.sendSystemMessage(Component.literal("未知神器：" + which + "（可选 lidong / yanxing）"));
                return 0;
            }
        }
        return 1;
    }

    private static int setOwnCount(CommandSourceStack source, int n, String which) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendSystemMessage(Component.literal("该命令只能由玩家执行"));
            return 0;
        }
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        switch (which) {
            case "dongjun" -> {
                holder.setData(ModAttachments.DONGJUN_COUNT, n);
                // 同步施加对应档位的祭坛效果（与祭祀一致），方便直接测试
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, DongjunAltarEvents.EFFECT_TICKS, 0));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, DongjunAltarEvents.EFFECT_TICKS, Math.min(n, 4) - 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, DongjunAltarEvents.EFFECT_TICKS, Math.min(n, 7) - 1));
            }
            case "guoshang" -> {
                holder.setData(ModAttachments.GUOSHANG_COUNT, n);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, GuoshangAltarEvents.EFFECT_TICKS, Math.min(n * 2, 20) - 1));
                source.sendSystemMessage(Component.literal("guoshang 累计次数已设为 " + n
                        + "，力量" + GuoshangAltarEvents.roman(Math.min(n * 2, 20)) + "已施加（效果图标在Ⅹ级以上不显示等级）"));
                return 1;
            }
            case "shangui" -> holder.setData(ModAttachments.SHANGUI_COUNT, n);
        }
        source.sendSystemMessage(Component.literal(which + " 累计次数已设为 " + n + "，并已施加对应效果"));
        return 1;
    }

    private static int resetHebo(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendSystemMessage(Component.literal("该命令只能由玩家执行"));
            return 0;
        }
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        holder.setData(ModAttachments.HEBO_DAILY, (List<Integer>) new ArrayList<>(Collections.nCopies(9, 0)));
        source.sendSystemMessage(Component.literal("河伯祭每日计数已清空"));
        return 1;
    }
}
