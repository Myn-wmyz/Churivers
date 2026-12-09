package com.chuchuan.event;

import com.chuchuan.advancement.ModTriggers;
import com.chuchuan.attachment.ModAttachments;
import com.chuchuan.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 饮用事件（设计文档 6.1 章成就）：
 * - 累计饮下 10 瓶醋 →【酿醋坛坛香】
 * 桂酒/椒浆的成就走原版 consume_item 触发器（见 data/chuchuan/advancement）。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class DrinkEvents {
    private DrinkEvents() {}

    @SubscribeEvent
    public static void onDrinkFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // Entity 对 IAttachmentHolder 的实现是 NeoForge 运行时补丁，编译期需显式转型
        net.neoforged.neoforge.attachment.IAttachmentHolder holder = player;
        ItemStack stack = event.getItem();
        boolean isVinegar = stack.is(ModItems.ZHI_CU.get())
                || stack.is(ModItems.HUA_CU.get())
                || stack.is(ModItems.GUI_CU.get());
        if (!isVinegar) {
            return;
        }
        int count = holder.getData(ModAttachments.VINEGAR_COUNT) + 1;
        holder.setData(ModAttachments.VINEGAR_COUNT, count);
        if (count == 10) {
            ModTriggers.VINEGAR_10.get().trigger(player);
        }
    }
}
