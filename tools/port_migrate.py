from pathlib import Path
import re

ROOT = Path("src/main/java")
changes = 0

def transform(text: str) -> str:
    global changes
    original = text

    replacements = {
        "net.minecraftforge.common.ForgeConfigSpec": "net.neoforged.neoforge.common.ModConfigSpec",
        "net.minecraftforge.fml.common.Mod": "net.neoforged.fml.common.Mod",
        "net.minecraftforge.fml.config.ModConfig": "net.neoforged.fml.config.ModConfig",
        "net.minecraftforge.fml.ModList": "net.neoforged.fml.ModList",
        "net.minecraftforge.fml.loading.FMLEnvironment": "net.neoforged.fml.loading.FMLEnvironment",
        "net.minecraftforge.api.distmarker.Dist": "net.neoforged.api.distmarker.Dist",
        "net.minecraftforge.eventbus.api.SubscribeEvent": "net.neoforged.bus.api.SubscribeEvent",
        "net.minecraftforge.event.": "net.neoforged.neoforge.event.",
        "net.minecraftforge.registries.ForgeRegistries": "net.neoforged.neoforge.registries.NeoForgeRegistries",
        "net.minecraftforge.network.PacketDistributor": "net.neoforged.neoforge.network.PacketDistributor",
        "net.minecraft.world.entity.MobSpawnType": "net.minecraft.world.entity.EntitySpawnReason",
        "net.minecraft.world.entity.npc.Villager;": "net.minecraft.world.entity.npc.villager.Villager;",
        "net.minecraft.world.entity.npc.VillagerData;": "net.minecraft.world.entity.npc.villager.VillagerData;",
        "net.minecraft.world.entity.npc.VillagerProfession;": "net.minecraft.world.entity.npc.villager.VillagerProfession;",
        "net.minecraft.world.entity.npc.VillagerTrades;": "net.minecraft.world.item.trading.VillagerTrades;",
        "net.minecraft.world.level.block.FarmBlock": "net.minecraft.world.level.block.FarmlandBlock",
        "net.minecraft.world.item.armortrim.ArmorTrim": "net.minecraft.world.item.equipment.trim.ArmorTrim",
        "net.neoforged.neoforge.event.entity.living.LivingAttackEvent": "net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent"
    }
    for old, new in replacements.items():
        text = text.replace(old, new)

    # NeoForge uses explicit Post tick events instead of TickEvent phases.
    if "import TickEvent;" in text or "TickEvent.ServerTickEvent" in text:
        text = text.replace("import net.minecraftforge.event.TickEvent;",
                            "import net.neoforged.neoforge.event.tick.ServerTickEvent;")
        text = text.replace("import net.neoforged.neoforge.event.TickEvent;",
                            "import net.neoforged.neoforge.event.tick.ServerTickEvent;")
        text = text.replace("TickEvent.ServerTickEvent", "ServerTickEvent.Post")
        text = re.sub(
            r"\s*if\s*\(event\.phase\s*!=\s*TickEvent\.Phase\.END\)\s*\{\s*return;\s*\}",
            "",
            text
        )
        text = text.replace("TickEvent.Phase.END", "ServerTickEvent.Post")

    text = text.replace("@Mod.EventBusSubscriber", "@EventBusSubscriber")
    text = text.replace("Mod.EventBusSubscriber.Bus.FORGE", "")
    text = text.replace("Mod.EventBusSubscriber.Bus.MOD", "")
    text = text.replace("FMLEnvironment.dist", "FMLEnvironment.getDist()")

    if "@EventBusSubscriber" in text and "import net.neoforged.fml.common.EventBusSubscriber;" not in text:
        match = re.search(r"^package [^;]+;\s*", text, flags=re.M)
        if match:
            text = text[:match.end()] + "\nimport net.neoforged.fml.common.EventBusSubscriber;\n" + text[match.end():]

    if text != original:
        changes += 1
    return text

for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    converted = transform(source)
    if converted != source:
        path.write_text(converted, encoding="utf-8")



