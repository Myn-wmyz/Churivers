package com.chuchuan.brewing;

import com.chuchuan.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import static com.chuchuan.ChuchuanMod.MOD_ID;

/**
 * 酿造台概率产出（设计文档 6.1 章：无配方表，按概率产出）。
 * 水瓶 + 曲 → 75% 旨酒 / 25% 旨醋；花曲、桂曲同理。
 * 三个水瓶位各自独立掷概率，因此存在"一次三瓶醋/酒"。
 */
@EventBusSubscriber(modid = MOD_ID)
public final class DrinkBrewingRecipes {
    private DrinkBrewingRecipes() {}

    @SubscribeEvent
    public static void registerBrewingRecipes(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addRecipe(new DrinkBrewRecipe(ModItems.QU, ModItems.ZHI_JIU, ModItems.ZHI_CU));
        event.getBuilder().addRecipe(new DrinkBrewRecipe(ModItems.HUA_QU, ModItems.HUA_JIU, ModItems.HUA_CU));
        event.getBuilder().addRecipe(new DrinkBrewRecipe(ModItems.GUI_QU, ModItems.GUI_JIU, ModItems.GUI_CU));
    }

    private record DrinkBrewRecipe(Supplier<? extends Item> qu, Supplier<? extends Item> drink,
                                    Supplier<? extends Item> vinegar) implements IBrewingRecipe {
        @Override
        public boolean isInput(ItemStack stack) {
            return stack.is(Items.POTION)
                    && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
        }

        @Override
        public boolean isIngredient(ItemStack stack) {
            return stack.is(qu.get());
        }

        @Override
        public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
            if (!isInput(input) || !isIngredient(ingredient)) {
                return ItemStack.EMPTY;
            }
            boolean isWine = ThreadLocalRandom.current().nextFloat() < 0.75f;
            return new ItemStack(isWine ? drink.get() : vinegar.get());
        }
    }
}
