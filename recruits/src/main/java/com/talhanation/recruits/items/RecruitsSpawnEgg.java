package com.talhanation.recruits.items;






import com.talhanation.recruits.util.ItemStackNbtUtils;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.UUIDUtil;
import com.talhanation.recruits.Main;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.Vec3;

import net.minecraft.world.scores.PlayerTeam;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;


public class RecruitsSpawnEgg extends SpawnEggItem {
    private final Supplier<? extends EntityType<? extends AbstractRecruitEntity>> entityType;

    public RecruitsSpawnEgg(Supplier<? extends EntityType<? extends AbstractRecruitEntity>> entityType, int primaryColor, int secondaryColor, Item.Properties properties) {
        // 26.2 stores the entity type in item properties; legacy per-item RGB tint arguments are retained for call-site compatibility.
        super(properties.spawnEgg(entityType.get()));
        this.entityType = entityType;
    }
    private EntityType<?> getRecruitType(ItemStack stack){
        CustomData customData = stack.get(DataComponents.ENTITY_DATA);
        CompoundTag compound = customData != null ? customData.copyTag() : new CompoundTag();
        if(compound != null && compound.contains("EntityTag")) {
            CompoundTag entityTag = compound.getCompoundOrEmpty("EntityTag");
            if(entityTag.contains("id")) {
                return BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.tryParse(entityTag.getStringOr("id", ""))).orElse(this.entityType.get());
            }
        }
        return this.entityType.get();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        else{
            ItemStack stack = context.getItemInHand();
            BlockPos pos = context.getClickedPos();
            EntityType<?> entitytype = this.getRecruitType(stack);
            Entity entity = entitytype.create(world, EntitySpawnReason.SPAWN_ITEM_USE);


            CustomData customData = stack.get(DataComponents.ENTITY_DATA);
            CompoundTag entityTag = customData != null ? customData.copyTag() : new CompoundTag();
            if(entity instanceof AbstractRecruitEntity recruit && entityTag != null && !entityTag.isEmpty()) {

                fillRecruit(recruit, entityTag, pos);

                world.addFreshEntity(recruit);

                if (!context.getPlayer().isCreative()) {
                    stack.shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
            else{
                return super.useOn(context);
            }
        }
    }

    public static void fillRecruit(AbstractRecruitEntity recruit, CompoundTag entityTag, BlockPos pos){
        CompoundTag nbt = entityTag.getCompoundOrEmpty("EntityTag");

        if(nbt.isEmpty()) return;

        if (nbt.contains("Team")) {
            String s = nbt.getStringOr("Team", "");

            PlayerTeam playerteam = recruit.level().getScoreboard().getPlayerTeam(s);
            boolean flag = playerteam != null && recruit.level().getScoreboard().addPlayerToTeam(recruit.getStringUUID(), playerteam);

            if (!flag) {
                Main.LOGGER.warn("Unable to add mob to team \"{}\" (that team probably doesn't exist)", (Object)s);
            }
        }
        String name = nbt.getStringOr("Name", "");
        recruit.setCustomName(Component.literal(name));

        recruit.setXpLevel(nbt.getIntOr("Level", 0));
        recruit.setAggroState(nbt.getIntOr("AggroState", 0));
        recruit.setFollowState(nbt.getIntOr("FollowState", 0));
        recruit.setShouldFollow(nbt.getBooleanOr("ShouldFollow", false));
        recruit.setShouldMount(nbt.getBooleanOr("ShouldMount", false));
        recruit.setShouldBlock(nbt.getBooleanOr("ShouldBlock", false));
        recruit.setShouldProtect(nbt.getBooleanOr("ShouldProtect", false));
        recruit.setFleeing(nbt.getBooleanOr("Fleeing", false));

        recruit.setListen(nbt.getBooleanOr("Listen", false));
        recruit.setIsFollowing(nbt.getBooleanOr("isFollowing", false));
        recruit.setXp(nbt.getIntOr("Xp", 0));
        recruit.setKills(nbt.getIntOr("Kills", 0));
        recruit.setVariant(nbt.getIntOr("Variant", 0));
        recruit.setHunger(nbt.getFloatOr("Hunger", 0.0f));
        recruit.setMoral(nbt.getFloatOr("Moral", 0.0f));
        recruit.setIsOwned(nbt.getBooleanOr("isOwned", false));
        recruit.setCost(nbt.getIntOr("Cost", 0));
        recruit.setMountTimer(nbt.getIntOr("mountTimer", 0));
        recruit.setUpkeepTimer(nbt.getIntOr("UpkeepTimer", 0));
        recruit.setColor(nbt.getByteOr("Color", (byte) 0));
        recruit.setBiome(nbt.getByteOr("Biome", (byte) 0));

        recruit.setHoldPos(Vec3.atCenterOf(pos));

                /*
                if (nbt.contains("HoldPosX") && nbt.contains("HoldPosY") && nbt.contains("HoldPosZ")) {
                    recruit.setShouldHoldPos(nbt.getBooleanOr("ShouldHoldPos", false));
                    recruit.setHoldPos(new BlockPos (
                            nbt.getIntOr("HoldPosX", 0),
                            nbt.getIntOr("HoldPosY", 0),
                            nbt.getIntOr("HoldPosZ", 0)));
                }
                */

        if(nbt.contains("Group")){
            Tag tag = nbt.get("Group");

            int type = tag.getId();
            if (type == Tag.TAG_INT) {
                if(recruit.getOwner() != null){
                    int oldGroupIndex = nbt.getIntOr("Group", 0);
                    RecruitEvents.handleGroupBackwardCompatibility(recruit, oldGroupIndex);
                }
                else recruit.setGroupUUID(null);
            }
            else{
                recruit.setGroupUUID(UUIDUtil.uuidFromIntArray(nbt.getIntArray("Group").orElse(new int[4])));
            }
        }

        if (nbt.contains("MovePosX") && nbt.contains("MovePosY") && nbt.contains("MovePosZ")) {
            recruit.setShouldMovePos(nbt.getBooleanOr("ShouldMovePos", false));
            recruit.setMovePos(new BlockPos (
                    nbt.getIntOr("MovePosX", 0),
                    nbt.getIntOr("MovePosY", 0),
                    nbt.getIntOr("MovePosZ", 0)));
        }

        if (nbt.contains("OwnerUUID")){
            Optional<UUID> uuid = Optional.of(UUIDUtil.uuidFromIntArray(nbt.getIntArray("OwnerUUID").orElse(new int[4])));
            recruit.setOwnerUUID(uuid);
        }

        if (nbt.contains("ProtectUUID")){
            Optional<UUID> uuid = Optional.of(UUIDUtil.uuidFromIntArray(nbt.getIntArray("ProtectUUID").orElse(new int[4])));
            recruit.setProtectUUID(uuid);
        }

        if (nbt.contains("MountUUID")){
            Optional<UUID> uuid = Optional.of(UUIDUtil.uuidFromIntArray(nbt.getIntArray("MountUUID").orElse(new int[4])));
            recruit.setMountUUID(uuid);
        }

        if (nbt.contains("UpkeepUUID")){
            Optional<UUID> uuid = Optional.of(UUIDUtil.uuidFromIntArray(nbt.getIntArray("UpkeepUUID").orElse(new int[4])));
            recruit.setUpkeepUUID(uuid);
        }

        if (nbt.contains("UpkeepPosX") && nbt.contains("UpkeepPosY") && nbt.contains("UpkeepPosZ")) {
            recruit.setUpkeepPos(new BlockPos (
                    nbt.getIntOr("UpkeepPosX", 0),
                    nbt.getIntOr("UpkeepPosY", 0),
                    nbt.getIntOr("UpkeepPosZ", 0)));
        }

        ListTag listnbt = nbt.getListOrEmpty("Items");//muss 10 sein amk sonst nix save
        recruit.setPersistenceRequired();

        for (int i = 0; i < listnbt.size(); ++i) {
            CompoundTag compoundnbt = listnbt.getCompoundOrEmpty(i);
            int j = Byte.toUnsignedInt(compoundnbt.getByteOr("Slot", (byte) 0));
            if (j < recruit.inventory.getContainerSize()) {
                recruit.inventory.setItem(j, ItemStackNbtUtils.parseOptional(recruit.registryAccess(), compoundnbt));
            }
        }

        ListTag armorItems = nbt.getListOrEmpty("ArmorItems");
        for (int i = 0; i < armorItems.size(); ++i) {
            int index = recruit.getInventorySlotIndex(com.talhanation.recruits.entities.AbstractInventoryEntity.getEquipmentSlotForRecruit(ItemStackNbtUtils.parseOptional(recruit.registryAccess(), armorItems.getCompoundOrEmpty(i))));
            recruit.setItemSlot(recruit.getEquipmentSlotIndex(index), ItemStackNbtUtils.parseOptional(recruit.registryAccess(), armorItems.getCompoundOrEmpty(i)));
        }

        ListTag handItems = nbt.getListOrEmpty("HandItems");
        for (int i = 0; i < handItems.size(); ++i) {
            int index = i == 0 ? 5 : 4; //5 = mainhand 4 = offhand
            recruit.setItemSlot(recruit.getEquipmentSlotIndex(index), ItemStackNbtUtils.parseOptional(recruit.registryAccess(), handItems.getCompoundOrEmpty(i)));
        }

        recruit.setPos(pos.getX() + 0.5, pos.getY() + 1 , pos.getZ() + 0.5);

        if(recruit.getGroup() != null){
            RecruitEvents.recruitsGroupsManager.addMember(recruit.getGroup(), recruit.getUUID(), (ServerLevel) recruit.level());
        }
    }
}