# Cross-cutting vanilla API moves in 26.2.
for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    before = source

    # Built-in registries are now the single source of vanilla item/entity/block ids.
    for old, new in {
        "NeoForgeRegistries.ITEMS": "BuiltInRegistries.ITEM",
        "NeoForgeRegistries.ENTITY_TYPES": "BuiltInRegistries.ENTITY_TYPE",
        "NeoForgeRegistries.BLOCKS": "BuiltInRegistries.BLOCK",
        "NeoForgeRegistries.SOUND_EVENTS": "BuiltInRegistries.SOUND_EVENT",
    }.items():
        source = source.replace(old, new)
    # Only registry lookups changed from getValue to get; Map.Entry#getValue is unchanged.
    source = re.sub(r"(BuiltInRegistries\\.(?:ITEM|ENTITY_TYPE|BLOCK|SOUND_EVENT))\\.getValue\\(", r"\\1.get(", source)

    if "BuiltInRegistries." in source and "import net.minecraft.core.registries.BuiltInRegistries;" not in source:
        match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if match:
            source = source[:match.end()] + "\nimport net.minecraft.core.registries.BuiltInRegistries;\n" + source[match.end():]

    # Entity / server-player API method names.
    source = source.replace(".serverLevel()", ".level()")
    source = re.sub(r"\.isClientSide\b(?!\s*\()", ".isClientSide()", source)
    source = re.sub(r"\.isNight\(\)", "((\\g<0>) )", source) if False else source

    # 26.2 renamed Mob's home restriction API.
    source = source.replace(".restrictTo(", ".setHomeTo(")
    source = source.replace(".hasRestriction()", ".hasHome()")
    source = source.replace(".getRestrictCenter()", ".getHomePosition()")
    source = source.replace(".getRestrictRadius()", ".getHomeRadius()")
    source = source.replace(".clearRestriction()", ".clearHome()")

    # ChunkPos is a record; packing, unpacking and BlockPos conversion use new helpers.
    source = source.replace("ChunkPos.asLong(", "ChunkPos.pack(")
    source = re.sub(r"new ChunkPos\(([\w.]+\.getCenterPos\(\))\)", r"ChunkPos.containing(\1)", source)

    # BreakBlockEvent was split out from the BlockEvent family.
    source = source.replace("BlockEvent.BreakEvent", "BreakBlockEvent")
    if "BreakBlockEvent" in source and "import net.neoforged.neoforge.event.level.block.BreakBlockEvent;" not in source:
        match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if match:
            source = source[:match.end()] + "\nimport net.neoforged.neoforge.event.level.block.BreakBlockEvent;\n" + source[match.end():]

    # Chat events are sealed records with named variants in 26.2.
    source = source.replace("new ClickEvent(ClickEvent.Action.RUN_COMMAND, ",
                            "new ClickEvent.RunCommand(")
    source = source.replace("new HoverEvent(HoverEvent.Action.SHOW_TEXT, (Object)",
                            "new HoverEvent.ShowText(")

    # FarmBlock is now FarmlandBlock.
    source = source.replace("FarmBlock.", "FarmlandBlock.")

    if source != before:
        path.write_text(source, encoding="utf-8")
        changes += 1

# Minecraft 26.2 renamed ResourceLocation to Identifier.
for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    converted = source.replace("ResourceLocation", "Identifier")
    converted = re.sub(r"\b(?:Neo)*ForgeRegistries\b", "NeoForgeRegistries", converted)
    converted = re.sub(r"\bnew Identifier\(([^,()]+),\s*([^()]+)\)",
                       r"Identifier.fromNamespaceAndPath(\1, \2)", converted)
    converted = re.sub(r"\bnew Identifier\(([^()]+)\)",
                       r"Identifier.parse(\1)", converted)
    if converted != source:
        path.write_text(converted, encoding="utf-8")
        changes += 1

