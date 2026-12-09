package com.chuchuan.event;

import com.chuchuan.attachment.ModAttachments;
import com.chuchuan.registry.ModBlocks;
import com.chuchuan.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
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
 * 上皇祭（设计文档 5.6 章）。
 * 时辰：满月日（每 8 个游戏日一次，day % 8 == 0）上午 11 时 ~ 13 时（5000~7000 tick），主世界。
 * 结构（简化版）：平地 3×3 一层——
 *     玉块 玉块 玉块
 *     兰席 兰席 兰席
 *     玉块 玉块 玉块
 * 空手右击中心（第二行中格）兰席起祭。
 * 祭品：椒浆×1 + 旨酒×1 + 生牛肉×1 + 生羊肉×1；上皇祭剑须在背包中（不消耗，真身附魔提升待实装）。
 * 每次：50 级经验、名望 +10（待名望系统）、祭剑附魔 +1（待实装，当前消息占位）。
 * 累计 10 次后：每次 1% 上皇璧、1% 太一之剑。
 * 每满月日限一次（防刷设计，文档未写）。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class ShanghuangAltarEvents {
    private ShanghuangAltarEvents() {}

    private static final long WINDOW_START = 5000;   // 上午 11 时
    private static final long WINDOW_END = 7000;     // 下午 1 时

    /** 调试命令预留：上皇璧/太一之剑概率 */
    public static float shanghuangBiChance = 0.01f;
    public static float taiyiSwordChance = 0.01f;

    @SubscribeEvent
    public static void onBlockClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos clicked = event.getPos();
        if (level.getBlockState(clicked).getBlock() != ModBlocks.LAN_MAT.get()) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty()) {
            return;
        }
        if (!isAltar3x3(level, clicked)) {
            return;
        }
        event.setCanceled(true);
        if (level.isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        if (level.dimension() != Level.OVERWORLD) {
            player.sendSystemMessage(Component.literal("上皇祭只应在主世界的满月日举行。"));
            return;
        }
        long dayTime = level.getDayTime();
        long day = dayTime / 24000L;
        if (day % 8 != 0) {
            player.sendSystemMessage(Component.literal("今非满月（每 8 个游戏日一轮，可用 /time add 24000 逐日调试）。"));
            return;
        }
        long time = dayTime % 24000L;
        if (time < WINDOW_START || time >= WINDOW_END) {
            player.sendSystemMessage(Component.literal("非上皇祭时辰（满月日上午11时至13时）。"));
            return;
        }
        ServerPlayer serverPlayer = (ServerPlayer) player;
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = serverPlayer;
        if (holder.getData(ModAttachments.SHANGHUANG_DAY) == (int) (day % Integer.MAX_VALUE)) {
            player.sendSystemMessage(Component.literal("今日已奉上皇之祭，待下个满月再会。"));
            return;
        }
        // 祭品与祭剑校验
        if (!serverPlayer.getInventory().contains(ModItems.SHANGHUANG_SWORD.get().getDefaultInstance())
                || !serverPlayer.getInventory().contains(ModItems.JIAO_JIANG.get().getDefaultInstance())
                || !serverPlayer.getInventory().contains(ModItems.ZHI_JIU.get().getDefaultInstance())
                || !serverPlayer.getInventory().contains(new ItemStack(Items.BEEF))
                || !serverPlayer.getInventory().contains(new ItemStack(Items.MUTTON))) {
            player.sendSystemMessage(Component.literal("祭品未备齐：需上皇祭剑（置于背包）、椒浆×1、旨酒×1、生牛肉×1、生羊肉×1。"));
            return;
        }
        consumeOne(serverPlayer, ModItems.JIAO_JIANG.get());
        consumeOne(serverPlayer, ModItems.ZHI_JIU.get());
        consumeOne(serverPlayer, Items.BEEF);
        consumeOne(serverPlayer, Items.MUTTON);

        holder.setData(ModAttachments.SHANGHUANG_DAY, (int) (day % Integer.MAX_VALUE));
        performRitual((ServerLevel) level, serverPlayer);
    }

    /** 校验：clicked 是否为 3×3 单层祭坛中心格（玉-玉-玉 / 兰-兰-兰 / 玉-玉-玉）的第二行中格 */
    private static boolean isAltar3x3(Level level, BlockPos clicked) {
        // clicked 即中心兰席（第二行中格）；行沿 Z 轴、列沿 X 轴扫描（3×3 平地一层）
        BlockPos center = clicked;
        Block[][] want = {
                {ModBlocks.JADE_BLOCK.get(), ModBlocks.JADE_BLOCK.get(), ModBlocks.JADE_BLOCK.get()},
                {ModBlocks.LAN_MAT.get(), ModBlocks.LAN_MAT.get(), ModBlocks.LAN_MAT.get()},
                {ModBlocks.JADE_BLOCK.get(), ModBlocks.JADE_BLOCK.get(), ModBlocks.JADE_BLOCK.get()},
        };
        // 行沿 Z 轴、列沿 X 轴扫描（3×3 平地一层）
        for (int r = -1; r <= 1; r++) {
            for (int c = -1; c <= 1; c++) {
                Block b = level.getBlockState(center.offset(c, 0, r)).getBlock();
                if (b != want[r + 1][c + 1]) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 从主物品栏与副手各扣一件 */
    private static void consumeOne(ServerPlayer player, Item item) {
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack s = inv.items.get(i);
            if (s.is(item)) {
                s.shrink(1);
                return;
            }
        }
        ItemStack off = inv.offhand.get(0);
        if (off.is(item)) {
            off.shrink(1);
        }
    }

    private static void performRitual(ServerLevel level, ServerPlayer player) {
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        int count = holder.getData(ModAttachments.SHANGHUANG_COUNT) + 1;
        holder.setData(ModAttachments.SHANGHUANG_COUNT, count);

        player.giveExperienceLevels(50);
        // TODO 名望 +10（待名望系统）
        // TODO 上皇祭剑附魔 +1（待实装，当前消息占位）

        ThreadLocalRandom rand = ThreadLocalRandom.current();
        if (count >= 10) {
            if (rand.nextFloat() < shanghuangBiChance) {
                Block.popResource(level, player.blockPosition().above(), new ItemStack(ModItems.SHANGHUANG_BI.get()));
            }
            if (rand.nextFloat() < taiyiSwordChance) {
                Block.popResource(level, player.blockPosition().above(), new ItemStack(ModItems.TAIYI_SWORD.get()));
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 1.0f, 1.1f);
        player.sendSystemMessage(Component.literal("上皇受祭，赐福加身。（累计 " + count + " 次，经验 +50 级；祭剑附魔提升待实装）"));
    }
}
