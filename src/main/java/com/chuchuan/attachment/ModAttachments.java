package com.chuchuan.attachment;

import com.mojang.serialization.Codec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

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
}