# Replace the old Forge SimpleChannel transport with NeoForge CustomPacketPayloads.
payloads = {
    "DefendWarMessage": ("defend_war", "server"),
    "HireFromScreenMessage": ("hire_from_screen", "server"),
    "RequestRelationsMessage": ("request_relations", "server"),
    "RequestVillageDataMessage": ("request_village_data", "server"),
    "RequestWarMessage": ("request_war", "server"),
    "OpenGuideMessage": ("open_guide", "client"),
    "OpenRelationsMessage": ("open_relations", "client"),
    "OpenVillageScreenMessage": ("open_village_screen", "client"),
    "VillageMarkersMessage": ("village_markers", "client"),
}
for name, (packet_id, direction) in payloads.items():
    path = ROOT / "com/diego/recruitsvillages/network" / f"{name}.java"
    source = path.read_text(encoding="utf-8")
    if "implements CustomPacketPayload" not in source:
        source = source.replace(f"public class {name} {{",
                                f"public class {name} implements CustomPacketPayload {{")
        source = source.replace(f"public final class {name} {{",
                                f"public final class {name} implements CustomPacketPayload {{")
    # Always relocate these declarations immediately inside the outer class.
    fields = re.compile(
        rf"(?ms)^\s*public static final CustomPacketPayload\.Type<{name}> TYPE\s*=.*?;\s*"
        rf"public static final StreamCodec<RegistryFriendlyByteBuf, {name}> STREAM_CODEC\s*=.*?;\s*"
    )
    source = fields.sub("", source, count=1)
    decl = f'''
    public static final CustomPacketPayload.Type<{name}> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "{packet_id}"));
    public static final StreamCodec<RegistryFriendlyByteBuf, {name}> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), {name}::decode);
'''
    class_match = re.search(rf"public\s+(?:final\s+)?class\s+{name}\b[^{{]*{{", source)
    if class_match is None:
        raise RuntimeError(f"Could not locate outer class declaration for {name}")
    source = source[:class_match.end()] + decl + source[class_match.end():]

    # Handler context is supplied directly by NeoForge's payload API.
    source = re.sub(
        rf"public static void handle\(({name} \w+), Supplier<NetworkEvent\.Context> \w+\)",
        rf"public static void handle(\1, IPayloadContext ctx)",
        source
    )
    source = re.sub(
        r"^\s*NetworkEvent\.Context ctx = ctxSupplier\.get\(\);\s*\n",
        "",
        source,
        flags=re.M
    )
    source = source.replace("ctx.get().enqueueWork(", "ctx.enqueueWork(")
    source = source.replace("ctx.getSender()", "(ServerPlayer) ctx.player()")
    source = source.replace("((NetworkEvent.Context)ctx.get()).getSender()", "(ServerPlayer) ctx.player()")
    source = re.sub(r"^\s*ctx\.setPacketHandled\(true\);\s*$", "", source, flags=re.M)
    source = re.sub(r"^\s*ctx\.get\(\)\.setPacketHandled\(true\);\s*$", "", source, flags=re.M)
    source = source.replace("import net.minecraftforge.network.NetworkEvent;", "import net.neoforged.neoforge.network.handling.IPayloadContext;")
    source = source.replace("import java.util.function.Supplier;", "")
    for imp in (
        "import net.minecraft.network.protocol.common.custom.CustomPacketPayload;",
        "import net.minecraft.network.RegistryFriendlyByteBuf;",
        "import net.minecraft.network.codec.StreamCodec;",
        "import net.minecraft.resources.Identifier;",
    ):
        if imp not in source:
            source = source.replace("\npublic ", "\n" + imp + "\n\npublic ", 1)
    if f"Type<? extends CustomPacketPayload> type()" not in source:
        pos = source.rfind("}")
        method = f'''
    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {{
        return TYPE;
    }}
'''
        source = source[:pos] + method + source[pos:]
    path.write_text(source, encoding="utf-8")
    changes += 1

# Replace old direct channel sends in the recovered sources.
for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    before = source
    source = re.sub(
        r"RVNetwork\.CHANNEL\.send\(PacketDistributor\.PLAYER\.with\(\(\) -> ([A-Za-z_]\w*)\),\s*\(Object\)(.*?)\);",
        r"RVNetwork.sendTo(\1, \2);",
        source,
        flags=re.S
    )
    source = re.sub(
        r"RVNetwork\.CHANNEL\.send\(PacketDistributor\.ALL\.noArg\(\),\s*(.*?)\);",
        r"RVNetwork.sendToAll(\1);",
        source,
        flags=re.S
    )
    source = re.sub(r"RVNetwork\.CHANNEL\.sendToServer\((.*?)\);",
                    r"ClientPacketDistributor.sendToServer(\1);", source, flags=re.S)
    if "ClientPacketDistributor.sendToServer" in source and "import net.neoforged.neoforge.client.network.ClientPacketDistributor;" not in source:
        source = source.replace("\npublic ", "\nimport net.neoforged.neoforge.client.network.ClientPacketDistributor;\n\npublic ", 1)
    if source != before:
        path.write_text(source, encoding="utf-8")
        changes += 1


