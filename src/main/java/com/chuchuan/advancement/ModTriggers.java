package com.chuchuan.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;
import java.util.function.Supplier;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 自定义成就触发器（设计文档 2 章）。
 * 每个需要代码判定的成就一个独立触发器，JSON 侧只挂空条件，触发时机由代码控制，
 * 避免共用一个触发器导致多个成就同时完成。
 */
public final class ModTriggers {
    private ModTriggers() {}

    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, MOD_ID);

    /** 关闭酿造台界面时三格均为醋 */
    public static final Supplier<SimpleChuTrigger> BREW_VINEGAR3 = TRIGGERS.register("brew_vinegar3", SimpleChuTrigger::new);
    /** 关闭酿造台界面时三格均为酒 */
    public static final Supplier<SimpleChuTrigger> BREW_WINE3 = TRIGGERS.register("brew_wine3", SimpleChuTrigger::new);
    /** 累计饮下 10 瓶醋 */
    public static final Supplier<SimpleChuTrigger> VINEGAR_10 = TRIGGERS.register("vinegar_10", SimpleChuTrigger::new);
    /** 完成一次河伯祭 */
    public static final Supplier<SimpleChuTrigger> HEBO_SACRIFICE = TRIGGERS.register("hebo_sacrifice", SimpleChuTrigger::new);
    /** 累计完成 15 次东君祭（成就【烈日熔金】） */
    public static final Supplier<SimpleChuTrigger> DONGJUN_15 = TRIGGERS.register("dongjun_15", SimpleChuTrigger::new);
    /** 累计完成 15 次国殇祭（成就【哀我国殇】） */
    public static final Supplier<SimpleChuTrigger> GUOSHANG_15 = TRIGGERS.register("guoshang_15", SimpleChuTrigger::new);
    /** 司命祭连续 4 次合口味（成就【大祭灵巫】）/ 连续 4 次不合（成就【大寄零巫】） */
    public static final Supplier<SimpleChuTrigger> SIMING_4_RIGHT = TRIGGERS.register("siming_4_right", SimpleChuTrigger::new);
    public static final Supplier<SimpleChuTrigger> SIMING_4_WRONG = TRIGGERS.register("siming_4_wrong", SimpleChuTrigger::new);

    /** 通用代码触发器：条件全部由代码判定 */
    public static final class SimpleChuTrigger extends SimpleCriterionTrigger<SimpleChuTrigger.Instance> {
        private static final MapCodec<Instance> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player)
        ).apply(i, Instance::new));

        @Override
        public Codec<Instance> codec() {
            return CODEC.codec();
        }

        public void trigger(ServerPlayer player) {
            this.trigger(player, instance -> true);
        }

        public record Instance(Optional<ContextAwarePredicate> player) implements SimpleInstance {
        }
    }
}
