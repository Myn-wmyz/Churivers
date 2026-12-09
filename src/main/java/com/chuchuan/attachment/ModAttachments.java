package com.chuchuan.attachment;

import com.mojang.serialization.Codec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 按玩家持久化的数据附件（设计文档 11 章：累积型成就计数等）。
 */
public final class ModAttachments {
    private ModAttachments() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);

    /** 饮醋计数（成就【酿醋坛坛香】：累计 10 瓶） */
    public static final Supplier<AttachmentType<Integer>> VINEGAR_COUNT = ATTACHMENTS.register("vinegar_count",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /** 河伯祭每日计数：[0]=记录的游戏日，[1..8]=八种矿物块当日的已祭次数（每日每矿种上限 3 次） */
    public static final Supplier<AttachmentType<List<Integer>>> HEBO_DAILY = ATTACHMENTS.register("hebo_daily",
            () -> AttachmentType.builder(() -> (List<Integer>) new ArrayList<>(Collections.nCopies(9, 0)))
                    .serialize(Codec.INT.listOf()).build());

    /** 东君祭累计次数（烈日熔金需 15 次；18 次后触发离东/湮星抽奖） */
    public static final Supplier<AttachmentType<Integer>> DONGJUN_COUNT = ATTACHMENTS.register("dongjun_count",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /** 东君祭已获得神器位掩码：1=离东、2=湮星（每人各限一次） */
    public static final Supplier<AttachmentType<Integer>> DONGJUN_GOT = ATTACHMENTS.register("dongjun_got",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /** 山鬼祭累计次数（每满 1000 次触发山屐判定） */
    public static final Supplier<AttachmentType<Integer>> SHANGUI_COUNT = ATTACHMENTS.register("shangui_count",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /** 国殇祭累计次数（闪避 +1%/次上限 10%；力量 +Ⅱ/次上限ⅩⅩ；15 次成就、20 次后抽奖） */
    public static final Supplier<AttachmentType<Integer>> GUOSHANG_COUNT = ATTACHMENTS.register("guoshang_count",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /** 国殇祭上次祭祀的满月日序号（每个满月日限祭一次） */
    public static final Supplier<AttachmentType<Integer>> GUOSHANG_DAY = ATTACHMENTS.register("guoshang_day",
            () -> AttachmentType.builder(() -> -1).serialize(Codec.INT).build());

    /** 司命祭连对/连错计数（正=连对，负=连错；±4 各得一个成就） */
    public static final Supplier<AttachmentType<Integer>> SIMING_STREAK = ATTACHMENTS.register("siming_streak",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /** 上皇祭累计次数（10 次后开启上皇璧/太一之剑抽奖）与上次祭祀的满月日（每满月日限一次） */
    public static final Supplier<AttachmentType<Integer>> SHANGHUANG_COUNT = ATTACHMENTS.register("shanghuang_count",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());
    public static final Supplier<AttachmentType<Integer>> SHANGHUANG_DAY = ATTACHMENTS.register("shanghuang_day",
            () -> AttachmentType.builder(() -> -1).serialize(Codec.INT).build());
}