# 26.2 GUI rendering is extracted into GuiGraphicsExtractor / GuiRenderState.
for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    if "GuiGraphics" not in source:
        continue
    before = source
    source = source.replace("net.minecraft.client.gui.GuiGraphics;", "net.minecraft.client.gui.GuiGraphicsExtractor;")
    source = re.sub(r"\bGuiGraphics\b", "GuiGraphicsExtractor", source)
    source = re.sub(r"\bGuiGraphicsExtractor(?:Extractor)+\b", "GuiGraphicsExtractor", source)
    source = source.replace("drawCenteredString(", "centeredText(")
    source = source.replace("drawString(", "text(")
    source = source.replace(".renderItemDecorations(", ".itemDecorations(")
    source = source.replace(".renderItem(", ".item(")

    # Screen and Renderable now expose extractRenderState rather than render.
    source = re.sub(
        r"public void render\(GuiGraphicsExtractor (\w+), int mouseX, int mouseY, float (\w+)\)",
        r"public void extractRenderState(GuiGraphicsExtractor \1, int mouseX, int mouseY, float \2)",
        source
    )
    source = re.sub(
        r"super\.render\((\w+), mouseX, mouseY, (\w+)\)",
        r"super.extractRenderState(\1, mouseX, mouseY, \2)",
        source
    )
    # Screen background extraction is separate in 26.2.
    partial_name = "partialTick" if path.name == "GuideScreen.java" else "partial"
    source = source.replace(
        "this.renderBackground(g);",
        f"this.extractBackground(g, mouseX, mouseY, {partial_name});"
    )
    if path.name != "GuideScreen.java":
        source = source.replace("extractBackground(g, mouseX, mouseY, partialTick)",
                                "extractBackground(g, mouseX, mouseY, partial)")

    # Matrix stack is now a 2D Matrix3x2fStack.
    source = source.replace("import com.mojang.blaze3d.vertex.PoseStack;",
                            "import org.joml.Matrix3x2fStack;")
    source = source.replace("PoseStack pose = g.pose();", "Matrix3x2fStack pose = g.pose();")
    source = source.replace(".pushPose()", ".pushMatrix()").replace(".popPose()", ".popMatrix()")
    source = source.replace("g.pose().translate(0.0f, 0.0f, 400.0f);",
                            "g.nextStratum();\n        g.pose().translate(0.0f, 0.0f);")
    source = source.replace("pose.translate(0.0f, 0.0f, 400.0f);",
                            "g.nextStratum();\n        pose.translate(0.0f, 0.0f);")
    source = re.sub(r"\.translate\(([^,()]+),\s*([^,()]+),\s*[^()]+\)",
                    r".translate(\1, \2)", source)
    source = re.sub(r"\.scale\(([^,()]+),\s*([^,()]+),\s*[^()]+\)",
                    r".scale(\1, \2)", source)
    if "this.extractBackground(g," in source and "public void extractRenderState" not in source:
        source = source.replace("this.extractBackground(g,", "this.extractBackground(g,")

    if source != before:
        path.write_text(source, encoding="utf-8")
        changes += 1

# Render the map-marker texture through the 26.2 GUI textured render pipeline.
map_markers = ROOT / "com/diego/recruitsvillages/client/MapMarkers.java"
if map_markers.exists():
    source = map_markers.read_text(encoding="utf-8")
    source = source.replace("import com.mojang.blaze3d.systems.RenderSystem;\n", "")
    if "import net.minecraft.client.renderer.RenderPipelines;" not in source:
        source = source.replace("import net.minecraft.client.gui.GuiGraphicsExtractor;",
                                "import net.minecraft.client.gui.GuiGraphicsExtractor;\nimport net.minecraft.client.renderer.RenderPipelines;")
    source = source.replace("g.blit(icon,", "g.blit(RenderPipelines.GUI_TEXTURED, icon,")
    source = source.replace("            RenderSystem.enableBlend();\n", "")
    source = source.replace("            RenderSystem.disableBlend();\n", "")
    source = source.replace("            pose.translate(px, pz, 400.0);",
                            "            g.nextStratum();\n            pose.translate((float)px, (float)pz);")
    map_markers.write_text(source, encoding="utf-8")

# Client screen access moved from Minecraft to Gui.
client_hooks = ROOT / "com/diego/recruitsvillages/client/ClientHooks.java"
if client_hooks.exists():
    source = client_hooks.read_text(encoding="utf-8")
    source = source.replace("Minecraft.getInstance().screen", "Minecraft.getInstance().gui.getScreen()")
    source = source.replace("Minecraft.getInstance().setScreen(", "Minecraft.getInstance().gui.setScreen(")
    client_hooks.write_text(source, encoding="utf-8")


