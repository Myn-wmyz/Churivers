package com.chuchuan.registry;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 阶段 1 物品注册。
 * 数值来源：《楚川Mod设计文档》v0.3 第四、六章。
 */
public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    // ---------- 玉石体系（设计文档 4 章） ----------
    public static final DeferredItem<Item> JADE = ITEMS.registerSimpleItem("jade");
    public static final DeferredItem<Item> XIA = ITEMS.registerSimpleItem("xia");
    public static final DeferredItem<Item> JUE = ITEMS.registerSimpleItem("jue");
    public static final DeferredItem<Item> CUI_JADE = ITEMS.registerSimpleItem("cui_jade");
    public static final DeferredItem<Item> LIANG_JADE = ITEMS.registerSimpleItem("liang_jade");
    public static final DeferredItem<Item> ER = ITEMS.registerSimpleItem("er");
    /** 命玉：使用后最命 +5（死亡后重置）——使用逻辑在声望/数据阶段实现 */
    public static final DeferredItem<Item> MING_JADE = ITEMS.registerSimpleItem("ming_jade");
    /** 弦玉：使用后甲 +1（死亡后保留）——使用逻辑在声望/数据阶段实现 */
    public static final DeferredItem<Item> XIAN_JADE = ITEMS.registerSimpleItem("xian_jade");
    public static final DeferredItem<Item> YUYU_ALLOY_INGOT = ITEMS.registerSimpleItem("yuyu_alloy_ingot");

    // ---------- 方块物品（DeferredRegister.Blocks 不自动注册 BlockItem，必须手动补） ----------
    public static final DeferredItem<BlockItem> PU_ITEM = ITEMS.registerSimpleBlockItem("pu", ModBlocks.PU, new Item.Properties());
    public static final DeferredItem<BlockItem> GUNPOWDER_PILE_ITEM = ITEMS.registerSimpleBlockItem("gunpowder_pile", ModBlocks.GUNPOWDER_PILE, new Item.Properties());
    public static final DeferredItem<BlockItem> ORCHID_ITEM = ITEMS.registerSimpleBlockItem("orchid", ModBlocks.ORCHID, new Item.Properties());
    public static final DeferredItem<BlockItem> PEPPER_BUSH_ITEM = ITEMS.registerSimpleBlockItem("pepper_bush", ModBlocks.PEPPER_BUSH, new Item.Properties());
    /** 白芷：可直接食用的芳香植物（饱食1、饱和1；设计文档 4 章） */
    public static final DeferredItem<BlockItem> ANGELICA_ITEM = ITEMS.registerSimpleBlockItem("angelica", ModBlocks.ANGELICA,
            new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(1).saturationModifier(0.5f) // 饱食1 饱和1
                    .build()));
    public static final DeferredItem<BlockItem> XINYI_ITEM = ITEMS.registerSimpleBlockItem("xinyi", ModBlocks.XINYI, new Item.Properties());
    public static final DeferredItem<BlockItem> MULIAN_ITEM = ITEMS.registerSimpleBlockItem("mulian", ModBlocks.MULIAN, new Item.Properties());
    public static final DeferredItem<BlockItem> DURUO_ITEM = ITEMS.registerSimpleBlockItem("duruo", ModBlocks.DURUO, new Item.Properties());
    public static final DeferredItem<BlockItem> MIWU_ITEM = ITEMS.registerSimpleBlockItem("miwu", ModBlocks.MIWU, new Item.Properties());
    public static final DeferredItem<BlockItem> DI_ITEM = ITEMS.registerSimpleBlockItem("di", ModBlocks.DI, new Item.Properties());
    public static final DeferredItem<BlockItem> HUICAO_ITEM = ITEMS.registerSimpleBlockItem("huicao", ModBlocks.HUICAO, new Item.Properties());

    // ---------- 阶段2 方块物品 ----------
    public static final DeferredItem<BlockItem> GUI_WOOD_ITEM = ITEMS.registerSimpleBlockItem("gui_wood", ModBlocks.GUI_WOOD, new Item.Properties());
    public static final DeferredItem<BlockItem> GUI_PLANKS_ITEM = ITEMS.registerSimpleBlockItem("gui_planks", ModBlocks.GUI_PLANKS, new Item.Properties());
    public static final DeferredItem<BlockItem> HEBO_PLATE_ITEM = ITEMS.registerSimpleBlockItem("hebo_plate", ModBlocks.HEBO_PLATE, new Item.Properties());

    // ---------- 酿造饮品（设计文档 6.2 章；药水形态：不受饱食度限制，饮毕返还玻璃瓶） ----------
    /** 旨酒：抗性提升Ⅳ 60 分钟 + 反胃 15 秒 */
    public static final DeferredItem<Item> ZHI_JIU = drink("zhi_jiu",
            () -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 72000, 3),
            () -> new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
    /** 旨醋：抗性提升Ⅲ 6 分钟 + 饥饿 6 分钟 */
    public static final DeferredItem<Item> ZHI_CU = drink("zhi_cu",
            () -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 7200, 2),
            () -> new MobEffectInstance(MobEffects.HUNGER, 7200, 0));
    /** 花酒：夜视Ⅰ 60 分钟 + 反胃 15 秒 */
    public static final DeferredItem<Item> HUA_JIU = drink("hua_jiu",
            () -> new MobEffectInstance(MobEffects.NIGHT_VISION, 72000, 0),
            () -> new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
    /** 花醋：夜视Ⅲ 60 分钟 + 饥饿 */
    public static final DeferredItem<Item> HUA_CU = drink("hua_cu",
            () -> new MobEffectInstance(MobEffects.NIGHT_VISION, 72000, 2),
            () -> new MobEffectInstance(MobEffects.HUNGER, 72000, 0));
    /** 桂酒：急迫Ⅱ 60 分钟 + 反胃 180 秒 */
    public static final DeferredItem<Item> GUI_JIU = drink("gui_jiu",
            () -> new MobEffectInstance(MobEffects.DIG_SPEED, 72000, 1),
            () -> new MobEffectInstance(MobEffects.CONFUSION, 3600, 0));
    /** 桂醋：效率Ⅱ 60 分钟 + 饥饿 */
    public static final DeferredItem<Item> GUI_CU = drink("gui_cu",
            () -> new MobEffectInstance(MobEffects.DIG_SPEED, 72000, 1),
            () -> new MobEffectInstance(MobEffects.HUNGER, 72000, 0));
    /** 桂浆：效率Ⅲ 60 分钟 */
    public static final DeferredItem<Item> GUI_JIANG = drink("gui_jiang",
            () -> new MobEffectInstance(MobEffects.DIG_SPEED, 72000, 2));
    /** 花浆：夜视Ⅰ 60 分钟 */
    public static final DeferredItem<Item> HUA_JIANG = drink("hua_jiang",
            () -> new MobEffectInstance(MobEffects.NIGHT_VISION, 72000, 0));
    /** 椒浆：生命恢复Ⅴ 120 秒 + 反胃Ⅰ 150 秒 */
    public static final DeferredItem<Item> JIAO_JIANG = drink("jiao_jiang",
            () -> new MobEffectInstance(MobEffects.REGENERATION, 2400, 4),
            () -> new MobEffectInstance(MobEffects.CONFUSION, 3000, 0));

    /** 兰席：兰叶×3 编制（祭坛占位材料，设计文档 4/5 章；东君祭结构方块） */
    public static final DeferredItem<BlockItem> LAN_MAT = ITEMS.registerSimpleBlockItem("lan_mat", ModBlocks.LAN_MAT, new Item.Properties());

    /** 玉块 / 瑕块：东君祭结构材料（方块物品） */
    public static final DeferredItem<BlockItem> JADE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("jade_block", ModBlocks.JADE_BLOCK, new Item.Properties());
    public static final DeferredItem<BlockItem> XIA_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("xia_block", ModBlocks.XIA_BLOCK, new Item.Properties());

    /** 山鬼供盘（方块物品）与山屐（5.3 章：累计祭祀 1000 次后 50% 获得） */
    public static final DeferredItem<BlockItem> SHANGUI_PLATE_ITEM = ITEMS.registerSimpleBlockItem("shangui_plate", ModBlocks.SHANGUI_PLATE, new Item.Properties());
    public static final DeferredItem<Item> SHANGUI_SHOES = ITEMS.registerSimpleItem("shangui_shoes");

    /** 禅玉盘：司命祭祭坛方块物品（5.5 章） */
    public static final DeferredItem<BlockItem> CHAN_YU_PLATE_ITEM = ITEMS.registerSimpleBlockItem("chan_yu_plate", ModBlocks.CHAN_YU_PLATE, new Item.Properties());

    /** 上皇祭相关（5.6 章，均为占位物品；祭剑真身见设计文档 7.2） */
    public static final DeferredItem<Item> SHANGHUANG_SWORD = ITEMS.registerSimpleItem("shanghuang_sword");
    public static final DeferredItem<Item> SHANGHUANG_BI = ITEMS.registerSimpleItem("shanghuang_bi");
    public static final DeferredItem<Item> TAIYI_SWORD = ITEMS.registerSimpleItem("taiyi_sword");

    /** 国殇祭产物（5.4 章）：三魄、楚令、楚冠（均为占位物品） */
    public static final DeferredItem<Item> ZHONG_PO = ITEMS.registerSimpleItem("zhong_po");
    public static final DeferredItem<Item> YONG_PO = ITEMS.registerSimpleItem("yong_po");
    public static final DeferredItem<Item> ZHUANG_PO = ITEMS.registerSimpleItem("zhuang_po");
    public static final DeferredItem<Item> CHU_LING = ITEMS.registerSimpleItem("chu_ling");
    public static final DeferredItem<Item> CHU_GUAN = ITEMS.registerSimpleItem("chu_guan");

    // ---------- 植物产物 ----------
    public static final DeferredItem<Item> LAN_LEAF = ITEMS.registerSimpleItem("lan_leaf");
    public static final DeferredItem<Item> GUI_FLOWER = ITEMS.registerSimpleItem("gui_flower");
    public static final DeferredItem<Item> GUI_LEAF = ITEMS.registerSimpleItem("gui_leaf");
    public static final DeferredItem<Item> BAMBOO_LEAF = ITEMS.registerSimpleItem("bamboo_leaf");
    public static final DeferredItem<Item> PEPPER = ITEMS.register("pepper",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(1).saturationModifier(5.0f) // 饱食1 饱和10
                    .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 1000, 0), 1.0f) // 反胃 50s
                    .build())));
    public static final DeferredItem<Item> JIAO_NI = ITEMS.registerSimpleItem("jiao_ni");
    public static final DeferredItem<Item> GLUTINOUS_RICE = ITEMS.registerSimpleItem("glutinous_rice");
    public static final DeferredItem<Item> RICE_SEEDS = ITEMS.register("rice_seeds",
            () -> new BlockItem(ModBlocks.RICE_CROP.get(), new Item.Properties()));
    public static final DeferredItem<Item> GUI_SAPLING = ITEMS.registerSimpleItem("gui_sapling");

    // ---------- 酿造原料（饮品本体在阶段2 酿造系统实现） ----------
    public static final DeferredItem<Item> QU = ITEMS.registerSimpleItem("qu");
    public static final DeferredItem<Item> HUA_QU = ITEMS.registerSimpleItem("hua_qu");
    public static final DeferredItem<Item> GUI_QU = ITEMS.registerSimpleItem("gui_qu");

    // ---------- 粽子（设计文档 6.3 章） ----------
    public static final DeferredItem<Item> ZONGZI_RAW_RICE = ITEMS.register("zongzi_raw_rice",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(4).saturationModifier(0.25f).build()))); // 饱食4 饱和2
    public static final DeferredItem<Item> ZONGZI_COOKED_RICE = ITEMS.register("zongzi_cooked_rice",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(8).saturationModifier(0.25f).build()))); // 饱食8 饱和4
    public static final DeferredItem<Item> ZONGZI_RAW_MEAT = ITEMS.register("zongzi_raw_meat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(5).saturationModifier(0.2f).build()))); // 饱食5 饱和2
    public static final DeferredItem<Item> ZONGZI_COOKED_MEAT = ITEMS.register("zongzi_cooked_meat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(12).saturationModifier(0.4167f).build()))); // 饱食12 饱和10

    // ---------- 可食用粉末（设计文档 6.5 章） ----------
    public static final DeferredItem<Item> DRIPSTONE_POWDER = ITEMS.register("dripstone_powder",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(1).saturationModifier(0.1f)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 0), 1.0f) // 缓慢Ⅰ 30s
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1), 1.0f) // 抗性Ⅱ 30s
                    .build())));
    public static final DeferredItem<Item> SULFUR = ITEMS.register("sulfur",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(1).saturationModifier(0.1f)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1), 1.0f) // 速度Ⅱ 15s
                    .build())));
    public static final DeferredItem<Item> HANSHISAN = ITEMS.register("hanshisan",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(2).saturationModifier(0.5f)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3600, 1), 1.0f) // 速度Ⅱ 3min
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 3600, 1), 1.0f) // 急迫Ⅱ 3min
                    .effect(() -> new MobEffectInstance(MobEffects.SATURATION, 3600, 0), 1.0f) // 饱和 3min
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 3600, 0), 1.0f) // 抗性Ⅰ 3min
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 3600, 0), 1.0f) // 力量Ⅰ 3min
                    .effect(() -> new MobEffectInstance(MobEffects.WITHER, 6000, 2), 0.01f) // 1% 凋零Ⅲ 5min
                    .build())));

    // ---------- 配饰与乐器 ----------
    public static final DeferredItem<Item> PEIYU = ITEMS.registerSimpleItem("peiyu");
    public static final DeferredItem<Item> DONGXIAO = ITEMS.registerSimpleItem("dongxiao");

    /** 饮品注册辅助：药水形态（饮用动画、饱食度满也可用、饮毕返还玻璃瓶）。
     *  效果写入默认 POTION_CONTENTS 组件，tooltip 自动显示。 */
    private static DeferredItem<Item> drink(String name, Supplier<MobEffectInstance>... effects) {
        return ITEMS.register(name, () -> {
            List<MobEffectInstance> list = new java.util.ArrayList<>();
            for (Supplier<MobEffectInstance> effect : effects) {
                list.add(effect.get());
            }
            return new PotionItem(new Item.Properties().component(DataComponents.POTION_CONTENTS,
                    new PotionContents(Optional.empty(), Optional.empty(), list)));
        });
    }
}
