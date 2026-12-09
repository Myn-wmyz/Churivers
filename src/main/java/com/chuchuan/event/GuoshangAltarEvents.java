package com.chuchuan.event;

import com.chuchuan.advancement.ModTriggers;
import com.chuchuan.attachment.ModAttachments;
import com.chuchuan.registry.ModBlocks;
import com.chuchuan.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.concurrent.ThreadLocalRandom;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 国殇祭（设计文档 5.4 章）。
 * 时辰：满月日（每 8 个游戏日一次，day % 8 == 0）下午 5 时 ~ 7 时（11000~13000 tick），主世界。
 * 祭坛：一直线四格 玉-兰-兰-玉（东西或南北向均可，顺序可逆）。
 * 空手右击四格中任意一格起祭（无祭品消耗）。
 * 每次：闪避率 +1%（上限 10%，占位实现为受伤概率归零）、力量 +Ⅱ（上限ⅩⅩ）、声望 +5（待声望系统），
 *       并随机获得忠魄 40% / 勇魄 50% / 壮魄 10%。
 * 累计 15 次得成就【哀我国殇】；累计 20 次后：每次 30% 得楚令、3% 得楚冠。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class GuoshangAltarEvents {
    private GuoshangAltarEvents() {}

    private static final long WINDOW_START = 11000;      // 下午 5 时
    private static final long WINDOW_END = 13000;        // 下午 7 时
    public static final int EFFECT_TICKS = 1_728_000;    // 24 游戏小时

    /** 调试命令预留：楚令/楚冠概率 */
    public static float chulingChance = 0.30f;
    public static float chuguanChance = 0.03f;

    @SubscribeEvent
    public static void onBlockClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos clicked = event.getPos();
        Block block = level.getBlockState(clicked).getBlock();
        if (block != ModBlocks.JADE_BLOCK.get() && block != ModBlocks.LAN_MAT.get()) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty()) {
            return;
        }
        if (!isAltarLine(level, clicked)) {
            return;
        }
        event.setCanceled(true);
        if (level.isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        if (level.dimension() != Level.OVERWORLD) {
            player.sendSystemMessage(Component.literal("国殇祭只应在主世界的满月日举行。"));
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
            player.sendSystemMessage(Component.literal("非国殇祭时辰（满月日下午5时至7时）。"));
            return;
        }
        ServerPlayer serverPlayer = (ServerPlayer) player;
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = serverPlayer;
        if (holder.getData(ModAttachments.GUOSHANG_DAY) == (int) (day % Integer.MAX_VALUE)) {
            player.sendSystemMessage(Component.literal("今宵已祭，英灵安息，待下个满月再会。"));
            return;
        }
        holder.setData(ModAttachments.GUOSHANG_DAY, (int) (day % Integer.MAX_VALUE));
        performRitual((ServerLevel) level, serverPlayer);
    }

    /** 校验：clicked 是否处于一条 玉-兰-兰-玉 直线上（X/Z 轴，两个方向） */
    private static boolean isAltarLine(Level level, BlockPos clicked) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            for (int sign : new int[]{1, -1}) {
                for (int k = 0; k < 4; k++) {
                    BlockPos start = clicked.relative(axis, -sign * k);
                    if (lineMatches(level, start, axis, sign)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean lineMatches(Level level, BlockPos start, Direction.Axis axis, int sign) {
        Block[] want = {ModBlocks.JADE_BLOCK.get(), ModBlocks.LAN_MAT.get(), ModBlocks.LAN_MAT.get(), ModBlocks.JADE_BLOCK.get()};
        for (int i = 0; i < 4; i++) {
            if (level.getBlockState(start.relative(axis, sign * i)).getBlock() != want[i]) {
                return false;
            }
        }
        return true;
    }

    private static void performRitual(ServerLevel level, ServerPlayer player) {
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        int count = holder.getData(ModAttachments.GUOSHANG_COUNT) + 1;
        holder.setData(ModAttachments.GUOSHANG_COUNT, count);

        // 力量 +Ⅱ/次（上限ⅩⅩ）；闪避率由 onPlayerHurt 按 count 结算（+1%/次，上限 10%）
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, EFFECT_TICKS, Math.min(count * 2, 20) - 1));
        // TODO 声望 +5（待声望系统）

        ThreadLocalRandom rand = ThreadLocalRandom.current();
        float soulRoll = rand.nextFloat();
        ItemStack soul = new ItemStack(soulRoll < 0.40f ? ModItems.ZHONG_PO.get()
                : soulRoll < 0.90f ? ModItems.YONG_PO.get() : ModItems.ZHUANG_PO.get());
        Block.popResource(level, player.blockPosition().above(), soul);

        if (count == 15) {
            ModTriggers.GUOSHANG_15.get().trigger(player);
        }
        if (count >= 20) {
            if (rand.nextFloat() < chulingChance) {
                Block.popResource(level, player.blockPosition().above(), new ItemStack(ModItems.CHU_LING.get()));
            }
            if (rand.nextFloat() < chuguanChance) {
                Block.popResource(level, player.blockPosition().above(), new ItemStack(ModItems.CHU_GUAN.get()));
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 1.0f, 0.9f);
        int lv = Math.min(count * 2, 20);
        player.sendSystemMessage(Component.literal("国殇英灵受祭。（累计 " + count + " 次，闪避 " + Math.min(count, 10)
                + "%，力量" + roman(lv) + "）"));
    }

    /** 罗马数字（Ⅰ~ⅩⅩ），用于消息中显示等级——原版效果图标在 Ⅹ 级以上不渲染等级数字 */
    public static String roman(int n) {
        String[] units = {"", "Ⅰ", "Ⅱ", "Ⅲ", "Ⅳ", "Ⅴ", "Ⅵ", "Ⅶ", "Ⅷ", "Ⅸ"};
        String[] tens = {"", "Ⅹ", "ⅩⅩ", "ⅩⅩⅩ", "ⅩL", "L"};
        if (n <= 0) return "0";
        if (n < 10) return units[n];
        if (n < 60) return tens[n / 10] + units[n % 10];
        return String.valueOf(n);
    }

    /** 闪避（占位实现）：受击前按 1%/次（上限 10%）概率将伤害归零 */
    @SubscribeEvent
    public static void onPlayerHurt(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        int count = holder.getData(ModAttachments.GUOSHANG_COUNT);
        if (count <= 0) {
            return;
        }
        float chance = Math.min(count, 10) / 100f;
        if (ThreadLocalRandom.current().nextFloat() < chance) {
            event.setNewDamage(0);
        }
    }
}
