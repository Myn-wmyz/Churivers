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
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 山鬼祭（设计文档 5.3 章）。
 * - 山鬼供盘：挖铁矿石/铜矿石（含深板岩变种）时 0.5% 掉落。
 * - 右击供盘放入任意物品（供盘自身除外），1 秒后获得随机物品（不含神器、龙蛋）。
 * - 每累计祭祀 1000 次：50% 获得山屐（按玩家计数，持久化）。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class ShanguiAltarEvents {
    private ShanguiAltarEvents() {}

    /** 调试命令可调（/chuchuan shangui platedrop …） */
    public static float plateDropChance = 0.005f; // 0.5%
    private static final int GIFT_DELAY = 20;              // 1 秒
    private static final int MILESTONE = 1000;             // 每 1000 次判定山屐

    private record PendingGift(ServerLevel level, BlockPos pos, int ticksLeft, UUID playerId) {}

    private static final List<PendingGift> PENDING = new ArrayList<>();

    /** 供盘掉落来源：铁矿石/铜矿石及其深板岩变种 */
    private static boolean isOre(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE
                || b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE;
    }

    @SubscribeEvent
    public static void onOreBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof FakePlayer || event.getPlayer().isCreative()) {
            return;
        }
        if (!isOre(event.getState())) {
            return;
        }
        Level level = event.getPlayer().level();
        if (level.isClientSide()) {
            return;
        }
        if (level.getRandom().nextFloat() < plateDropChance) {
            Block.popResource((ServerLevel) level, event.getPos(), new ItemStack(ModItems.SHANGUI_PLATE_ITEM.get()));
        }
    }

    @SubscribeEvent
    public static void onPlateClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.getBlockState(event.getPos()).getBlock() != ModBlocks.SHANGUI_PLATE.get()) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.isEmpty() || held.is(ModItems.SHANGUI_PLATE_ITEM.get())) {
            return; // 空手或手持供盘：不拦截（供盘可正常放置）
        }
        event.setCanceled(true);
        if (level.isClientSide()) {
            return;
        }
        held.shrink(1);
        PENDING.add(new PendingGift((ServerLevel) level, event.getPos().immutable(), GIFT_DELAY,
                player.getUUID()));
        level.playSound(null, event.getPos(), SoundEvents.BAMBOO_SAPLING_PLACE, SoundSource.BLOCKS, 1.0f, 0.7f);
        player.sendSystemMessage(Component.literal("供品没入盘中，山鬼笑纳……"));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        for (int i = PENDING.size() - 1; i >= 0; i--) {
            PendingGift g = PENDING.get(i);
            if (g.ticksLeft() > 1) {
                PENDING.set(i, new PendingGift(g.level(), g.pos(), g.ticksLeft() - 1, g.playerId()));
                continue;
            }
            PENDING.remove(i);
            if (!g.level().hasChunkAt(g.pos())) {
                continue;
            }
            grantGift(g);
        }
    }

    private static void grantGift(PendingGift g) {
        ServerLevel level = g.level();
        RandomSource rand = level.getRandom();
        Block.popResource(level, g.pos().above(), new ItemStack(randomGift(rand)));
        level.playSound(null, g.pos(), SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.BLOCKS, 1.0f, 1.2f);
        // 按玩家累计；每满 1000 次 50% 得山屐
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(g.playerId());
        if (player == null) {
            return;
        }
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        int count = holder.getData(ModAttachments.SHANGUI_COUNT) + 1;
        holder.setData(ModAttachments.SHANGUI_COUNT, count);
        if (count % MILESTONE == 0 && rand.nextBoolean()) {
            Block.popResource(level, g.pos().above(), new ItemStack(ModItems.SHANGUI_SHOES.get()));
            player.sendSystemMessage(Component.literal("山鬼大悦，赐你山屐！（累计 " + count + " 次）"));
        }
    }

    /** 随机回礼池（不含神器、龙蛋）：偏杂物向，偶有小贵物 */
    private static Item randomGift(RandomSource rand) {
        Item[] pool = {
                Items.STICK, Items.COAL, Items.FEATHER, Items.BONE, Items.FLINT, Items.CLAY_BALL,
                Items.IRON_INGOT, Items.COPPER_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI, Items.QUARTZ,
                Items.BREAD, Items.COOKED_BEEF, Items.APPLE, Items.CARROT, Items.POTATO,
                Items.ARROW, Items.STRING, Items.GLASS_BOTTLE, Items.PAPER, Items.BOOK,
                Items.EMERALD, Items.GOLD_INGOT, Items.DIAMOND, Items.EXPERIENCE_BOTTLE,
                Items.NAME_TAG, Items.SADDLE, Items.MUSIC_DISC_13, Items.SLIME_BALL, Items.HONEY_BOTTLE
        };
        return pool[rand.nextInt(pool.length)];
    }
}
