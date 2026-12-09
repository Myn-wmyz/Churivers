package com.chuchuan.event;

import com.chuchuan.advancement.ModTriggers;
import com.chuchuan.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 酿造成就检定（设计文档 6.1 章）：
 * - 一次酿出三瓶醋 →【酿酒坛坛好酿醋】
 * - 一次三瓶酒 →【酿酒坛坛好】
 * 实现为关闭酿造台界面时检查三个瓶位（酿造结果直接落在瓶位上）。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class BrewStandEvents {
    private BrewStandEvents() {}

    @SubscribeEvent
    public static void onBrewingStandClose(PlayerContainerEvent.Close event) {
        if (!(event.getContainer() instanceof BrewingStandMenu menu)) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int vinegar = 0;
        int wine = 0;
        for (int i = 0; i < 3; i++) {
            ItemStack s = menu.slots.get(i).getItem();
            if (s.is(ModItems.ZHI_CU.get()) || s.is(ModItems.HUA_CU.get()) || s.is(ModItems.GUI_CU.get())) {
                vinegar++;
            }
            if (s.is(ModItems.ZHI_JIU.get()) || s.is(ModItems.HUA_JIU.get()) || s.is(ModItems.GUI_JIU.get())) {
                wine++;
            }
        }
        if (vinegar == 3) {
            ModTriggers.BREW_VINEGAR3.get().trigger(player);
        }
        if (wine == 3) {
            ModTriggers.BREW_WINE3.get().trigger(player);
        }
    }
}