# Normalize GUI layer replacements from an earlier migration pass (literal escaped newline).
for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    before = source
    source = source.replace(
        r"g.pose()g.nextStratum();\n        g.pose().translate(0.0f, 0.0f);",
        "g.nextStratum();\n            g.pose().translate(0.0f, 0.0f);"
    )
    source = source.replace(
        r"g.nextStratum();\n            pose.translate((float)px, (float)pz);",
        "g.nextStratum();\n            pose.translate((float)px, (float)pz);"
    )
    source = source.replace(
        "pose.scale(iconScale * (float)scale, iconScale * (float)scale, 1.0f);",
        "pose.scale(iconScale * (float)scale, iconScale * (float)scale);"
    )
    source = source.replace("pose.scale(1.6f, 1.6f, 1.0f);",
                            "pose.scale(1.6f, 1.6f);")
    if source != before:
        path.write_text(source, encoding="utf-8")
        changes += 1


# 26.2 NBT getters return Optional; restore the old tolerant semantics with *Or helpers.
for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    before = source
    if "CompoundTag" not in source and "ListTag" not in source:
        continue

    # UUIDs were stored as four-int arrays by CompoundTag.putUUID; keep that exact NBT layout.
    source = re.sub(
        r"([\w.()]+)\.putUUID\(([^,()]+),\s*([\w.()]+)\)",
        r"\1.putIntArray(\2, UUIDUtil.uuidToIntArray(\3))",
        source
    )
    source = re.sub(
        r"([\w.()]+)\.getUUID\(([^)]+)\)",
        r"UUIDUtil.uuidFromIntArray(\1.getIntArray(\2).orElse(new int[4]))",
        source
    )
    source = re.sub(
        r"([\w.()]+)\.hasUUID\(([^)]+)\)",
        r"\1.getIntArray(\2).isPresent()",
        source
    )

    # CompoundTag's typed getters now return Optional<T>.
    source = re.sub(r"\.getList\(([^,()]+),\s*\d+\)",
                    r".getListOrEmpty(\1)", source)
    source = re.sub(r"\.getCompound\(([^)]+)\)",
                    r".getCompoundOrEmpty(\1)", source)
    source = re.sub(r"\b(\w+)\.getInt\(([^)]+)\)",
                    r"\1.getIntOr(\2, 0)", source)
    source = re.sub(r"\b(\w+)\.getLong\(([^)]+)\)",
                    r"\1.getLongOr(\2, 0L)", source)
    source = re.sub(r"\b(\w+)\.getString\(([^)]+)\)",
                    r'\1.getStringOr(\2, "")', source)
    source = re.sub(r"\b(\w+)\.getBoolean\(([^)]+)\)",
                    r"\1.getBooleanOr(\2, false)", source)
    source = re.sub(r"\b(\w+)\.getDouble\(([^)]+)\)",
                    r"\1.getDoubleOr(\2, 0.0)", source)
    source = re.sub(r"\b(\w+)\.getFloat\(([^)]+)\)",
                    r"\1.getFloatOr(\2, 0.0f)", source)
    source = re.sub(r"\.getLongArray\(([^)]+)\)(?!\.orElse)",
                    r".getLongArray(\1).orElse(new long[0])", source)
    source = re.sub(r"\.getIntArray\(([^)]+)\)(?!\.orElse|\.isPresent)",
                    r".getIntArray(\1).orElse(new int[0])", source)

    # ListTag#getCompound also returns Optional in 26.2.
    source = re.sub(r"\b(\w+)\.getCompound\((\w+)\)",
                    r"\1.getCompoundOrEmpty(\2)", source)


    # A previous pass may have added a default to an already converted Optional;
    # normalize all UUID-array reads and keep presence checks distinct from values.
    source = re.sub(
        r"\.getIntArray\(([^)]+)\)(?:\.orElse\(new int\[\d+\]\))+\.(isPresent\(\))",
        r".getIntArray(\1).\2",
        source
    )
    source = re.sub(
        r"\.getIntArray\(([^)]+)\)(?:\.orElse\(new int\[\d+\]\))+",
        r".getIntArray(\1).orElse(new int[4])",
        source
    )

    source = re.sub(
        r"\\.getLongArray\\(([^)]+)\\)(?:\\.orElse\\(new long\\[\\d+\\]\\))+",
        r".getLongArray(\\1).orElse(new long[0])",
        source
    )

    # Generic Object casts from CFR are not accepted by the new typed ListTag.
    source = source.replace(".add((Object)", ".add(")
    source = source.replace(".orElse(new int[0]).orElse(new int[4])", ".orElse(new int[4])")

    source = source.replace(".orElse(new int[0]).orElse(new int[4])", ".orElse(new int[4])")
    if "UUIDUtil." in source and "import net.minecraft.core.UUIDUtil;" not in source:
        match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if match:
            source = source[:match.end()] + "\nimport net.minecraft.core.UUIDUtil;\n" + source[match.end():]

    if source != before:
        path.write_text(source, encoding="utf-8")
        changes += 1


