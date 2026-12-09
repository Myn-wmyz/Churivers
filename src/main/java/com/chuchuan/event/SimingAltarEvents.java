package com.chuchuan.event;

import com.chuchuan.advancement.ModTriggers;
import com.chuchuan.attachment.ModAttachments;
import com.chuchuan.registry.ModBlocks;
import com.chuchuan.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.concurrent.ThreadLocalRandom;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 司命祭（设计文档 5.5 章）。
 * 祭坛：禅玉盘（玉×4、竹板×2、钻石×1、兰×1、金锭×1 合成）。
 * 手持祭品右击：每次随机一位司命受祭——少司命喜花酒，大司命喜下界残骸。
 * 合口味 → 该司命的奖赏；不合 → 惩罚。连对/连错计数 ±4 各得成就。
 * TODO：最命 -1、禁止回血 20 分钟依赖属性/数据系统，暂以消息占位。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class SimingAltarEvents {
    private SimingAltarEvents() {}

    private enum God { SHAO, DA }

    @SubscribeEvent
    public static void onPlateClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.getBlockState(event.getPos()).getBlock() != ModBlocks.CHAN_YU_PLATE.get()) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.isEmpty() || held.is(ModItems.CHAN_YU_PLATE_ITEM.get())) {
            return;
        }
        event.setCanceled(true);
        if (level.isClientSide()) {
            return;
        }
        God god = ThreadLocalRandom.current().nextBoolean() ? God.SHAO : God.DA;
        boolean correct = (god == God.SHAO && held.is(ModItems.HUA_JIU.get()))
                || (god == God.DA && held.is(Items.ANCIENT_DEBRIS));
        held.shrink(1);
        ServerLevel serverLevel = (ServerLevel) level;
        ServerPlayer serverPlayer = (ServerPlayer) player;
        if (correct) {
            reward(serverLevel, serverPlayer, god);
        } else {
            punish(serverPlayer, god);
        }
        updateStreak(serverPlayer, correct);
    }

    private static void reward(ServerLevel level, ServerPlayer player, God god) {
        ThreadLocalRandom rand = ThreadLocalRandom.current();
        BlockPos drop = player.blockPosition().above();
        if (god == God.SHAO) {
            float roll = rand.nextFloat();
            if (roll < 0.25f) {
                Block.popResource(level, drop, new ItemStack(Items.ENDER_PEARL, 64));
            } else if (roll < 0.50f) {
                Item[] flowers = {Items.POPPY, Items.BLUE_ORCHID, Items.ALLIUM, Items.AZURE_BLUET,
                        Items.RED_TULIP, Items.WHITE_TULIP, Items.OXEYE_DAISY, Items.CORNFLOWER};
                for (int i = 0; i < 9; i++) {
                    Block.popResource(level, drop, new ItemStack(flowers[rand.nextInt(flowers.length)]));
                }
            } else if (roll < 0.75f) {
                Block.popResource(level, drop, new ItemStack(ModItems.XIA.get(), 32)); // 半盒瑕
            } else {
                Block.popResource(level, drop, new ItemStack(ModItems.MING_JADE.get())); // 命玉
            }
            player.sendSystemMessage(Component.literal("少司命展颜，赐下薄礼。"));
        } else {
            float roll = rand.nextFloat();
            if (roll < 0.05f) {
                Block.popResource(level, drop, new ItemStack(ModItems.YUYU_ALLOY_INGOT.get())); // 狱玉锭
            } else if (roll < 0.20f) {
                Block.popResource(level, drop, new ItemStack(Items.NETHERITE_INGOT));
            } else if (roll < 0.60f) {
                Item[] templates = {Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                        Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE,
                        Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE};
                Block.popResource(level, drop, new ItemStack(templates[rand.nextInt(templates.length)]));
            } else if (roll < 0.80f) {
                Block.popResource(level, drop, new ItemStack(ModItems.XIAN_JADE.get())); // 弦玉
            } else {
                Block.popResource(level, drop, new ItemStack(Items.DIAMOND_BLOCK, 16));
            }
            player.sendSystemMessage(Component.literal("大司命颔首，赐下重赏。"));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    private static void punish(ServerPlayer player, God god) {
        ThreadLocalRandom rand = ThreadLocalRandom.current();
        if (god == God.SHAO) {
            float roll = rand.nextFloat();
            if (roll < 0.50f) {
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 1200, 0)); // 黑暗 60s
            } else if (roll < 0.95f) {
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 1200, 254)); // 中毒 255 级 60s
            } else {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 36000, 2)); // 挖掘疲劳Ⅲ 30min
            }
            player.sendSystemMessage(Component.literal("少司命蹙眉：「这不是我要的。」"));
        } else {
            float roll = rand.nextFloat();
            if (roll < 0.50f) {
                player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 9)); // 漂浮Ⅹ 10s
            } else if (roll < 0.85f) {
                player.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 2)); // 凋零Ⅲ 2s
            } else if (roll < 0.95f) {
                // TODO 最命 -1（待属性系统），暂以消息占位
                player.sendSystemMessage(Component.literal("大司命冷目：你最命减一。（占位，属性系统未实装）"));
            } else {
                // TODO 禁止回血 20 分钟（待属性系统），暂以消息占位
                player.sendSystemMessage(Component.literal("大司命拂袖：你已被禁止回血 20 分钟。（占位，属性系统未实装）"));
            }
            if (roll < 0.85f) {
                player.sendSystemMessage(Component.literal("大司命怒：「献错祭品，当受惩戒。」"));
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 0.6f, 1.4f);
    }

    private static void updateStreak(ServerPlayer player, boolean correct) {
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        int streak = holder.getData(ModAttachments.SIMING_STREAK);
        streak = correct ? Math.min(streak + 1, 4) : Math.max(streak - 1, -4);
        holder.setData(ModAttachments.SIMING_STREAK, streak);
        if (streak == 4) {
            ModTriggers.SIMING_4_RIGHT.get().trigger(player);
        } else if (streak == -4) {
            ModTriggers.SIMING_4_WRONG.get().trigger(player);
        }
        player.sendSystemMessage(Component.literal("司命缘法：" + (streak > 0 ? "连对 " + streak : streak < 0 ? "连错 " + (-streak) : "两讫") + " 次"));
    }
}
