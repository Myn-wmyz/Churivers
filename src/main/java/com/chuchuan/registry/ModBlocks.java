package com.chuchuan.registry;

import com.chuchuan.block.RiceCropBlock;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 阶段 1 方块注册：可刷璞、火药堆、植物与糯米作物。
 */
public final class ModBlocks {
    private ModBlocks() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);

    /** 璞：对其使用刷子，5% 获得玉（设计文档 4 章） */
    public static final DeferredBlock<Block> PU = BLOCKS.registerSimpleBlock("pu",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).sound(SoundType.STONE));

    /** 火药堆：对其使用刷子，获得硫磺×3（设计文档 6.5 章） */
    public static final DeferredBlock<Block> GUNPOWDER_PILE = BLOCKS.registerSimpleBlock("gunpowder_pile",
            BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).sound(SoundType.SAND));

    // ---------- 植物（设计文档 4 章；破坏掉落的产物见 data/chuchuan/loot_table） ----------
    public static final DeferredBlock<FlowerBlock> ORCHID = BLOCKS.registerBlock("orchid",
            props -> new FlowerBlock(MobEffects.SATURATION, 6.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerBlock> PEPPER_BUSH = BLOCKS.registerBlock("pepper_bush",
            props -> new FlowerBlock(MobEffects.CONFUSION, 8.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerBlock> ANGELICA = BLOCKS.registerBlock("angelica",
            props -> new FlowerBlock(MobEffects.REGENERATION, 4.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerBlock> XINYI = BLOCKS.registerBlock("xinyi",
            props -> new FlowerBlock(MobEffects.HEAL, 1.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerBlock> MULIAN = BLOCKS.registerBlock("mulian",
            props -> new FlowerBlock(MobEffects.DAMAGE_BOOST, 6.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerBlock> DURUO = BLOCKS.registerBlock("duruo",
            props -> new FlowerBlock(MobEffects.MOVEMENT_SPEED, 6.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerBlock> MIWU = BLOCKS.registerBlock("miwu",
            props -> new FlowerBlock(MobEffects.NIGHT_VISION, 6.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerBlock> DI = BLOCKS.registerBlock("di",
            props -> new FlowerBlock(MobEffects.JUMP, 6.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerBlock> HUICAO = BLOCKS.registerBlock("huicao",
            props -> new FlowerBlock(MobEffects.WATER_BREATHING, 6.0f, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));

    /** 桂木 / 桂木板：桂树系列占位方块（桂树本体后续阶段实装）
     *  注意：不可用 ofFullCopy(OAK_LOG)——原木的偏移函数读取 AXIS 属性，
     *  普通 Block 没有该属性，构造 BlockState 时直接崩溃（2026-12-09 已踩坑）。 */
    public static final DeferredBlock<Block> GUI_WOOD = BLOCKS.registerSimpleBlock("gui_wood",
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<Block> GUI_PLANKS = BLOCKS.registerSimpleBlock("gui_planks",
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS));

    /** 河伯供盘：河伯祭祭坛（设计文档 5.1 章，交互逻辑见 HeboAltarEvents） */
    public static final DeferredBlock<Block> HEBO_PLATE = BLOCKS.registerSimpleBlock("hebo_plate",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_QUARTZ_BLOCK));

    // ---------- 东君祭结构材料（设计文档 5.2 章，占位材质；玉石方块后续统一实装） ----------
    /** 玉块 */
    public static final DeferredBlock<Block> JADE_BLOCK = BLOCKS.registerSimpleBlock("jade_block",
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.STONE));
    /** 瑕块 */
    public static final DeferredBlock<Block> XIA_BLOCK = BLOCKS.registerSimpleBlock("xia_block",
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.STONE));
    /** 兰席：阶段2原为纯物品，东君祭 6×6 结构需要可放置，转为方块 */
    public static final DeferredBlock<Block> LAN_MAT = BLOCKS.registerSimpleBlock("lan_mat",
            BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_WOOL));

    /** 山鬼供盘：挖铁矿石/铜矿石 0.5% 掉落（设计文档 5.3 章，交互见 ShanguiAltarEvents） */
    public static final DeferredBlock<Block> SHANGUI_PLATE = BLOCKS.registerSimpleBlock("shangui_plate",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS));

    /** 禅玉盘：司命祭祭坛（设计文档 5.5 章；玉×4+竹板×2+钻石×1+兰×1+金锭×1 合成） */
    public static final DeferredBlock<Block> CHAN_YU_PLATE = BLOCKS.registerSimpleBlock("chan_yu_plate",
            BlockBehaviour.Properties.ofFullCopy(Blocks.SMOOTH_STONE));

    /** 糯米作物：7 游戏日成熟，骨粉可催熟（4 个阶段），掉落见战利品表 */
    public static final DeferredBlock<RiceCropBlock> RICE_CROP = BLOCKS.registerBlock("rice_crop",
            RiceCropBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT));
}