# Restore Map.Entry#getValue after CFR sources were accidentally rewritten by the old global registry rule.
def restore_map_entry_values(source: str) -> str:
    pattern = re.compile(r"\\bfor\\s*\\(\\s*(?:java\\.util\\.)?Map\\.Entry<[^;]*?>\\s*(\\w+)\\s*:")
    matches = list(pattern.finditer(source))
    for match in reversed(matches):
        name = match.group(1)
        body_start = source.find("{", match.end())
        if body_start < 0:
            continue
        depth = 0
        body_end = body_start
        for index in range(body_start, len(source)):
            if source[index] == "{":
                depth += 1
            elif source[index] == "}":
                depth -= 1
                if depth == 0:
                    body_end = index + 1
                    break
        block = source[body_start:body_end]
        block = re.sub(r"\\b" + re.escape(name) + r"\\.get\\(\\)", name + ".getValue()", block)
        source = source[:body_start] + block + source[body_end:]
    return source

# Normalize Optional wrappers (repeated execution of older migrations had stacked these).
for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    before = source
    source = re.sub(
        r"(\\.getLongArray\\([^)]*\\)(?:\\.orElse\\(new long\\[\\d+\\]\\))+)",
        lambda m: re.sub(r"(?:\\.orElse\\(new long\\[\\d+\\]\\))+$", ".orElse(new long[0])", m.group(1)),
        source
    )
    source = re.sub(
        r"(\\.getIntArray\\([^)]*\\)(?:\\.orElse\\(new int\\[\\d+\\]\\))+)",
        lambda m: re.sub(r"(?:\\.orElse\\(new int\\[\\d+\\]\\))+$", ".orElse(new int[4])", m.group(1)),
        source
    )
    source = restore_map_entry_values(source)
    if source != before:
        path.write_text(source, encoding="utf-8")
        changes += 1

# Restore Brigadier argument parsing: these methods are not NBT getters.
command_file = ROOT / "com/diego/recruitsvillages/command/RecruitsVillagesCommands.java"
if command_file.exists():
    source = command_file.read_text(encoding="utf-8")
    before = source
    source = re.sub(
        r'StringArgumentType\.getStringOr\(\(CommandContext, ""\)(\w+), \(String\)"([^"]+)"\)',
        r'StringArgumentType.getString((CommandContext)\1, (String)"\2")',
        source
    )
    source = re.sub(
        r'StringArgumentType\.getStringOr\((\w+), \(String, ""\)"([^"]+)"\)',
        r'StringArgumentType.getString(\1, (String)"\2")',
        source
    )
    if source != before:
        command_file.write_text(source, encoding="utf-8")
        changes += 1

# SavedData is codec-backed in 26.2; codec maps the same historical NBT representation.
saved = ROOT / "com/diego/recruitsvillages/data/LivingVillagesSavedData.java"
if saved.exists():
    source = saved.read_text(encoding="utf-8")
    if "private static final SavedDataType<LivingVillagesSavedData> DATA_TYPE" not in source:
        source = source.replace(
            "import net.minecraft.server.level.ServerLevel;",
            "import net.minecraft.server.level.ServerLevel;\n"
            "import net.minecraft.resources.Identifier;\n"
            "import net.minecraft.world.level.saveddata.SavedDataType;"
        )
        source = source.replace(
            '    public static final int CURRENT_DATA_VERSION = 2;',
            '''    public static final int CURRENT_DATA_VERSION = 2;
    private static final SavedDataType<LivingVillagesSavedData> DATA_TYPE = new SavedDataType<>(
            Identifier.withDefaultNamespace(DATA_NAME),
            LivingVillagesSavedData::new,
            CompoundTag.CODEC.xmap(
                    LivingVillagesSavedData::load,
                    data -> data.save(new CompoundTag())
            )
    );'''
        )
        source = source.replace(
            "return (LivingVillagesSavedData)overworld.getDataStorage().computeIfAbsent(LivingVillagesSavedData::load, LivingVillagesSavedData::new, DATA_NAME);",
            "return overworld.getDataStorage().computeIfAbsent(DATA_TYPE);"
        )
        saved.write_text(source, encoding="utf-8")
        changes += 1

print(f"NeoForge package migration updated {changes} Java source files.")
