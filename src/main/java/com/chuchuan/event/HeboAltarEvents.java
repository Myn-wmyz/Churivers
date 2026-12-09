package com.chuchuan.event;

import com.chuchuan.advancement.ModTriggers;
import com.chuchuan.attachment.ModAttachments;
import com.chuchuan.registry.ModBlocks;
import com.chuchuan.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 河伯祭（设计文档 5.1 章）。
 * 时辰：上午 11 时 ~ 下午 1 时（游戏内 5000~7000 tick，6:00 = 0 tick）。
 * 手持矿物块右击河伯供盘 → 供品沉入 → 5 秒后按矿种发放奖励。
 * 每日每种矿物块最多祭祀 3 次（按玩家记录，跨存档持久化）。
 * TODO（后续阶段）：声望 +3 待声望系统实装；龙蛋全存档唯一待全局数据实装。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class HeboAltarEvents {
    private HeboAltarEvents() {}

    private static final long WINDOW_START = 5000; // 上午 11 时
    private static final long WINDOW_END = 7000;   // 下午 1 时
    private static final int RITUAL_TICKS = 100;   // 5 秒

    private enum Mineral { EMERALD, DIAMOND, GOLD, LAPIS, IRON, COPPER, REDSTONE, NETHERITE }

    private record Sacrifice(ServerLevel level, BlockPos pos, int ticksLeft, Mineral mineral) {}

    private static final List<Sacrifice> PENDING = new ArrayList<>();

    private static Mineral mineralOf(ItemStack stack) {
        if (stack.is(Items.EMERALD_BLOCK)) return Mineral.EMERALD;
        if (stack.is(Items.DIAMOND_BLOCK)) return Mineral.DIAMOND;
        if (stack.is(Items.GOLD_BLOCK)) return Mineral.GOLD;
        if (stack.is(Items.LAPIS_BLOCK)) return Mineral.LAPIS;
        if (stack.is(Items.IRON_BLOCK)) return Mineral.IRON;
        if (stack.is(Items.COPPER_BLOCK)) return Mineral.COPPER;
        if (stack.is(Items.REDSTONE_BLOCK)) return Mineral.REDSTONE;
        if (stack.is(Items.NETHERITE_BLOCK)) return Mineral.NETHERITE;
        return null;
    }

    @SubscribeEvent
    public static void onPlateClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.getBlockState(event.getPos()).getBlock() != ModBlocks.HEBO_PLATE.get()) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        Mineral mineral = mineralOf(held);
        if (mineral == null) {
            return; // 手持非矿物块：不拦截，允许其他交互
        }
        event.setCanceled(true);
        if (level.isClientSide()) {
            return;
        }
        long time = level.getDayTime() % 24000L;
        if (time < WINDOW_START || time >= WINDOW_END) {
            player.sendSystemMessage(Component.literal("非河伯祭时辰（上午11时至下午1时），供盘沉寂。"));
            return;
        }
        ServerPlayer serverPlayer = (ServerPlayer) player;
        // 每日限祭：每种矿物块当日最多 3 次（Entity 实现 IAttachmentHolder 是 NeoForge 运行时补丁，需显式转型）
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = serverPlayer;
        long day = level.getDayTime() / 24000L;
        List<Integer> daily = new ArrayList<>(holder.getData(ModAttachments.HEBO_DAILY));
        if (daily.get(0) != (int) (day % Integer.MAX_VALUE)) {
            Collections.fill(daily, 0);
            daily.set(0, (int) (day % Integer.MAX_VALUE));
        }
        int slot = mineral.ordinal() + 1;
        if (daily.get(slot) >= 3) {
            player.sendSystemMessage(Component.literal("河伯今日已饱，此种供品明日再献。"));
            return;
        }
        daily.set(slot, daily.get(slot) + 1);
        holder.setData(ModAttachments.HEBO_DAILY, daily);
        held.shrink(1);
        PENDING.add(new Sacrifice((ServerLevel) level, event.getPos().immutable(), RITUAL_TICKS, mineral));
        level.playSound(null, event.getPos(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 1.0f, 0.6f);
        player.sendSystemMessage(Component.literal("供品沉入盘底，河伯即将应祭……"));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        for (int i = PENDING.size() - 1; i >= 0; i--) {
            Sacrifice s = PENDING.get(i);
            if (s.ticksLeft() > 1) {
                PENDING.set(i, new Sacrifice(s.level(), s.pos(), s.ticksLeft() - 1, s.mineral()));
                continue;
            }
            PENDING.remove(i);
            if (!s.level().hasChunkAt(s.pos())) {
                continue; // 区块卸载：放弃本次祭祀（占位策略）
            }
            grantRewards(s);
        }
    }

    private static void grantRewards(Sacrifice s) {
        ServerLevel level = s.level();
        BlockPos dropPos = s.pos().above();
        RandomSource rand = level.getRandom();
        List<ItemStack> drops = new ArrayList<>();
        switch (s.mineral()) {
            case EMERALD -> drops.add(randomPotion(rand));                       // 随机 Ⅲ~Ⅴ 级药水
            case DIAMOND -> drops.add(rand.nextBoolean()
                    ? enchantedBook8(level, rand)
                    : new ItemStack(Items.TOTEM_OF_UNDYING));                    // Ⅷ 级附魔书 / 不死图腾
            case GOLD -> {                                                        // 随机一组食物
                int n = 1 + rand.nextInt(3);
                for (int k = 0; k < n; k++) drops.add(new ItemStack(randomFood(rand)));
            }
            case LAPIS -> {                                                       // 随机 5 个普通稀有度物品
                for (int k = 0; k < 5; k++) drops.add(new ItemStack(randomCommon(rand)));
            }
            case REDSTONE -> drops.add(new ItemStack(randomCommon(rand)));       // 随机 1 个普通稀有度物品
            case IRON -> drops.add(randomGear(rand));                             // 随机装备（10% 玉狱品质占位）
            case COPPER -> drops.add(new ItemStack(Items.COPPER_INGOT, 2 + rand.nextInt(4))); // 文档未列铜奖，占位回礼
            case NETHERITE -> drops.addAll(netheriteRewards(rand));               // 玉狱系列/信标/龙首×5/模板×16/良玉×5/经验瓶×128/龙蛋(5%)
        }
        for (ItemStack drop : drops) {
            Block.popResource(level, dropPos, drop);
        }
        level.playSound(null, s.pos(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 1.0f, 1.0f);
        // 成就【河伯之佑】：奖励发放时在场的玩家
        AABB area = new AABB(s.pos()).inflate(8.0);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, area)) {
            ModTriggers.HEBO_SACRIFICE.get().trigger(p);
        }
    }

    /** 绿宝石块：随机 Ⅲ~Ⅴ 级药水（占位：随机一种常用效果，时长 3~8 分钟） */
    private static ItemStack randomPotion(RandomSource rand) {
        Holder<MobEffect>[] pool = new Holder[]{MobEffects.MOVEMENT_SPEED, MobEffects.DIG_SPEED, MobEffects.DAMAGE_BOOST,
                MobEffects.REGENERATION, MobEffects.JUMP, MobEffects.DAMAGE_RESISTANCE};
        MobEffectInstance effect = new MobEffectInstance(pool[rand.nextInt(pool.length)],
                (3 + rand.nextInt(6)) * 1200, 2 + rand.nextInt(3)); // Ⅲ~Ⅴ 级
        ItemStack potion = new ItemStack(Items.POTION);
        potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.empty(), List.of(effect)));
        return potion;
    }

    /** 钻石块：Ⅷ 级附魔书（随机附魔） */
    private static ItemStack enchantedBook8(ServerLevel level, RandomSource rand) {
        String[] ids = {"sharpness", "protection", "efficiency", "power", "smite", "bane_of_arthropods", "knockback", "looting"};
        ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT,
                ResourceLocation.withDefaultNamespace(ids[rand.nextInt(ids.length)]));
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.set(registry.getOrThrow(key), 8);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, enchantments.toImmutable());
        return book;
    }

    private static Item randomFood(RandomSource rand) {
        Item[] pool = {Items.APPLE, Items.BREAD, Items.COOKED_BEEF, Items.COOKED_PORKCHOP,
                Items.COOKED_CHICKEN, Items.COOKED_MUTTON, Items.CARROT, Items.MELON_SLICE};
        return pool[rand.nextInt(pool.length)];
    }

    private static Item randomCommon(RandomSource rand) {
        Item[] pool = {Items.STICK, Items.COAL, Items.TORCH, Items.GLASS_BOTTLE, Items.PAPER,
                Items.FEATHER, Items.BONE, Items.FLINT, Items.CLAY_BALL, Items.EGG, Items.WHEAT};
        return pool[rand.nextInt(pool.length)];
    }

    /** 铁块：随机装备/工具/武器；10% 为玉狱品质占位（命名下界合金装） */
    private static ItemStack randomGear(RandomSource rand) {
        Item[] pool = {Items.IRON_SWORD, Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_HELMET,
                Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.BOW, Items.CROSSBOW, Items.SHIELD,
                Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE};
        if (rand.nextFloat() < 0.10f) {
            ItemStack yuyu = new ItemStack(Items.NETHERITE_SWORD);
            yuyu.set(DataComponents.CUSTOM_NAME, Component.literal("玉狱之剑（占位）"));
            return yuyu;
        }
        return new ItemStack(pool[rand.nextInt(pool.length)]);
    }

    /** 下界合金块：玉狱系列/信标/龙首×5/锻造模板×16/良玉×5/经验瓶×128/龙蛋(5%) */
    private static List<ItemStack> netheriteRewards(RandomSource rand) {
        float roll = rand.nextFloat();
        List<ItemStack> out = new ArrayList<>();
        if (roll < 0.05f) {
            out.add(new ItemStack(Items.DRAGON_EGG)); // TODO 全存档唯一（需全局存档数据）
        } else if (roll < 0.20f) {
            out.add(new ItemStack(Items.BEACON));
        } else if (roll < 0.35f) {
            out.add(new ItemStack(Items.DRAGON_HEAD, 5));
        } else if (roll < 0.50f) {
            out.add(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 16));
        } else if (roll < 0.65f) {
            out.add(new ItemStack(ModItems.LIANG_JADE.get(), 5));
        } else if (roll < 0.80f) {
            out.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 128));
        } else {
            out.add(new ItemStack(Items.NETHERITE_CHESTPLATE)); // 玉狱系列占位：下界合金胸甲
        }
        return out;
    }
}
