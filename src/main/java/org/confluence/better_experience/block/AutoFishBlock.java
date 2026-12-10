package org.confluence.better_experience.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.renderer.SimpleGeoItemRenderer;
import org.confluence.better_experience.init.ModBlocks;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.menu.AutoFishMenu;
import org.confluence.better_experience.module.autofish.AutoFishManager;
import org.confluence.better_experience.module.autofish.FishingCatchFilter;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import static net.minecraft.world.level.block.ChestBlock.FACING;


public class AutoFishBlock extends BaseEntityBlock {

    public AutoFishBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURN, false));

    }

    public static final BooleanProperty TURN = BooleanProperty.create("turn_on");


    public static final MapCodec<AutoFishBlock> CODEC = simpleCodec(AutoFishBlock::new);

    @Override
    protected @NotNull MapCodec<AutoFishBlock> codec() {
        return CODEC;
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState pState) {
        return RenderShape.MODEL;
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean isMoving) {
        Containers.dropContentsOnDestroy(state, newState, level, pos);
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public static final EnumProperty<ChestType> TYPE = BlockStateProperties.CHEST_TYPE;

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TYPE, TURN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext placeContext) {
        return defaultBlockState()
            .setValue(FACING, placeContext.getHorizontalDirection().getOpposite())
            .setValue(TYPE, ChestType.SINGLE)
            .setValue(TURN, false);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new AutoFishMachineEntity(blockPos, blockState);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult) {
        if (state.hasBlockEntity()) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (!level.isClientSide && entity instanceof AutoFishMachineEntity entity1) {
                player.openMenu(new SimpleMenuProvider(entity1, Component.translatable(getDescriptionId())));
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        useItemOn(ItemStack.EMPTY, state, level, pos, player, InteractionHand.MAIN_HAND, hit);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level pLevel, @NotNull BlockState pState, @NotNull BlockEntityType<T> pBlockEntityType) {
        return createTickerHelper(pBlockEntityType, ModBlocks.AUTO_FISH_BLOCK_ENTITY.get(), (level, pos, state, entity) -> {
            if (level instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        });
    }

    public static class AutoFishMachineEntity extends ChestBlockEntity implements GeoBlockEntity, WorldlyContainer {


        private @Nullable UUID ownerId;
        private FishingCatchFilter catchFilter = FishingCatchFilter.DEFAULT;
        private int filterRevision;
        private @Nullable FishingCycle cycle;
        private final ContainerData dataAccess;
        private final int[] catchSlots;

        public record FishingCycle(ItemStack rod, int bobberVariant, long startTime, int duration,
                                   Vec3 landing, float startingYaw) {
            public float elapsed(long gameTime, float partialTick) {
                return Mth.clamp(gameTime - startTime + partialTick, 0, duration);
            }

            public float landingYaw(BlockPos machine) {
                return yawTowards(landing.subtract(Vec3.atBottomCenterOf(machine)));
            }
        }

        public @Nullable FishingCycle fishingCycle() {
            return cycle;
        }

        public AutoFishMachineEntity(BlockPos pos, BlockState blockState) {
            super(ModBlocks.AUTO_FISH_BLOCK_ENTITY.get(), pos, blockState);

            this.dataAccess = new ContainerData() {
                @Override
                public int get(int id) {
                    return status().ordinal();
                }

                @Override
                public void set(int id, int value) {
                    // 服务端根据机器状态计算，客户端菜单使用自己的数据槽。
                }

                @Override
                public int getCount() {
                    return 1;
                }
            };

            if (this.getItems().size() < getContainerSize()) {
                this.setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
            }
            catchSlots = IntStream.range(0, AutoFishMenu.CATCH_SLOTS).toArray();
            this.openersCounter = new ContainerOpenersCounter() {
                protected void onOpen(Level level, BlockPos blockPos, BlockState state) {

                }

                protected void onClose(Level level, BlockPos blockPos, BlockState state) {

                }

                protected void openerCountChanged(Level level, BlockPos blockPos, BlockState state, int id, int param) {
                    signalOpenCount(level, blockPos, state, id, param);
                }

                protected boolean isOwnContainer(Player player) {
                    if (!(player.containerMenu instanceof ChestMenu)) {
                        return false;
                    } else {
                        Container container = ((ChestMenu) player.containerMenu).getContainer();
                        return container == AutoFishMachineEntity.this || container instanceof CompoundContainer && ((CompoundContainer) container).contains(AutoFishMachineEntity.this);
                    }
                }
            };
        }

        public void serverTick(ServerLevel serverLevel) {
            if (ownerId == null) return;
            ItemStack rod = equippedRod();
            if (!WorldOptions.enabled(serverLevel, WorldOptions.Feature.AUTO_FISHING)
                || !hasWaterBelow() || !(rod.getItem() instanceof FishingRodItem)) {
                stop();
                return;
            }

            ServerPlayer owner = serverLevel.getServer().getPlayerList().getPlayer(ownerId);
            if (owner == null || !owner.isAlive() || owner.level() != serverLevel) {
                if (cycle != null || getBlockState().getValue(TURN)) setCycle(null);
                return;
            }

            if (cycle == null) {
                startCycle(serverLevel, rod);
                return;
            }
            if (!isWaterSource(serverLevel, BlockPos.containing(cycle.landing().add(0, -0.10, 0)))) {
                startCycle(serverLevel, rod);
                return;
            }
            if (cycle.elapsed(serverLevel.getGameTime(), 0) < cycle.duration()) {
                int bobberVariant = equippedBobber();
                if (!ItemStack.matches(cycle.rod(), rod) || cycle.bobberVariant() != bobberVariant) {
                    setCycle(new FishingCycle(rod.copy(), bobberVariant, cycle.startTime(), cycle.duration(),
                        cycle.landing(), cycle.startingYaw()));
                }
                return;
            }
            boolean confluence = OptionalMod.CONFLUENCE.isLoaded();
            ItemStack bait = confluence ? getItem(AutoFishMenu.BAIT_SLOT) : ItemStack.EMPTY;
            ItemStack accessory = confluence ? getItem(AutoFishMenu.ACCESSORY_SLOT) : ItemStack.EMPTY;
            try {
                for (ItemStack caught : AutoFishManager.catchItems(owner,
                    serverLevel, worldPosition, cycle.landing().add(0, -0.16, 0), rod, bait, accessory)) {
                    if (!catchFilter.accepts(caught)) continue;
                    ItemStack item = caught.copy();
                    insertCatch(item);
                    if (!item.isEmpty()) Containers.dropItemStack(serverLevel, worldPosition.getX() + 0.5,
                        worldPosition.getY() + 1, worldPosition.getZ() + 0.5, item);
                }
                if (!bait.isEmpty() && serverLevel.random.nextFloat() < net.minecraft.util.Mth.clamp(0.33F - owner.getLuck() * 0.2F, 0, 1)) {
                    bait.shrink(1);
                }
            } catch (RuntimeException failure) {
                Better_experience.LOGGER.error("Automatic fishing failed at {}", worldPosition, failure);
                stop();
                return;
            }
            startCycle(serverLevel, rod);
        }

        public void insertCatch(ItemStack item) {
            for (int slot = 0; slot < AutoFishMenu.CATCH_SLOTS && !item.isEmpty(); slot++) {
                ItemStack current = getItem(slot);
                if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, item)) continue;
                int count = Math.min(item.getCount(), Math.max(0, Math.min(getMaxStackSize(), current.getMaxStackSize()) - current.getCount()));
                current.grow(count);
                item.shrink(count);
            }
            for (int slot = 0; slot < AutoFishMenu.CATCH_SLOTS && !item.isEmpty(); slot++) {
                if (getItem(slot).isEmpty())
                    setItem(slot, item.split(Math.min(item.getMaxStackSize(), getMaxStackSize())));
            }
            setChanged();
        }

        private AutoFishMenu.Status status() {
            if (cycle != null) return AutoFishMenu.Status.RUNNING;
            if (ownerId != null) return AutoFishMenu.Status.WAITING;
            return startReadiness();
        }

        private AutoFishMenu.Status startReadiness() {
            if (level == null || !WorldOptions.enabled(level, WorldOptions.Feature.AUTO_FISHING)) {
                return AutoFishMenu.Status.DISABLED;
            }
            if (!hasWaterBelow()) return AutoFishMenu.Status.MISSING_WATER;
            if (!(equippedRod().getItem() instanceof FishingRodItem)) return AutoFishMenu.Status.MISSING_ROD;
            return AutoFishMenu.Status.READY;
        }

        public boolean tryStart(Player player) {
            if (!(level instanceof ServerLevel serverLevel) || player.level() != level
                || !player.isAlive() || ownerId != null || startReadiness() != AutoFishMenu.Status.READY) return false;
            ownerId = player.getUUID();
            startCycle(serverLevel, equippedRod());
            return true;
        }

        public void stop() {
            ownerId = null;
            setCycle(null);
        }

        public FishingCatchFilter catchFilter() {
            return catchFilter;
        }

        public int filterRevision() {
            return filterRevision;
        }

        public boolean updateCatchFilter(int revision, FishingCatchFilter filter) {
            if (revision != filterRevision) return false;
            if (!catchFilter.equals(filter)) {
                catchFilter = filter;
                filterRevision++;
                setChanged();
            }
            return true;
        }

        private void startCycle(ServerLevel level, ItemStack rod) {
            Direction facing = getBlockState().getValue(FACING);
            float startYaw = cycle == null ? 180 - facing.toYRot() : cycle.landingYaw(worldPosition);
            Vec3 landing = chooseLanding(level, facing);
            setCycle(new FishingCycle(rod.copy(), equippedBobber(), level.getGameTime(),
                20 * (12 + level.random.nextInt(13)), landing, startYaw));
        }

        private Vec3 chooseLanding(ServerLevel level, Direction facing) {
            BlockPos base = worldPosition.below();
            Vec3 castOrigin = Vec3.atBottomCenterOf(worldPosition).add(0, 2, 0);
            BlockPos previous = cycle == null ? base : BlockPos.containing(cycle.landing().add(0, -0.10, 0));
            Vec3 selected = null;
            Vec3 previousLanding = null;
            int candidates = 0;
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-3, 0, -3), base.offset(3, 0, 3))) {
                if (pos.equals(base) || pos.distSqr(base) > 9 || !level.hasChunkAt(pos)
                    || !isWaterSource(level, pos) || !level.getBlockState(pos.above()).isAir()) continue;
                double surface = pos.getY() + level.getFluidState(pos).getHeight(level, pos);
                Vec3 point = new Vec3(pos.getX() + 0.25 + level.random.nextDouble() * 0.5, surface + 0.04,
                    pos.getZ() + 0.25 + level.random.nextDouble() * 0.5);
                Vec3 approach = new Vec3(point.x, castOrigin.y, point.z);
                if (!clearCastPath(level, castOrigin, approach) || !clearCastPath(level, approach, point)) continue;
                if (pos.equals(previous)) {
                    previousLanding = point;
                } else if (level.random.nextInt(++candidates) == 0) {
                    selected = point;
                }
            }
            if (selected != null) return selected;
            if (previousLanding != null) return previousLanding;
            double surface = base.getY() + level.getFluidState(base).getHeight(level, base);
            return new Vec3(base.getX() + 0.5, surface + 0.04, base.getZ() + 0.5)
                .add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.49));
        }

        private static float yawTowards(Vec3 direction) {
            return (float) Math.toDegrees(Math.atan2(-direction.x, -direction.z));
        }

        private static boolean clearCastPath(ServerLevel level, Vec3 start, Vec3 end) {
            return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                CollisionContext.empty())).getType() == HitResult.Type.MISS;
        }

        private void setCycle(@Nullable FishingCycle next) {
            cycle = next;
            setChanged();
            if (level instanceof ServerLevel serverLevel) {
                BlockState before = getBlockState();
                BlockState after = before.setValue(TURN, next != null);
                if (before != after) {
                    serverLevel.setBlock(worldPosition, after, Block.UPDATE_ALL);
                } else {
                    serverLevel.sendBlockUpdated(worldPosition, before, after, Block.UPDATE_CLIENTS);
                }
            }
        }

        private ItemStack equippedRod() {
            return OptionalMod.CONFLUENCE.isLoaded() ? getItem(AutoFishMenu.ROD_SLOT) : Items.FISHING_ROD.getDefaultInstance();
        }

        private int equippedBobber() {
            return AutoFishManager.bobberVariant(getItem(AutoFishMenu.ACCESSORY_SLOT));
        }

        private boolean hasWaterBelow() {
            return level != null && isWaterSource(level, worldPosition.below());
        }

        private static boolean isWaterSource(Level level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.is(Blocks.WATER) && state.getFluidState().isSource();
        }

        @Override
        public int getContainerSize() {
            return AutoFishMenu.STORAGE_SLOTS;
        }

        @Override
        protected @NotNull AbstractContainerMenu createMenu(int id, @NotNull Inventory inventory) {
            return new AutoFishMenu(id, inventory, this, this.dataAccess);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public void onDataPacket(@NotNull Connection net, @NotNull ClientboundBlockEntityDataPacket pkt, HolderLookup.@NotNull Provider lookupProvider) {
            handleUpdateTag(pkt.getTag(), lookupProvider);
        }

        @Override
        public void handleUpdateTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookupProvider) {
            ItemStack rod = ItemStack.parseOptional(lookupProvider, tag.getCompound("rod"));
            int duration = tag.getInt("duration");
            int bobberVariant = tag.contains("bobberVariant") ? tag.getInt("bobberVariant") : -1;
            Vec3 landing = new Vec3(tag.getDouble("castX"), tag.getDouble("castY"), tag.getDouble("castZ"));
            cycle = rod.isEmpty() || duration <= 0 ? null
                : new FishingCycle(rod, bobberVariant, tag.getLong("startTime"), duration, landing, tag.getFloat("startingYaw"));
        }

        @Override
        protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
            this.setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
            super.loadAdditional(tag, registries);
            cycle = null;
            ownerId = tag.getInt("started") != 0 && tag.hasUUID("owner") ? tag.getUUID("owner") : null;
            catchFilter = tag.contains("catch_filter")
                ? FishingCatchFilter.CODEC.parse(NbtOps.INSTANCE, tag.get("catch_filter"))
                .resultOrPartial(Better_experience.LOGGER::warn).orElse(FishingCatchFilter.DEFAULT)
                : FishingCatchFilter.DEFAULT;
        }

        @Override
        public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
            CompoundTag tag = new CompoundTag();
            if (cycle != null) {
                tag.put("rod", cycle.rod().save(registries));
                tag.putInt("bobberVariant", cycle.bobberVariant());
                tag.putLong("startTime", cycle.startTime());
                tag.putInt("duration", cycle.duration());
                tag.putDouble("castX", cycle.landing().x);
                tag.putDouble("castY", cycle.landing().y);
                tag.putDouble("castZ", cycle.landing().z);
                tag.putFloat("startingYaw", cycle.startingYaw());
            }
            return tag;
        }

        @Override
        protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
            super.saveAdditional(tag, registries);
            if (!catchFilter.equals(FishingCatchFilter.DEFAULT)) {
                tag.put("catch_filter", FishingCatchFilter.CODEC.encodeStart(NbtOps.INSTANCE, catchFilter).getOrThrow());
            }
            if (ownerId != null) {
                tag.putInt("started", 1);
                tag.putUUID("owner", ownerId);
            }
        }

        private final AnimatableInstanceCache CACHE = GeckoLibUtil.createInstanceCache(this);

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return CACHE;
        }

        @Override
        public int @NotNull [] getSlotsForFace(@NotNull Direction direction) {
            return direction == Direction.UP && OptionalMod.CONFLUENCE.isLoaded() ? new int[]{AutoFishMenu.BAIT_SLOT} : catchSlots;
        }

        @Override
        public boolean canPlaceItemThroughFace(int i, @NotNull ItemStack itemStack, @Nullable Direction direction) {
            return i == AutoFishMenu.BAIT_SLOT && direction == Direction.UP && OptionalMod.CONFLUENCE.isLoaded()
                && itemStack.getItem() instanceof org.confluence.mod.common.item.fishing.IBait;
        }

        @Override
        public boolean canTakeItemThroughFace(int i, @NotNull ItemStack itemStack, @NotNull Direction direction) {
            return i < AutoFishMenu.CATCH_SLOTS;
        }
    }

    public static class Item extends BlockItem implements GeoItem {
        private final AnimatableInstanceCache CACHE = GeckoLibUtil.createInstanceCache(this);

        public Item(AutoFishBlock pBlock) {
            super(pBlock, new Properties()
            );
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            tooltip.add(Component.translatable("better_experience.autofish.tooltip.placement"));
            String equipment = !AutoFishMenu.equipmentEnabled() ? "built_in_rod" : OptionalMod.TERRA_CURIO.isLoaded() ? "equipment" : "rod_and_bait";
            tooltip.add(Component.translatable("better_experience.autofish.tooltip." + equipment));
            tooltip.add(Component.translatable("better_experience.autofish.tooltip.start"));
        }

        @Override
        public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
            consumer.accept(new SimpleGeoItemRenderer<>(
                Better_experience.space("geo/block/auto_fish_block.geo.json"),
                Better_experience.space("textures/block/auto_fish_block.png"),
                null
            ));
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return CACHE;
        }
    }

}
