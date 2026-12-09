package com.chuchuan.event;

import com.chuchuan.advancement.ModTriggers;
import com.chuchuan.attachment.ModAttachments;
import com.chuchuan.registry.ModBlocks;
import com.chuchuan.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.concurrent.ThreadLocalRandom;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 东君祭（设计文档 5.2 章）。
 * 时辰：上午 7 时 ~ 9 时（游戏内 1000~3000 tick，6:00 = 0 tick）。
 * 6×6 结构（兰1~兰4 为祭品而非方块）：
 *   瑕 玉 兰 兰 玉 瑕
 *   玉 萤 萤 萤 烈 玉
 *   兰 萤 兰 兰 烈 兰
 *   兰 萤 兰 兰 烈 兰
 *   玉 萤 烈 烈 烈 玉
 *   瑕 玉 兰 兰 玉 瑕
 * 空手右击结构中任意兰席起祭，消耗：生牛肉、生羊肉、生猪肉各 16，桂酒 1。
 * 每次：抗火Ⅰ、生命恢复 +Ⅰ（上限Ⅳ）、力量 +Ⅰ（上限Ⅶ）、声望 +4（待声望系统）。
 * 累计 15 次得【烈日熔金】，且造成伤害时点燃目标（占位实现）。
 * 累计 18 次后：每次 5% 得离东、1% 得湮星（占位物品，每人各限一次）。
 * TODO：声望 +4；离东/湮星为占位物品，真身见设计文档 9.8/7 章；火焰穿透伤害待属性系统。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class DongjunAltarEvents {
    private DongjunAltarEvents() {}

    private static final long WINDOW_START = 1000;       // 上午 7 时
    private static final long WINDOW_END = 3000;         // 上午 9 时
    private static final int EFFECT_TICKS = 1_728_000;   // 效果持续 24 游戏小时（类常驻占位）

    /** 调试命令可调（/chuchuan dongjun artifact …）：离东/湮星单次祭祀掉落概率 */
    public static float lidongChance = 0.05f;
    public static float yanxingChance = 0.01f;
    /** 防火敌人被点燃时附加的穿透伤害（占位，待属性系统） */
    public static float fireBypassDamage = 4.0f;

    /** 结构符号：X=瑕块 J=玉块 L=兰席 G=萤石 F=烈焰类方块（岩浆块占位） */
    private static final char[][] PATTERN = {
            {'X', 'J', 'L', 'L', 'J', 'X'},
            {'J', 'G', 'G', 'G', 'F', 'J'},
            {'L', 'G', 'L', 'L', 'F', 'L'},
            {'L', 'G', 'L', 'L', 'F', 'L'},
            {'J', 'G', 'F', 'F', 'F', 'J'},
            {'X', 'J', 'L', 'L', 'J', 'X'},
    };

    private static Block blockOf(char c) {
        return switch (c) {
            case 'X' -> ModBlocks.XIA_BLOCK.get();
            case 'J' -> ModBlocks.JADE_BLOCK.get();
            case 'L' -> ModBlocks.LAN_MAT.get();
            case 'G' -> Blocks.GLOWSTONE;
            case 'F' -> Blocks.MAGMA_BLOCK;
            default -> throw new IllegalArgumentException("unknown pattern symbol " + c);
        };
    }

    @SubscribeEvent
    public static void onMatClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos clicked = event.getPos();
        if (level.getBlockState(clicked).getBlock() != ModBlocks.LAN_MAT.get()) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty()) {
            return; // 必须空手起祭；非空手不拦截，允许正常放置/交互
        }
        if (!matchesAny(level, clicked)) {
            // 不属于任何合法 6×6 东君祭结构：不拦截，但给出提示避免玩家误以为没反应
            if (!level.isClientSide()) {
                event.getEntity().sendSystemMessage(Component.literal(
                        "此处兰席未构成东君祭坛（6×6 结构不符）。提示：萤石为「┌」形（第2行三格＋第2列三格），岩浆块为「┘」形（第5列四格＋第5行三格）。"));
            }
            return;
        }
        event.setCanceled(true);
        if (level.isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        long time = level.getDayTime() % 24000L;
        if (time < WINDOW_START || time >= WINDOW_END) {
            player.sendSystemMessage(Component.literal("非东君祭时辰（上午7时至上午9时），兰席寂然。"));
            return;
        }
        if (!consumeOfferings(player)) {
            player.sendSystemMessage(Component.literal("祭品不齐：需生牛肉、生羊肉、生猪肉各 16，桂酒 1（置于背包）。"));
            return;
        }
        performRitual((ServerLevel) level, (ServerPlayer) player);
    }

    /** 祭品：兰1=牛肉、兰2=羊肉、兰3=猪肉（各 16）、兰4=桂酒（1）。
     *  注意：Inventory.clearOrCountMatchingItems 的 Container 参数不可传 null
     *  （其实现会直接解引用，且语义是"移入容器"而非删除），故手动缩容。 */
    private static final int MEAT_OFFERING = 16;

    private static boolean consumeOfferings(Player player) {
        Item[] offerings = {Items.BEEF, Items.MUTTON, Items.PORKCHOP};
        for (Item item : offerings) {
            if (player.getInventory().countItem(item) < MEAT_OFFERING) {
                return false;
            }
        }
        if (player.getInventory().countItem(ModItems.GUI_JIU.get()) < 1) {
            return false;
        }
        for (Item item : offerings) {
            consumeSome(player, item, MEAT_OFFERING);
        }
        consumeSome(player, ModItems.GUI_JIU.get(), 1);
        return true;
    }

    private static void consumeSome(Player player, Item item, int count) {
        var inventory = player.getInventory();
        int left = count;
        for (ItemStack stack : inventory.items) {
            if (stack.is(item)) {
                int take = Math.min(stack.getCount(), left);
                stack.shrink(take);
                left -= take;
                if (left <= 0) {
                    return;
                }
            }
        }
        ItemStack off = inventory.offhand.get(0);
        if (off.is(item)) {
            off.shrink(Math.min(off.getCount(), left));
        }
    }

    private static void performRitual(ServerLevel level, ServerPlayer player) {
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        int count = holder.getData(ModAttachments.DONGJUN_COUNT) + 1;
        holder.setData(ModAttachments.DONGJUN_COUNT, count);

        // 抗火Ⅰ；生命恢复 +Ⅰ（上限Ⅳ）；力量 +Ⅰ（上限Ⅶ）；效果时长 24 游戏小时
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, EFFECT_TICKS, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, EFFECT_TICKS, Math.min(count, 4) - 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, EFFECT_TICKS, Math.min(count, 7) - 1));
        // TODO 声望 +4（待声望系统）

        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0f, 0.8f);
        player.sendSystemMessage(Component.literal("东君受祭，日光加身。（累计 " + count + " 次）"));

        if (count == 15) {
            ModTriggers.DONGJUN_15.get().trigger(player);
            player.sendSystemMessage(Component.literal("烈日熔金：你的攻击可使防火之敌燃起烈火。"));
        }
        if (count >= 18) {
            ThreadLocalRandom rand = ThreadLocalRandom.current();
            int got = holder.getData(ModAttachments.DONGJUN_GOT);
            if ((got & 1) == 0 && rand.nextFloat() < lidongChance) {
                dropPlaceholder(level, player, Items.NETHERITE_SWORD, "离东（占位）");
                holder.setData(ModAttachments.DONGJUN_GOT, got | 1); // 每人仅可得一次
            }
            if ((got & 2) == 0 && rand.nextFloat() < yanxingChance) {
                dropPlaceholder(level, player, Items.BOW, "湮星（占位）");
                holder.setData(ModAttachments.DONGJUN_GOT, got | 2); // 每人仅可得一次
            }
        }
    }

    private static void dropPlaceholder(ServerLevel level, ServerPlayer player, Item base, String name) {
        ItemStack stack = new ItemStack(base);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        Block.popResource(level, player.blockPosition().above(), stack);
    }

    /** 烈日熔金（累计 15 次后）：造成伤害时点燃目标；防火敌人（凋零骷髅等）
     *  额外受到穿透性火焰伤害（占位数值，待属性系统）。 */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity target = event.getEntity();
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        if (holder.getData(ModAttachments.DONGJUN_COUNT) < 15) {
            return;
        }
        target.igniteForSeconds(5);
        if (target.fireImmune() || target.isInvulnerableTo(target.damageSources().inFire())) {
            // 火系伤害源会被火抗完全格挡，这里用 generic 源穿透（占位实现）
            target.hurt(target.damageSources().generic(), fireBypassDamage);
        }
    }

    // ---------- 结构校验 ----------

    /** 以 clicked 为参照，穷举 36 个锚点 × 4 个旋转，任一匹配即合法 */
    private static boolean matchesAny(Level level, BlockPos clicked) {
        for (int rot = 0; rot < 4; rot++) {
            for (int ax = 0; ax < 6; ax++) {
                for (int az = 0; az < 6; az++) {
                    if (matches(level, clicked, ax, az, rot)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean matches(Level level, BlockPos clicked, int ax, int az, int rot) {
        for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 6; j++) {
                int[] rc = rotCell(i, j, rot);
                Block want = blockOf(PATTERN[rc[0]][rc[1]]);
                BlockPos pos = clicked.offset(i - ax, 0, j - az);
                if (level.getBlockState(pos).getBlock() != want) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 旋转映射：世界格 (i,j) 对应原图的哪个格子（顺时针 rot 次） */
    private static int[] rotCell(int i, int j, int rot) {
        return switch (rot) {
            case 1 -> new int[]{j, 5 - i};
            case 2 -> new int[]{5 - i, 5 - j};
            case 3 -> new int[]{5 - j, i};
            default -> new int[]{i, j};
        };
    }
}
