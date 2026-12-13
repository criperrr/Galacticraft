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

package dev.galacticraft.impl.internal.mixin.gear;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.galacticraft.api.accessor.GearInventoryProvider;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.entity.attribute.GcApiEntityAttributes;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.item.Accessory;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.impl.internal.fabric.GalacticraftAPI;
import dev.galacticraft.impl.network.s2c.GearInvPayload;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberPart;
import dev.galacticraft.mod.content.entity.vehicle.LanderEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.InfiniteOxygenTankItem;
import dev.galacticraft.mod.content.item.OxygenGearItem;
import dev.galacticraft.mod.suit.SuitProtectionCalculator;
import dev.galacticraft.mod.tag.GCFluidTags;
import dev.galacticraft.mod.tag.GCItemTags;
import dev.galacticraft.mod.world.inventory.GearInventory;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

import static dev.galacticraft.mod.content.entity.damage.GCDamageTypes.SUFFOCATION;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements GearInventoryProvider {

    @Unique
    @SuppressWarnings("WrongEntityDataParameterClass")
    private static final EntityDataAccessor<Boolean> DATA_HAS_MASK_ID = SynchedEntityData.defineId(
            LivingEntity.class, EntityDataSerializers.BOOLEAN
    );

    @Unique
    @SuppressWarnings("WrongEntityDataParameterClass")
    private static final EntityDataAccessor<Boolean> DATA_HAS_GEAR_ID = SynchedEntityData.defineId(
            LivingEntity.class, EntityDataSerializers.BOOLEAN
    );

    @Unique
    @SuppressWarnings("WrongEntityDataParameterClass")
    private static final EntityDataAccessor<String> DATA_TANK_1_SIZE_ID = SynchedEntityData.defineId(
            LivingEntity.class, EntityDataSerializers.STRING
    );

    @Unique
    @SuppressWarnings("WrongEntityDataParameterClass")
    private static final EntityDataAccessor<String> DATA_TANK_2_SIZE_ID = SynchedEntityData.defineId(
            LivingEntity.class, EntityDataSerializers.STRING
    );

    public LivingEntityMixin(EntityType<?> type, Level world) {
        super(type, world);
    }

    @Unique
    private static final FluidVariant GC$OXYGEN_VARIANT = FluidVariant.of(Gases.OXYGEN);
    @Unique
    private static final ThreadLocal<BlockPos.MutableBlockPos> GC$EYE_POS = ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

    @Unique
    private int gc$lastHurtBySuffocationTimestamp;
    @Unique
    private long gc$lastGearSyncTick = Long.MIN_VALUE;
    @Unique
    private final Item[] gc$lastSyncedItems = new Item[12];
    @Unique
    private final int[] gc$lastSyncedCounts = new int[12];
    @Unique
    private boolean gc$suppressImmediateGearSync = false;

    @Unique
    private boolean gc$isInsidePressurizedCabin(LivingEntity entity) {
        if (entity instanceof Player p && p.isInCryoSleep()) {
            return true;
        }
        var block = entity.getInBlockState().getBlock();
        if (block instanceof CryogenicChamberBlock || block instanceof CryogenicChamberPart) {
            return true;
        }
        Entity vehicle = entity.getVehicle();
        return (vehicle instanceof ModularVehicleEntity mv && mv.isPressurizedCabin())
                || vehicle instanceof ModularRocketFlightEntity
                || vehicle instanceof LanderEntity;
    }

    @Unique
    private boolean gc$isEyeBreathable(LivingEntity entity) {
        BlockPos.MutableBlockPos pos = GC$EYE_POS.get();
        pos.set(Mth.floor(entity.getX()), Mth.floor(entity.getY()) + (int) Math.floor(entity.getEyeHeight(entity.getPose())), Mth.floor(entity.getZ()));
        return entity.level().isBreathable(pos);
    }

    @Shadow
    protected abstract int increaseAirSupply(int air);

    @Shadow
    protected abstract int decreaseAirSupply(int air);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void gc$defineOxygenSetupData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(DATA_HAS_MASK_ID, false);
        builder.define(DATA_HAS_GEAR_ID, false);
        builder.define(DATA_TANK_1_SIZE_ID, "");
        builder.define(DATA_TANK_2_SIZE_ID, "");
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"), cancellable = true)
    protected void galacticraft$readOxygenSetupData(CompoundTag tag, CallbackInfo ci) {
        this.entityData.set(DATA_HAS_MASK_ID, tag.getBoolean(Constant.Nbt.HAS_MASK));
        this.entityData.set(DATA_HAS_GEAR_ID, tag.getBoolean(Constant.Nbt.HAS_GEAR));
        this.entityData.set(DATA_TANK_1_SIZE_ID, tag.getString(Constant.Nbt.OXYGEN_TANK_1));
        this.entityData.set(DATA_TANK_2_SIZE_ID, tag.getString(Constant.Nbt.OXYGEN_TANK_2));
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"), cancellable = true)
    protected void galacticraft$addOxygenSetupData(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean(Constant.Nbt.HAS_MASK, this.entityData.get(DATA_HAS_MASK_ID));
        tag.putBoolean(Constant.Nbt.HAS_GEAR, this.entityData.get(DATA_HAS_GEAR_ID));
        tag.putString(Constant.Nbt.OXYGEN_TANK_1, this.galacticraft$tankSize(0));
        tag.putString(Constant.Nbt.OXYGEN_TANK_2, this.galacticraft$tankSize(1));
    }

    @Inject(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
    private void galacticraft_oxygenCheck(CallbackInfo ci) {
        LivingEntity entity = ((LivingEntity) (Object) this);
        if (entity.galacticraft$oxygenConsumptionRate() == 0) return;
        if (this.gc$isInsidePressurizedCabin(entity)) {
            this.gc$lastHurtBySuffocationTimestamp = this.tickCount;
            entity.setAirSupply(this.increaseAirSupply(entity.getAirSupply()));
            return;
        }
        AttributeInstance attribute = entity.getAttribute(GcApiEntityAttributes.CAN_BREATHE_IN_SPACE);
        if (!this.gc$isEyeBreathable(entity) && !(attribute != null && attribute.getValue() >= 0.99D)) {
            if (!entity.isEyeInFluid(GCFluidTags.NON_BREATHABLE) && !(entity instanceof Player player && player.getAbilities().invulnerable)) {
                entity.setAirSupply(this.decreaseAirSupply(entity.getAirSupply()));
                if (entity.getAirSupply() == -20) {
                    entity.setAirSupply(0);
                    this.gc$lastHurtBySuffocationTimestamp = this.tickCount;
                    entity.hurt(this.damageSources().source(SUFFOCATION), 2.0f);
                } else if (this.tickCount - this.gc$lastHurtBySuffocationTimestamp > 20) {
                    // A small amount of depressurization damage
                    this.gc$lastHurtBySuffocationTimestamp = this.tickCount;
                    entity.hurt(this.damageSources().source(SUFFOCATION), 1.0f);
                }
            }
        }
    }

    @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z", ordinal = 0))
    private boolean galacticraft_testForBreathability(boolean original) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.galacticraft$oxygenConsumptionRate() == 0) return false;
        if (this.gc$isInsidePressurizedCabin(entity)) {
            this.gc$lastHurtBySuffocationTimestamp = this.tickCount;
            return false;
        }
        return original || this.isEyeInFluid(GCFluidTags.NON_BREATHABLE) || !this.gc$isEyeBreathable(entity);
    }

    @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canBreatheUnderwater()Z"))
    private boolean galacticraft_drowningDamage(boolean original) {
        // Return whether the player should take drowning damage
        return original || !this.isEyeInFluid(GCFluidTags.NON_BREATHABLE);
    }

    @Inject(method = "decreaseAirSupply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getAttribute(Lnet/minecraft/core/Holder;)Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;"), cancellable = true)
    private void galacticraft_modifyAirLevel(int air, CallbackInfoReturnable<Integer> cir) {
        LivingEntity entity = ((LivingEntity) (Object) this);
        long baseRate = entity.galacticraft$oxygenConsumptionRate();
        if (baseRate == 0) return;
        if (this.gc$isInsidePressurizedCabin(entity)) {
            this.gc$lastHurtBySuffocationTimestamp = this.tickCount;
            cir.setReturnValue(this.increaseAirSupply(air));
            return;
        }
        AttributeInstance attribute = entity.getAttribute(GcApiEntityAttributes.CAN_BREATHE_IN_SPACE);
        if (!this.isEyeInFluid(GCFluidTags.NON_BREATHABLE) && (
                (attribute != null && attribute.getValue() >= 0.99D) ||
                this.gc$isEyeBreathable(entity)
        )) {
            this.gc$lastHurtBySuffocationTimestamp = this.tickCount;
            cir.setReturnValue(this.increaseAirSupply(air));
        } else if (this.galacticraft$hasMaskAndGear()) {
            InventoryStorage tankInv = InventoryStorage.of(this.galacticraft$getOxygenTanks(), null);
            for (int i = 0; i < tankInv.getSlotCount(); i++) {
                if (tankInv.getSlot(i).getResource().getItem() instanceof InfiniteOxygenTankItem) {
                    this.gc$lastHurtBySuffocationTimestamp = this.tickCount;
                    cir.setReturnValue(this.increaseAirSupply(air));
                    return;
                }
            }
            // Realistic metabolic exertion burn scaled by difficulty + closed-loop CO2 scrubber (-30% on EVA + O2 Gear)
            long rate = this.gc$computeEffectiveOxygenBurn(entity, baseRate);
            for (int i = 0; i < tankInv.getSlotCount(); i++) {
                Storage<FluidVariant> storage = ContainerItemContext.ofSingleSlot(tankInv.getSlot(i)).find(FluidStorage.ITEM);
                if (storage != null) {
                    this.gc$suppressImmediateGearSync = true;
                    try (Transaction transaction = Transaction.openOuter()) {
                        long extracted = storage.extract(GC$OXYGEN_VARIANT, rate, transaction);
                        if (extracted > 0) {
                            transaction.commit();
                            this.gc$lastHurtBySuffocationTimestamp = this.tickCount;
                            cir.setReturnValue(this.increaseAirSupply(air));
                            return;
                        }
                    } finally {
                        this.gc$suppressImmediateGearSync = false;
                    }
                }
            }
        }
    }

    @Unique
    private long gc$computeEffectiveOxygenBurn(LivingEntity entity, long baseRate) {
        double mult = 1.0D;
        if (entity instanceof Player) {
            GCModDifficulty diff = SuitProtectionCalculator.resolveDifficulty(entity.level());
            if (diff != GCModDifficulty.EASY) {
                double horizSpeedSq = entity.getDeltaMovement().horizontalDistanceSqr();
                boolean heavyExertion = entity.isSprinting() || entity.swinging || (!entity.onGround() && !entity.isPassenger() && entity.getDeltaMovement().y > 0.08D);
                boolean resting = !heavyExertion && (entity.isCrouching() || horizSpeedSq < 0.0004D);
                if (heavyExertion) {
                    mult *= (diff == GCModDifficulty.HARDCORE ? 1.75D : 1.35D);
                } else if (resting) {
                    mult *= 0.90D;
                }
            }
            // Closed-loop CO2 scrubber: wearing Oxygen Gear alongside an EVA chestplate cuts O2 consumption by 30%
            if (this.entityData.get(DATA_HAS_GEAR_ID)
                    && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SpaceSuitPiece piece
                    && piece.getSuitTier().isEva()) {
                mult *= OxygenGearItem.EVA_SCRUBBER_OXYGEN_MULTIPLIER;
            }
        }
        return Math.max(1L, Math.round(baseRate * mult));
    }

    @Inject(method = "tick", at = @At(value = "RETURN"))
    private void tickAccessories(CallbackInfo ci) {
        Container accessories = this.galacticraft$getAccessories();
        if (accessories == GalacticraftAPI.EMPTY_INV || accessories.getContainerSize() == 0) {
            return;
        }
        LivingEntity thisEntity = ((LivingEntity) (Object) this);
        int size = accessories.getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = accessories.getItem(i);
            if (stack.getItem() instanceof Accessory accessory) {
                accessory.tick(thisEntity);
            }
        }
    }

    @Inject(method = "dropEquipment", at = @At(value = "RETURN"))
    private void galacticraft_dropGearInventory(CallbackInfo ci) {
        if (!this.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            Container gearInv = this.galacticraft$getGearInv();
            for (int i = 0; i < gearInv.getContainerSize(); ++i) {
                ItemStack itemStack = gearInv.getItem(i);
                gearInv.setItem(i, ItemStack.EMPTY);
                if (!itemStack.isEmpty() && !EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                    //noinspection ConstantConditions
                    if (((Object) this) instanceof Player player) {
                        player.drop(itemStack, true, false);
                    } else {
                        this.spawnAtLocation(itemStack);
                    }
                }
            }
        }
    }

    @Inject(method = "canFreeze", at = @At(value = "HEAD"), cancellable = true)
    private void galacticraft_canFreezeThermalPadding(CallbackInfoReturnable<Boolean> cir) {
        Container inv = this.galacticraft$getThermalArmor();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            if (inv.getItem(slot).is(ItemTags.FREEZE_IMMUNE_WEARABLES)) {
                cir.setReturnValue(false);
                return;
            }
        }
    }

    @Override
    public void galacticraft$onEquipAccessory(ItemStack previous, ItemStack incoming) {
        if ((incoming.isEmpty() && previous.isEmpty()) || ItemStack.isSameItemSameComponents(previous, incoming) || this.firstTick) {
            return;
        }
        if (!this.level().isClientSide() && !this.isSpectator() && !this.isSilent() && incoming.getItem() instanceof Accessory accessory) {
            this.level().playSeededSound(null, this.getX(), this.getY(), this.getZ(), accessory.getEquipSound(), this.getSoundSource(), 1.0f, 1.0f, this.random.nextLong());
        }
    }

    @Override
    public SimpleContainer galacticraft_createGearInventory() {
        SimpleContainer inv = new GearInventory();
        inv.addListener((inventory) -> this.syncGearToClients(inventory));
        this.syncGearToClients(inv);
        return inv;
    }

    @Unique
    private void syncGearToClients(Container inventory) {
        if (this.level().isClientSide) {
            return;
        }

        // Pass 2 perf fix: during continuous O2 droplet extraction, throttle GearInvPayload broadcasts
        // to 2 Hz (every 10 ticks) unless an item type/count actually changed (instant sync on swap!).
        boolean itemChanged = false;
        int invSize = Math.min(inventory.getContainerSize(), this.gc$lastSyncedItems.length);
        for (int i = 0; i < invSize; i++) {
            ItemStack st = inventory.getItem(i);
            Item it = st.getItem();
            int cnt = st.getCount();
            if (this.gc$lastSyncedItems[i] != it || this.gc$lastSyncedCounts[i] != cnt) {
                itemChanged = true;
                this.gc$lastSyncedItems[i] = it;
                this.gc$lastSyncedCounts[i] = cnt;
            }
        }
        long now = this.level().getGameTime();
        if (this.gc$suppressImmediateGearSync && !itemChanged && (now - this.gc$lastGearSyncTick) < 10L) {
            return;
        }
        this.gc$lastGearSyncTick = now;

        this.entityData.set(DATA_HAS_MASK_ID, inventory.getItem(0).is(GCItemTags.OXYGEN_MASKS));
        this.entityData.set(DATA_HAS_GEAR_ID, inventory.getItem(1).is(GCItemTags.OXYGEN_GEAR));

        Container tankInv = this.galacticraft$getOxygenTanks();
        if (tankInv != null) {
            if (tankInv.getContainerSize() > 0) {
                ItemStack itemStack = tankInv.getItem(0);
                String tankSize = "";
                if (itemStack.is(GCItemTags.OXYGEN_TANKS)) {
                    tankSize = itemStack.getDescriptionId().replace("item.galacticraft.", "");
                }
                this.entityData.set(DATA_TANK_1_SIZE_ID, tankSize);
            }

            if (tankInv.getContainerSize() > 1) {
                ItemStack itemStack = tankInv.getItem(1);
                String tankSize = "";
                if (itemStack.is(GCItemTags.OXYGEN_TANKS)) {
                    tankSize = itemStack.getDescriptionId().replace("item.galacticraft.", "");
                }
                this.entityData.set(DATA_TANK_2_SIZE_ID, tankSize);
            }
        }

        ItemStack[] stacks = new ItemStack[inventory.getContainerSize()];
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            stacks[i] = inventory.getItem(i);
        }
        LivingEntity entity = (LivingEntity) (Object) this;

        if (!(entity instanceof ServerPlayer player) || player.connection != null) {
            GearInvPayload payload = new GearInvPayload(entity.getId(), stacks);

            Collection<ServerPlayer> tracking = PlayerLookup.tracking(entity);
            if (entity instanceof ServerPlayer player && !tracking.contains(player)) {
                ServerPlayNetworking.send(player, payload);
            }
            for (ServerPlayer remote : tracking) {
                ServerPlayNetworking.send(remote, payload);
            }
        }
    }

    @Override
    public Container galacticraft$getGearInv() {
        return GalacticraftAPI.EMPTY_INV;
    }

    @Override
    public Container galacticraft$getOxygenTanks() {
        return GalacticraftAPI.EMPTY_INV;
    }

    @Override
    public Container galacticraft$getThermalArmor() {
        return GalacticraftAPI.EMPTY_INV;
    }

    @Override
    public Container galacticraft$getAccessories() {
        return GalacticraftAPI.EMPTY_INV;
    }

    @Override
    public boolean galacticraft$hasMask() {
        if (this.entityData.get(DATA_HAS_MASK_ID)) {
            return true;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack head = self.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        return head.getItem() instanceof SpaceSuitPiece && !PlayerVisorAttachment.isVisorOpen(self);
    }

    @Override
    public boolean galacticraft$hasGear() {
        if (this.entityData.get(DATA_HAS_GEAR_ID)) {
            return true;
        }
        // Any EVA chestplate integrates basic PLSS oxygen routing (without poisoning DATA_HAS_GEAR_ID NBT)
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack chest = self.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof SpaceSuitPiece piece && piece.getSuitTier().isEva();
    }

    @Override
    public String galacticraft$tankSize(int i) {
        switch (i) {
            case 0:
                return this.entityData.get(DATA_TANK_1_SIZE_ID);
            case 1:
                return this.entityData.get(DATA_TANK_2_SIZE_ID);
            default:
                return "";
        }
    }

    @Override
    public long galacticraft$oxygenConsumptionRate() {
        return Galacticraft.CONFIG.playerOxygenConsumptionRate();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
    private void galacticraft_writeGearInventory(CompoundTag nbt, CallbackInfo ci) {
        this.galacticraft$writeGearToNbt(nbt);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void galacticraft_readGearInventory(CompoundTag tag, CallbackInfo ci) {
        this.galacticraft$readGearFromNbt(tag);
    }

    @Override
    public void galacticraft$writeGearToNbt(CompoundTag tag) {
    }

    @Override
    public void galacticraft$readGearFromNbt(CompoundTag tag) {
    }
}
