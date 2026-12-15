/*
 * Copyright (c) 2019-2026 Team Galacticraft
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package dev.galacticraft.mod.data;

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCLootTables;
import dev.galacticraft.mod.content.item.GCItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class GCLootTableProvider {
    public static final ResourceKey<LootTable> AEROSPACE_MANUAL_REWARD = ResourceKey.create(
            Registries.LOOT_TABLE, Constant.id("rewards/aerospace_manual")
    );

    public static LootTableProvider create(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        return new LootTableProvider(
                output,
                Set.of(AEROSPACE_MANUAL_REWARD, GCLootTables.CRASHED_PROBE),
                List.of(
                        new LootTableProvider.SubProviderEntry(GCEntityLoot::new, LootContextParamSets.ENTITY),
                        new LootTableProvider.SubProviderEntry(registries -> (LootTableSubProvider) consumer -> consumer.accept(
                                AEROSPACE_MANUAL_REWARD,
                                LootTable.lootTable().withPool(
                                        LootPool.lootPool()
                                                .setRolls(ConstantValue.exactly(1.0F))
                                                .add(LootItem.lootTableItem(GCItems.AEROSPACE_MANUAL))
                                )
                        ), LootContextParamSets.ADVANCEMENT_REWARD),
                        new LootTableProvider.SubProviderEntry(registries -> (LootTableSubProvider) consumer -> consumer.accept(
                                GCLootTables.CRASHED_PROBE,
                                LootTable.lootTable()
                                        .withPool(LootPool.lootPool()
                                                .setRolls(UniformGenerator.between(2.0F, 4.0F))
                                                .add(LootItem.lootTableItem(GCItems.COMPRESSED_TITANIUM)
                                                        .setWeight(3)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                                                .add(LootItem.lootTableItem(GCItems.COMPRESSED_IRON)
                                                        .setWeight(4)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                                                .add(LootItem.lootTableItem(GCItems.ADVANCED_WAFER).setWeight(2))
                                                .add(LootItem.lootTableItem(GCItems.BEAM_CORE).setWeight(2))
                                                .add(LootItem.lootTableItem(GCItems.SOLAR_DUST)
                                                        .setWeight(3)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))))
                                        .withPool(LootPool.lootPool()
                                                .setRolls(ConstantValue.exactly(1.0F))
                                                .add(LootItem.lootTableItem(GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE).setWeight(3))
                                                .add(LootItem.lootTableItem(GCItems.ASTRO_MINER_SCHEMATIC).setWeight(2))
                                                .add(LootItem.lootTableItem(GCItems.RADIOISOTOPE_CORE).setWeight(2))
                                                .add(EmptyLootItem.emptyItem().setWeight(3)))
                        ), LootContextParamSets.CHEST)
                ),
                lookup
        );
    }
}
