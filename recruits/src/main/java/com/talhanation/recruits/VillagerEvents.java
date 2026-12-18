package com.talhanation.recruits;



import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EntityTypes;
import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.entities.*;
import com.talhanation.recruits.entities.ai.villager.VillagerBecomeNobleGoal;
import com.talhanation.recruits.init.ModBlocks;
import com.talhanation.recruits.init.ModEntityTypes;
import com.talhanation.recruits.init.ModProfessions;
import com.talhanation.recruits.world.RecruitsGroup;
import com.talhanation.recruits.world.RecruitsHireTradesRegistry;
import com.talhanation.recruits.world.RecruitsPatrolSpawn;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.Team;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.bus.api.SubscribeEvent;


import java.util.*;

public class VillagerEvents {
    protected final Random random = new Random();

    private static void spawnRecruits(ServerLevel level, BlockPos villagePos) {

        Random random = new Random();
        BlockPos spawnPos = RecruitsPatrolSpawn.func_221244_a(villagePos, 20, random, level);

        if (spawnPos != null && RecruitsPatrolSpawn.func_226559_a_(spawnPos, level) && spawnPos.distSqr(villagePos) > 10) {
            BlockPos upPos = new BlockPos(spawnPos.getX(), spawnPos.getY() + 2, spawnPos.getZ());

            int i = random.nextInt(4);
            switch (i) {
                default -> spawnSmallGuardRecruits(upPos, level, random);
                case 1 -> spawnMediumGuardRecruits(upPos, level, random);
                case 2 -> spawnLargeGuardRecruits(upPos, level, random);
            }
        }
    }
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        RecruitsHireTradesRegistry.registerTrades();
    }
    @SubscribeEvent
    public void onPlayerJoiningServer(EntityJoinLevelEvent event){
        if(event.getLevel().isClientSide() && event.getEntity() instanceof Player player){
            if(Minecraft.getInstance().player.getUUID().equals(player.getUUID())){
                RecruitsHireTradesRegistry.registerTrades();
            }
        }
    }
    @SubscribeEvent
    public void onVillagerJoinWorld(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if(!RecruitsServerConfig.NobleVillagerSpawn.get()) return;

        if (entity instanceof Villager villager) {
            villager.goalSelector.addGoal(0, new VillagerBecomeNobleGoal(villager));
        }
    }

    public HashMap<VillagerProfession, EntityType<? extends  AbstractRecruitEntity>> entitiesByProfession = new HashMap<>(){{
        put(ModProfessions.RECRUIT.get(), ModEntityTypes.RECRUIT.get());
        put(ModProfessions.BOWMAN.get(), ModEntityTypes.BOWMAN.get());
        put(ModProfessions.SHIELDMAN.get(), ModEntityTypes.RECRUIT_SHIELDMAN.get());
        put(ModProfessions.HORSEMAN.get(), ModEntityTypes.HORSEMAN.get());
        put(ModProfessions.NOMAD.get(), ModEntityTypes.NOMAD.get());
        put(ModProfessions.CROSSBOWMAN.get(), ModEntityTypes.CROSSBOWMAN.get());
    }
    };

    @SubscribeEvent
    public void onVillagerLivingUpdate(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (entity instanceof Villager villager) {
            VillagerProfession profession = villager.getVillagerData().profession().value();

            if(entitiesByProfession.containsKey(profession)) {
                EntityType<? extends AbstractRecruitEntity> recruitType = entitiesByProfession.get(profession);
                createRecruit(villager, recruitType);
            }
        }

        if (entity instanceof IronGolem ironGolemEntity) {

            if (!ironGolemEntity.isPlayerCreated() && RecruitsServerConfig.OverrideIronGolemSpawn.get()){
                List<AbstractRecruitEntity> list1 = entity.level().getEntitiesOfClass(
                        AbstractRecruitEntity.class,
                        ironGolemEntity.getBoundingBox().inflate(32)
                );
                list1.removeIf(recruit -> recruit instanceof VillagerNobleEntity);

                if (list1.size() > 1) {
                    ironGolemEntity.remove(Entity.RemovalReason.KILLED);
                }
                else {
                    int i = this.random.nextInt(6);
                    if (i == 1) createBowmanIronGolem(ironGolemEntity);
                    if (i == 2) createCrossbowmanIronGolem(ironGolemEntity);
                    else if (i == 0) createRecruitShieldmanIronGolem(ironGolemEntity);
                    else createRecruitIronGolem(ironGolemEntity);
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerInteractEntity(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        Entity target = event.getTarget();

        if(player == null || target == null) return;

        Team targetTeam = target.getTeam();
        String teamID = null;

        if (target instanceof ICanTradeEmbargo ihe) {
            teamID = ihe.getEmbargoTeamID();
        }
        else if (target instanceof Villager && targetTeam != null) {
            teamID = targetTeam.getName();
        }

        if (teamID == null || teamID.isEmpty()) return;

        if (event.getLevel().isClientSide()) {

            String embargoed = ClientManager.embargoMap.getOrDefault(player.getUUID(), "");

            if (embargoed.contains(teamID)) {
                event.setCanceled(true);
            }
        }
        else {
            // Server-side: gegen die authoritative Map prüfen
            if (FactionEvents.recruitsDiplomacyManager.hasEmbargo(player.getUUID(), teamID)) {
                event.setCanceled(true);
                player.sendSystemMessage(
                        Component.translatable("chat.recruits.text.embargoBlocked", target.getName().getString())
                );
            }
        }
    }

    private static void createRecruit(Villager villager, EntityType<? extends AbstractRecruitEntity> recruitType){
        AbstractRecruitEntity abstractRecruit = recruitType.create(villager.level(), EntitySpawnReason.CONVERSION);
        if (abstractRecruit != null) {
            abstractRecruit.copyPosition(villager);

            abstractRecruit.initSpawn();
            AbstractRecruitEntity.applyVariantFromVillager(abstractRecruit, villager);

            for(ItemStack itemStack : villager.getInventory().items){
                abstractRecruit.getInventory().addItem(itemStack);
            }

            if(abstractRecruit instanceof ICompanion){
                for(int i = 0; i < 4; i++){
                    abstractRecruit.addXp(RecruitsServerConfig.RecruitsMaxXpForLevelUp.get()); abstractRecruit.checkLevel();
                }
            }

            villager.level().addFreshEntity(abstractRecruit);
            Component name = villager.getCustomName();
            if(name  != null) abstractRecruit.setCustomName(name);

            if(RecruitsServerConfig.RecruitTablesPOIReleasing.get()) villager.releasePoi(MemoryModuleType.JOB_SITE);
            villager.releasePoi(MemoryModuleType.HOME);
            villager.releasePoi(MemoryModuleType.MEETING_POINT);
            villager.discard();
        }
    }

    public static void createNobleVillager(Villager villager){
        Level level = villager.level();
        VillagerNobleEntity nobleEntity = ModEntityTypes.VILLAGER_NOBLE.get().create(level, EntitySpawnReason.CONVERSION);

        if (nobleEntity != null && !level.isClientSide()){
            nobleEntity.copyPosition(villager);

            nobleEntity.initSpawn();
            AbstractRecruitEntity.applyVariantFromVillager(nobleEntity, villager);
            nobleEntity.setFollowState(0);

            for(ItemStack itemStack : villager.getInventory().items){
                nobleEntity.getInventory().addItem(itemStack);
            }

            Component name = villager.getCustomName();
            if(name  != null) nobleEntity.setCustomName(name);

            Optional<GlobalPos> homeMemory = villager.getBrain().getMemory(MemoryModuleType.HOME);

            if(homeMemory.isPresent()){
                nobleEntity.setSleepingPos(homeMemory.get().pos());
                nobleEntity.setShouldRest(true);
            }

            Optional<GlobalPos> meetingMemory = villager.getBrain().getMemory(MemoryModuleType.MEETING_POINT);
            if(meetingMemory.isPresent()){
                nobleEntity.setHoldPos(Vec3.atCenterOf(meetingMemory.get().pos()));

            }

            villager.level().addFreshEntity(nobleEntity);
            if(RecruitsServerConfig.RecruitTablesPOIReleasing.get()) villager.releasePoi(MemoryModuleType.JOB_SITE);
            villager.releasePoi(MemoryModuleType.HOME);
            villager.releasePoi(MemoryModuleType.MEETING_POINT);
            villager.discard();
        }
    }

    public static void createHiredRecruitFromVillager(ServerLevel serverLevel, Villager villager, EntityType<? extends AbstractRecruitEntity> recruitType, Player player, RecruitsGroup group) {
        createHiredRecruitFromVillagerInternal(serverLevel, villager, recruitType, player, group, null);
    }

    public static boolean createHiredRecruitFromVillager(ServerLevel serverLevel, Villager villager, EntityType<?> recruitType, Player player, RecruitsGroup group, int purchasePrice) {
        return createHiredRecruitFromVillagerInternal(serverLevel, villager, recruitType, player, group, purchasePrice);
    }

    private static boolean createHiredRecruitFromVillagerInternal(ServerLevel serverLevel, Villager villager, EntityType<?> recruitType, Player player, RecruitsGroup group, Integer purchasePrice) {
        if (serverLevel == null || villager == null || !villager.isAlive() || player == null || group == null
                || villager.level() != serverLevel || player.level() != serverLevel || recruitType == null) return false;

        Entity created = recruitType.create(serverLevel, EntitySpawnReason.CONVERSION);
        if (!(created instanceof AbstractRecruitEntity abstractRecruit)) return false;

        abstractRecruit.initSpawn();
        AbstractRecruitEntity.applyVariantFromVillager(abstractRecruit, villager);
        Component name = villager.getCustomName();
        if (name != null && !name.getString().isEmpty()) abstractRecruit.setCustomName(name);

        boolean hired = purchasePrice == null
                ? CommandEvents.handleRecruiting(player, group, abstractRecruit, false)
                : CommandEvents.handleRecruiting(player, group, abstractRecruit, false, purchasePrice);
        if (!hired) return false;

        abstractRecruit.copyPosition(villager);
        abstractRecruit.setFollowState(1);
        for (ItemStack itemStack : villager.getInventory().items) abstractRecruit.getInventory().addItem(itemStack);
        abstractRecruit.setGroupUUID(group.getUUID());
        serverLevel.addFreshEntity(abstractRecruit);

        if (abstractRecruit instanceof ICompanion companion) {
            for (int i = 0; i < 4; i++) {
                abstractRecruit.addXp(RecruitsServerConfig.RecruitsMaxXpForLevelUp.get());
                abstractRecruit.checkLevel();
            }
            companion.applyRecruitValues(abstractRecruit);
        }

        if (RecruitsServerConfig.RecruitTablesPOIReleasing.get()) villager.releasePoi(MemoryModuleType.JOB_SITE);
        villager.releasePoi(MemoryModuleType.HOME);
        villager.releasePoi(MemoryModuleType.MEETING_POINT);
        villager.discard();
        return true;
    }

    public static void spawnHiredRecruit(ServerLevel serverLevel, EntityType<? extends AbstractRecruitEntity> recruitType, Player player, RecruitsGroup group) {
        spawnHiredRecruitInternal(serverLevel, recruitType, player, group, null);
    }

    public static boolean spawnHiredRecruit(ServerLevel serverLevel, EntityType<?> recruitType, Player player, RecruitsGroup group, int purchasePrice) {
        return spawnHiredRecruitInternal(serverLevel, recruitType, player, group, purchasePrice);
    }

    private static boolean spawnHiredRecruitInternal(ServerLevel serverLevel, EntityType<?> recruitType, Player player, RecruitsGroup group, Integer purchasePrice) {
        if (serverLevel == null || player == null || group == null || player.level() != serverLevel || recruitType == null) return false;

        Entity created = recruitType.create(serverLevel, EntitySpawnReason.CONVERSION);
        if (!(created instanceof AbstractRecruitEntity abstractRecruit)) return false;

        abstractRecruit.initSpawn();
        boolean hired = purchasePrice == null
                ? CommandEvents.handleRecruiting(player, group, abstractRecruit, false)
                : CommandEvents.handleRecruiting(player, group, abstractRecruit, false, purchasePrice);
        if (!hired) return false;

        abstractRecruit.copyPosition(player);
        abstractRecruit.setFollowState(1);
        abstractRecruit.setGroupUUID(group.getUUID());
        serverLevel.addFreshEntity(abstractRecruit);

        if (abstractRecruit instanceof ICompanion companion) {
            for (int i = 0; i < 4; i++) {
                abstractRecruit.addXp(RecruitsServerConfig.RecruitsMaxXpForLevelUp.get());
                abstractRecruit.checkLevel();
            }
            companion.applyRecruitValues(abstractRecruit);
        }
        return true;
    }


    private static void createRecruitIronGolem(LivingEntity entity){
        RecruitEntity recruit = ModEntityTypes.RECRUIT.get().create(entity.level(), EntitySpawnReason.CONVERSION);
        IronGolem villager = (IronGolem) entity;
        recruit.copyPosition(villager);

        recruit.initSpawn();

        villager.remove(Entity.RemovalReason.DISCARDED);
        recruit.getInventory().setItem(8, Items.BREAD.getDefaultInstance());
        villager.remove(Entity.RemovalReason.DISCARDED);
        villager.level().addFreshEntity(recruit);
    }

    private void createRecruitShieldmanIronGolem(LivingEntity entity){
        RecruitShieldmanEntity recruitShieldman = ModEntityTypes.RECRUIT_SHIELDMAN.get().create(entity.level(), EntitySpawnReason.CONVERSION);
        IronGolem villager = (IronGolem) entity;
        recruitShieldman.copyPosition(villager);

        recruitShieldman.initSpawn();

        recruitShieldman.getInventory().setItem(8, Items.BREAD.getDefaultInstance());
        villager.remove(Entity.RemovalReason.DISCARDED);
        villager.level().addFreshEntity(recruitShieldman);
    }

    private static void createBowmanIronGolem(LivingEntity entity){
        BowmanEntity bowman = ModEntityTypes.BOWMAN.get().create(entity.level(), EntitySpawnReason.CONVERSION);
        IronGolem villager = (IronGolem) entity;
        bowman.copyPosition(villager);

        bowman.initSpawn();

        bowman.getInventory().setItem(8, Items.BREAD.getDefaultInstance());
        villager.remove(Entity.RemovalReason.DISCARDED);
        villager.level().addFreshEntity(bowman);
    }

    private static void createCrossbowmanIronGolem(LivingEntity entity){
        CrossBowmanEntity crossBowmanEntity = ModEntityTypes.CROSSBOWMAN.get().create(entity.level(), EntitySpawnReason.CONVERSION);
        IronGolem villager = (IronGolem) entity;
        crossBowmanEntity.copyPosition(villager);

        crossBowmanEntity.initSpawn();

        crossBowmanEntity.getInventory().setItem(8, Items.BREAD.getDefaultInstance());
        villager.remove(Entity.RemovalReason.DISCARDED);
        villager.level().addFreshEntity(crossBowmanEntity);
    }

    private static void spawnSmallGuardRecruits(BlockPos upPos, ServerLevel world, Random random) {
        RecruitEntity guardLeader = createGuardLeader(upPos, "Village Guard Leader", world, random);

        createGuardRecruit(upPos, guardLeader, "Village Guard", world, random);
        createGuardRecruit(upPos, guardLeader, "Village Guard", world, random);
        createGuardShieldman(upPos, guardLeader, "Village Guard", world, random);
        createGuardBowman(upPos, guardLeader, world, random);
    }

    private static void spawnMediumGuardRecruits(BlockPos upPos, ServerLevel world, Random random) {
        RecruitEntity guardLeader = createGuardLeader(upPos, "Village Guard Leader", world, random);

        createGuardShieldman(upPos, guardLeader, "Village Guard", world, random);
        createGuardShieldman(upPos, guardLeader, "Village Guard", world, random);
        createGuardBowman(upPos, guardLeader, world, random);
        createGuardBowman(upPos, guardLeader, world, random);
        createPatrolCrossbowman(upPos, guardLeader, world, random);
        createPatrolCrossbowman(upPos, guardLeader, world, random);

        createGuardHorseman(upPos, guardLeader, "Village Guard", world, random);
        createGuardNomad(upPos, guardLeader, "Village Guard", world, random);
    }

    private static void spawnLargeGuardRecruits(BlockPos upPos, ServerLevel world, Random random) {
        RecruitEntity guardLeader = createGuardLeader(upPos, "Village Guard Leader", world, random);

        createGuardRecruit(upPos, guardLeader, "Village Guard", world, random);
        createGuardRecruit(upPos, guardLeader, "Village Guard", world, random);
        createGuardShieldman(upPos, guardLeader, "Village Guard", world, random);
        createGuardShieldman(upPos, guardLeader, "Village Guard", world, random);
        createGuardShieldman(upPos, guardLeader, "Village Guard", world, random);
        createGuardBowman(upPos, guardLeader, world, random);
        createGuardBowman(upPos, guardLeader, world, random);
        createGuardBowman(upPos, guardLeader, world, random);
        createPatrolCrossbowman(upPos, guardLeader, world, random);
        createPatrolCrossbowman(upPos, guardLeader, world, random);
        createPatrolCrossbowman(upPos, guardLeader, world, random);

        createGuardHorseman(upPos, guardLeader, "Village Guard", world, random);
        createGuardNomad(upPos, guardLeader, "Village Guard", world, random);
        createGuardHorseman(upPos, guardLeader, "Village Guard", world, random);
        createGuardNomad(upPos, guardLeader, "Village Guard", world, random);

    }

    public static RecruitEntity createGuardLeader(BlockPos upPos, String name, ServerLevel world, Random random){
        RecruitEntity patrolLeader = ModEntityTypes.RECRUIT.get().create(world, EntitySpawnReason.PATROL);
        patrolLeader.setPos(upPos.getX() + 0.5D, upPos.getY() + 0.5D, upPos.getZ() + 0.5D);
        patrolLeader.setYRot(random.nextFloat() * 360 - 180F);
        patrolLeader.setXRot(0.0F);
        patrolLeader.finalizeSpawn(world, world.getCurrentDifficultyAt(upPos), EntitySpawnReason.PATROL, null);
        setGuardLeaderEquipment(patrolLeader);
        patrolLeader.setPersistenceRequired();

        patrolLeader.setXpLevel(1 + random.nextInt(2));
        patrolLeader.addLevelBuffsForLevel(patrolLeader.getXpLevel());
        patrolLeader.setHunger(100);
        patrolLeader.setMoral(100);
        patrolLeader.setCost(45);
        patrolLeader.setXp(random.nextInt(200));
        patrolLeader.setCustomName(Component.literal(name));

        patrolLeader.setProtectUUID(Optional.of(patrolLeader.getUUID()));

        world.addFreshEntity(patrolLeader);
        return patrolLeader;
    }


    public static void setGuardLeaderEquipment(RecruitEntity recruit) {
        Random random = new Random();
        recruit.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
        recruit.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        recruit.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        recruit.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));

        int j = random.nextInt(10);
        ItemStack item = new ItemStack(Items.EMERALD);
        item.setCount(8 + j);
        recruit.inventory.setItem(8, item);

        recruit.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        recruit.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));

        int k = random.nextInt(8);
        ItemStack food;
        switch(k) {
            default -> food = new ItemStack(Items.BREAD);
            case 1 -> food = new ItemStack(Items.COOKED_BEEF);
            case 2 -> food = new ItemStack(Items.COOKED_CHICKEN);
            case 3 -> food = new ItemStack(Items.COOKED_MUTTON);
        }
        food.setCount(32 + k);
        recruit.inventory.setItem(7, food);
    }

    private static void createGuardRecruit(BlockPos upPos, RecruitEntity patrolLeader, String name, ServerLevel world, Random random) {
        RecruitEntity recruitEntity = ModEntityTypes.RECRUIT.get().create(world, EntitySpawnReason.PATROL);
        recruitEntity.setPos(upPos.getX() + 0.5D, upPos.getY() + 0.5D, upPos.getZ() + 0.5D);
        recruitEntity.setYRot(random.nextFloat() * 360 - 180F);
        recruitEntity.setXRot(0.0F);
        recruitEntity.finalizeSpawn(world, world.getCurrentDifficultyAt(upPos), EntitySpawnReason.PATROL, null);
        recruitEntity.setPersistenceRequired();
        recruitEntity.setEquipment();
        recruitEntity.setXpLevel(1 + random.nextInt(2));
        recruitEntity.addLevelBuffsForLevel(recruitEntity.getXpLevel());
        recruitEntity.setHunger(80);
        recruitEntity.setMoral(65);
        recruitEntity.setCost(10);
        recruitEntity.setProtectUUID(Optional.of(patrolLeader.getUUID()));
        recruitEntity.setShouldProtect(true);
        recruitEntity.setXp(random.nextInt(80));

        recruitEntity.setCustomName(Component.literal(name));


        world.addFreshEntity(recruitEntity);
        //Main.LOGGER.debug("SpawnPatrol: patrol spawned");
    }

    private static void createGuardBowman(BlockPos upPos, RecruitEntity patrolLeader, ServerLevel world, Random random) {
        BowmanEntity bowman = ModEntityTypes.BOWMAN.get().create(world, EntitySpawnReason.PATROL);
        bowman.setPos(upPos.getX() + 0.5D, upPos.getY() + 0.5D, upPos.getZ() + 0.5D);
        bowman.setYRot(random.nextFloat() * 360 - 180F);
        bowman.setXRot(0.0F);
        bowman.finalizeSpawn(world, world.getCurrentDifficultyAt(upPos), EntitySpawnReason.PATROL, null);
        bowman.setEquipment();
        bowman.setPersistenceRequired();

        bowman.setXpLevel(1 + random.nextInt(2));
        bowman.addLevelBuffsForLevel(bowman.getXpLevel());
        bowman.setHunger(80);
        bowman.setMoral(65);
        bowman.setCost(16);
        bowman.setProtectUUID(Optional.of(patrolLeader.getUUID()));
        bowman.setShouldProtect(true);
        bowman.setXp(random.nextInt(120));

        bowman.setCustomName(Component.literal("Village Guard"));

        world.addFreshEntity(bowman);
    }

    private static void createGuardShieldman(BlockPos upPos, RecruitEntity patrolLeader, String name, ServerLevel world, Random random) {
        RecruitShieldmanEntity shieldmanEntity = ModEntityTypes.RECRUIT_SHIELDMAN.get().create(world, EntitySpawnReason.PATROL);
        shieldmanEntity.setPos(upPos.getX() + 0.5D, upPos.getY() + 0.5D, upPos.getZ() + 0.5D);
        shieldmanEntity.setYRot(random.nextFloat() * 360 - 180F);
        shieldmanEntity.setXRot(0.0F);
        shieldmanEntity.finalizeSpawn(world, world.getCurrentDifficultyAt(upPos), EntitySpawnReason.PATROL, null);
        shieldmanEntity.setEquipment();
        shieldmanEntity.setPersistenceRequired();

        shieldmanEntity.setXpLevel(1 + random.nextInt(2));
        shieldmanEntity.addLevelBuffsForLevel(shieldmanEntity.getXpLevel());
        shieldmanEntity.setHunger(80);
        shieldmanEntity.setMoral(65);
        shieldmanEntity.setCost(24);
        shieldmanEntity.setProtectUUID(Optional.of(patrolLeader.getUUID()));
        shieldmanEntity.setShouldProtect(true);
        shieldmanEntity.setXp(random.nextInt(120));

        shieldmanEntity.setCustomName(Component.literal(name));

        world.addFreshEntity(shieldmanEntity);
    }

    private static void createGuardHorseman(BlockPos upPos, RecruitEntity patrolLeader, String name, ServerLevel world, Random random) {
        HorsemanEntity horseman = ModEntityTypes.HORSEMAN.get().create(world, EntitySpawnReason.PATROL);
        horseman.setPos(upPos.getX() + 0.5D, upPos.getY() + 0.5D, upPos.getZ() + 0.5D);
        horseman.setYRot(random.nextFloat() * 360 - 180F);
        horseman.setXRot(0.0F);
        horseman.finalizeSpawn(world, world.getCurrentDifficultyAt(upPos), EntitySpawnReason.PATROL, null);
        horseman.setEquipment();
        horseman.setPersistenceRequired();

        horseman.setXpLevel(1 + random.nextInt(2));
        horseman.addLevelBuffsForLevel(horseman.getXpLevel());
        horseman.setHunger(80);
        horseman.setMoral(75);
        horseman.setCost(20);
        horseman.setProtectUUID(Optional.of(patrolLeader.getUUID()));
        horseman.setShouldProtect(true);
        horseman.setXp(random.nextInt(120));

        horseman.setCustomName(Component.literal(name));

        world.addFreshEntity(horseman);
    }

    private static void createGuardNomad(BlockPos upPos, RecruitEntity patrolLeader, String name, ServerLevel world, Random random) {
        NomadEntity nomad = ModEntityTypes.NOMAD.get().create(world, EntitySpawnReason.PATROL);
        nomad.setPos(upPos.getX() + 0.5D, upPos.getY() + 0.5D, upPos.getZ() + 0.5D);
        nomad.setYRot(random.nextFloat() * 360 - 180F);
        nomad.setXRot(0.0F);
        nomad.finalizeSpawn(world, world.getCurrentDifficultyAt(upPos), EntitySpawnReason.PATROL, null);
        nomad.setEquipment();
        nomad.setPersistenceRequired();

        nomad.setXpLevel(1 + random.nextInt(2));
        nomad.addLevelBuffsForLevel(nomad.getXpLevel());
        nomad.setHunger(80);
        nomad.setMoral(75);
        nomad.setCost(25);
        nomad.setProtectUUID(Optional.of(patrolLeader.getUUID()));
        nomad.setShouldProtect(true);
        nomad.setXp(random.nextInt(120));

        nomad.setCustomName(Component.literal(name));

        world.addFreshEntity(nomad);
    }

    private static void createPatrolCrossbowman(BlockPos upPos, RecruitEntity patrolLeader, ServerLevel world, Random random) {
        CrossBowmanEntity crossBowman = ModEntityTypes.CROSSBOWMAN.get().create(world, EntitySpawnReason.PATROL);
        crossBowman.setPos(upPos.getX() + 0.5D, upPos.getY() + 0.5D, upPos.getZ() + 0.5D);
        crossBowman.setYRot(random.nextFloat() * 360 - 180F);
        crossBowman.setXRot(0.0F);
        crossBowman.finalizeSpawn(world, world.getCurrentDifficultyAt(upPos), EntitySpawnReason.PATROL, null);
        crossBowman.setEquipment();
        crossBowman.setPersistenceRequired();

        crossBowman.setXpLevel(1 + random.nextInt(3));
        crossBowman.addLevelBuffsForLevel(crossBowman.getXpLevel());
        crossBowman.setHunger(80);
        crossBowman.setMoral(65);
        crossBowman.setCost(32);
        crossBowman.setProtectUUID(Optional.of(patrolLeader.getUUID()));
        crossBowman.setShouldProtect(true);
        crossBowman.setXp(random.nextInt(120));

        crossBowman.setCustomName(Component.literal("Village Guard"));

        world.addFreshEntity(crossBowman);
    }

}