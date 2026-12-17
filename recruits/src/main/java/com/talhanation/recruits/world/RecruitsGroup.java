package com.talhanation.recruits.world;


import net.minecraft.core.UUIDUtil;
import com.talhanation.recruits.Main;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class RecruitsGroup {

    public static List<Identifier> IMAGES = new ArrayList<>(
        Arrays.asList(
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/sword.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/shield.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/bow.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/crossbow.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/arrow.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/horse.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/horse_arrow.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/house.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/tower.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/fort.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/tent.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/ship.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/ship2.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/catapult.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/axe.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/hoe.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/pickaxe.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/sword2.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/arrow2.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/group/3arrow.png")
        )
    );
    private UUID uuid;
    public List<UUID> members = new ArrayList<>();
    private int size;
    private int count;
    private UUID playerUUID;
    private String playerName;
    private String name;
    private boolean disabled;
    public boolean removed;
    public DisbandContext disbandContext;
    private int image;

    public BlockPos upkeep;
    public int aggroState;
    public int followState;
    public UUID protectUUID;
    public UUID leaderUUID;
    public boolean allowRanged;
    public boolean allowRest;
    public int groupMorale;
    public int groupHealth;

    public RecruitsGroup(String name, RecruitsPlayerInfo playerInfo, int image){
        this(name, playerInfo.getUUID(), playerInfo.getName(), image);
    }

    public RecruitsGroup(String name, Player player, int image){
        this(name, player.getUUID(), player.getName().getString(), image);
    }
    public RecruitsGroup(String name, UUID playerUUID, String playerName, int image){
        this.name = name;
        this.playerUUID = playerUUID;
        this.playerName = playerName;
        this.uuid = UUID.randomUUID();
        this.image = image;
    }

    private RecruitsGroup(String name, UUID playerUUID, String playerName, int size, int image, DisbandContext disbandContext){
        this.name = name;
        this.playerUUID = playerUUID;
        this.playerName = playerName;
        this.size = size;
        this.image = image;
        this.disbandContext = disbandContext;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setPlayer(RecruitsPlayerInfo playerInfo) {
        this.playerUUID = playerInfo.getUUID();
        this.playerName = playerInfo.getName();
    }

    public void setPlayer(Player player) {
        this.playerUUID = player.getUUID();
        this.playerName = player.getName().getString();
    }

    public void addMember(UUID member) {
        this.members.add(member);

        this.size = members.size();
    }

    public void removeMember(UUID member){
        this.members.remove(member);

        this.size = members.size();
    }
    public UUID getPlayerUUID() {
        return playerUUID;
    }

    public String getPlayerName() {
        return playerName;
    }

    public UUID getUUID() {
        return uuid;
    }
    public void setUUID(UUID uuid) {
        this.uuid = uuid;
    }
    public String getName() {
        return name;
    }
    public void setSize(int x) {
        this.size = x;
    }
    public int getSize() {
        return size;
    }
    public int getImage() {
        return image;
    }
    public int getCount() {
        return count;
    }
    public void setImage(int x) {
        this.image = x;
    }
    public void setCount(int x) {
        this.count = x;
    }

    public void setDisabled(boolean x){
        this.disabled = x;
    }

    public boolean isDisabled(){
        return disabled;
    }

    public void setDisbandContext(DisbandContext disbandContext) {
        this.disbandContext = disbandContext;
    }

    public RecruitsGroup copy(){
        return new RecruitsGroup(this.name, this.playerUUID, this.playerName, this.size, this.image, this.disbandContext);
    }

    public CompoundTag toNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("uuid", UUIDUtil.uuidToIntArray(this.uuid));
        tag.putString("name", this.name);
        tag.putIntArray("playerUUID", UUIDUtil.uuidToIntArray(this.playerUUID));
        tag.putString("playerName", this.playerName);
        tag.putInt("size", this.size);
        tag.putBoolean("disabled", this.disabled);
        tag.putBoolean("removed", this.removed);
        tag.putInt("image", this.image);
        if(leaderUUID != null) tag.putIntArray("leaderUUID", UUIDUtil.uuidToIntArray(this.leaderUUID));

        ListTag uuidList = new ListTag();
        for (UUID id : members) {
            CompoundTag entry = new CompoundTag();
            entry.putIntArray("id", UUIDUtil.uuidToIntArray(id));
            uuidList.add(entry);
        }
        tag.put("members", uuidList);

        return tag;
    }

    public static RecruitsGroup fromNBT(CompoundTag tag) {
        if(tag == null || tag.isEmpty()) return null;

        UUID uuid = UUIDUtil.uuidFromIntArray(tag.getIntArray("uuid").orElse(new int[4]));
        String name = tag.getStringOr("name", "");
        String playerName = tag.getStringOr("playerName", "");

        UUID playerUUID = UUIDUtil.uuidFromIntArray(tag.getIntArray("playerUUID").orElse(new int[4]));

        int size = tag.getIntOr("size", 0);
        int image = tag.getIntOr("image", 0);

        boolean removed = tag.getBooleanOr("removed", false);
        DisbandContext disbandContext = DisbandContext.fromNBT(tag);

        RecruitsGroup group = new RecruitsGroup(name, playerUUID, playerName, size, image, disbandContext);
        group.setUUID(uuid);
        group.removed = removed;

        if(tag.contains("leaderUUID")){
            group.leaderUUID = UUIDUtil.uuidFromIntArray(tag.getIntArray("leaderUUID").orElse(new int[4]));
        }

        if (tag.contains("members")) {
            ListTag uuidList = tag.getList("members").orElseGet(ListTag::new).orElseGet(ListTag::new);

            for (Tag entry : uuidList) {
                CompoundTag uuidTag = (CompoundTag) entry;
                UUID recruitID = UUIDUtil.uuidFromIntArray(uuidTag.getIntArray("id").orElse(new int[4]));
                group.members.add(recruitID);
            }
        }
        return group;
    }

    public static CompoundTag listToNbt(List<RecruitsGroup> groups) {
        CompoundTag compound = new CompoundTag();
        if (groups == null) return compound;

        ListTag list = new ListTag();
        for (RecruitsGroup t : groups) {
            list.add(t.toNBT());
        }
        compound.put("Groups", list);
        return compound;
    }

    public static List<RecruitsGroup> listFromNbt(CompoundTag compound) {
        List<RecruitsGroup> out = new ArrayList<>();
        if (compound == null || !compound.contains("Groups")) {
            return out;
        }

        ListTag list = compound.getList("Groups").orElseGet(ListTag::new).orElseGet(ListTag::new);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompoundOrEmpty(i);
            out.add(RecruitsGroup.fromNBT(entry));
        }
        return out;
    }

    public static CompoundTag uuidListToNbt(List<UUID> uuids) {
        CompoundTag compound = new CompoundTag();
        if (uuids == null) return compound;

        ListTag list = new ListTag();
        for (UUID uuid : uuids) {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("UUID", UUIDUtil.uuidToIntArray(uuid));
            list.add(tag);
        }
        compound.put("UUIDs", list);
        return compound;
    }

    public static List<UUID> uuidListFromNbt(CompoundTag compound){
        List<UUID> out = new ArrayList<>();
        if (compound == null || !compound.contains("UUIDs")) {
            return out;
        }
        ListTag list = compound.getList("UUIDs").orElseGet(ListTag::new).orElseGet(ListTag::new);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompoundOrEmpty(i);

            out.add(UUIDUtil.uuidFromIntArray(entry.getIntArray("UUID").orElse(new int[4])));
        }
        return out;
    }

    public static class DisbandContext {

        public boolean disband;
        public boolean keepTeam;
        public boolean increaseCost;

        public DisbandContext(boolean disband, boolean keepTeam, boolean increaseCost){
            this.disband = disband;
            this.keepTeam = keepTeam;
            this.increaseCost = increaseCost;
        }


        public CompoundTag toNBT(){
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("disband", this.disband);
            tag.putBoolean("keepTeam", this.keepTeam);
            tag.putBoolean("increaseCost", this.increaseCost);

            return tag;
        }
        public static DisbandContext fromNBT(CompoundTag tag) {
            boolean disband = tag.getBooleanOr("disband", false);
            boolean keepTeam =  tag.getBooleanOr("keepTeam", false);
            boolean increaseCost = tag.getBooleanOr("increaseCost", false);

            return new DisbandContext(disband, keepTeam, increaseCost);
        }
    }
}
