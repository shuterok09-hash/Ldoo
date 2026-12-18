from pathlib import Path
import json
import re
import sys

# The same idempotent migration passes can target either mod source tree.
ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("src/main/java")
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
    source = re.sub(r"(BuiltInRegistries\.(?:ITEM|ENTITY_TYPE|BLOCK|SOUND_EVENT))\.getValue\(", r"\1.get(", source)

    if "BuiltInRegistries." in source and "import net.minecraft.core.registries.BuiltInRegistries;" not in source:
        match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if match:
            source = source[:match.end()] + "\nimport net.minecraft.core.registries.BuiltInRegistries;\n" + source[match.end():]

    # Entity / server-player API method names.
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
    if not path.exists():
        continue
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
    source = source.replace("import net.neoforged.neoforge.network.ClientPacketDistributor;\n", "")
    if "ClientPacketDistributor.sendToServer" in source and "import net.neoforged.neoforge.client.network.ClientPacketDistributor;" not in source:
        package_match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if package_match:
            source = (source[:package_match.end()]
                      + "\nimport net.neoforged.neoforge.client.network.ClientPacketDistributor;\n"
                      + source[package_match.end():])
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
    # Only migrate CompoundTag variables. ValueInput has the same getter names but
    # intentionally returns Optional<T>; changing those calls to *Or breaks presence checks.
    value_input_vars = set(re.findall(r"\bValueInput\s+(\w+)", source))
    typed_getters = (
        ("getInt", "getIntOr", "0"),
        ("getLong", "getLongOr", "0L"),
        ("getString", "getStringOr", '""'),
        ("getBoolean", "getBooleanOr", "false"),
        ("getDouble", "getDoubleOr", "0.0"),
        ("getFloat", "getFloatOr", "0.0f"),
    )
    for getter, fallback_getter, fallback in typed_getters:
        source = re.sub(
            rf"\b(\w+)\.{getter}\(([^)]+)\)",
            lambda match, getter=fallback_getter, fallback=fallback:
                match.group(0) if match.group(1) in value_input_vars
                else f"{match.group(1)}.{getter}({match.group(2)}, {fallback})",
            source,
        )
    source = re.sub(
        r"\b(\w+)\.getLongArray\(([^)]+)\)(?!\.orElse|\.isPresent|\.ifPresent)",
        lambda match: match.group(0) if match.group(1) in value_input_vars
        else f"{match.group(1)}.getLongArray({match.group(2)}).orElse(new long[0])",
        source,
    )
    source = re.sub(
        r"\b(\w+)\.getIntArray\(([^)]+)\)(?!\.orElse|\.isPresent|\.ifPresent)",
        lambda match: match.group(0) if match.group(1) in value_input_vars
        else f"{match.group(1)}.getIntArray({match.group(2)}).orElse(new int[0])",
        source,
    )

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
    pattern = re.compile(r"\bfor\s*\(\s*(?:java\.util\.)?Map\.Entry<[^;]*?>\s*(\w+)\s*:")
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
        block = re.sub(r"\b" + re.escape(name) + r"\.get\(\)", name + ".getValue()", block)
        source = source[:body_start] + block + source[body_end:]
    return source

# Normalize Optional wrappers (repeated execution of older migrations had stacked these).
for path in ROOT.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    before = source
    source = re.sub(
        r"(\.getLongArray\([^)]*\)(?:\.orElse\(new long\[\d+\]\))+)",
        lambda m: re.sub(r"(?:\.orElse\(new long\[\d+\]\))+$", ".orElse(new long[0])", m.group(1)),
        source
    )
    source = re.sub(
        r"(\.getIntArray\([^)]*\)(?:\.orElse\(new int\[\d+\]\))+)",
        lambda m: re.sub(r"(?:\.orElse\(new int\[\d+\]\))+$", ".orElse(new int[4])", m.group(1)),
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


# 26.2 API and decompiler type fixes. Keep these transformations idempotent.
def patch_java_file(relative_path: str, transform) -> None:
    target = ROOT / relative_path
    if not target.exists():
        return
    original = target.read_text(encoding="utf-8")
    updated = transform(original)
    if updated != original:
        target.write_text(updated, encoding="utf-8")
        global changes
        changes += 1


def fix_gui_events(source: str) -> str:
    if "public boolean mouseClicked(double " in source:
        source = re.sub(
            r"public boolean mouseClicked\(double (\w+), double (\w+), int button\) \{",
            lambda m: (
                "public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {\n"
                f"        double {m.group(1)} = event.x();\n"
                f"        double {m.group(2)} = event.y();\n"
                "        int button = event.button();"
            ),
            source
        )
        source = re.sub(r"super\.mouseClicked\([^;]*?\)", "super.mouseClicked(event, doubleClick)", source)
    if "public boolean mouseScrolled(double " in source:
        source = re.sub(
            r"public boolean mouseScrolled\(double (\w+), double (\w+), double delta\) \{",
            lambda m: (
                f"public boolean mouseScrolled(double {m.group(1)}, double {m.group(2)}, double scrollX, double scrollY) {{\n"
                "        double delta = scrollY;"
            ),
            source
        )
        source = re.sub(
            r"super\.mouseScrolled\((\w+),\s*(\w+),\s*\w+\)",
            r"super.mouseScrolled(\1, \2, scrollX, scrollY)",
            source
        )
    if "MouseButtonEvent event" in source and "import net.minecraft.client.input.MouseButtonEvent;" not in source:
        source = re.sub(
            r"(package [^;]+;\s*)",
            r"\1\nimport net.minecraft.client.input.MouseButtonEvent;\n",
            source,
            count=1
        )
    return source


# Typed lists, map entries, registry Optional<Reference<T>>, and changed vanilla accessors.
patch_java_file("com/diego/recruitsvillages/sim/NaturalGeneration.java", lambda s:
    s.replace("for (String entry : (List)RecruitsVillagesConfig.GEN_BIOME_TAGS.get())",
              "for (String entry : (List<String>)RecruitsVillagesConfig.GEN_BIOME_TAGS.get())"))
patch_java_file("com/diego/recruitsvillages/sim/Currency.java", lambda s:
    s.replace("(Item)BuiltInRegistries.ITEM.get(id)",
              "BuiltInRegistries.ITEM.get(id).map(reference -> reference.value()).orElse(null)")
     .replace("BuiltInRegistries.ITEM.getKey((Object)Currency.item())",
              "BuiltInRegistries.ITEM.getKey(Currency.item())"))
patch_java_file("com/diego/recruitsvillages/sim/MineProduction.java", lambda s:
    s.replace("List config = EpicKnightsCompat.biasesOre() ? (List)RecruitsVillagesConfig.EK_ORE_OUTPUT.get() : (List)RecruitsVillagesConfig.MINE_OUTPUT.get();",
              "List<String> config = EpicKnightsCompat.biasesOre() ? (List<String>)RecruitsVillagesConfig.EK_ORE_OUTPUT.get() : (List<String>)RecruitsVillagesConfig.MINE_OUTPUT.get();")
     .replace("e.get()", "e.getValue()"))
patch_java_file("com/diego/recruitsvillages/sim/Economy.java", lambda s:
    s.replace("Economy.parse((List)RecruitsVillagesConfig.RECRUIT_COSTS.get())",
              "Economy.parse((List<String>)RecruitsVillagesConfig.RECRUIT_COSTS.get())")
     .replace("Economy.parse((List)RecruitsVillagesConfig.RECRUIT_WEIGHTS.get())",
              "Economy.parse((List<String>)RecruitsVillagesConfig.RECRUIT_WEIGHTS.get())")
     .replace("Economy.parse((List)RecruitsVillagesConfig.STRUCTURE_COSTS.get())",
              "Economy.parse((List<String>)RecruitsVillagesConfig.STRUCTURE_COSTS.get())")
     .replace("Object full = name.contains(\":\") ? name : \"recruits:\" + name;",
              "String full = name.contains(\":\") ? name : \"recruits:\" + name;"))
patch_java_file("com/diego/recruitsvillages/sim/FoodProduction.java", lambda s:
    s.replace("BuiltInRegistries.ITEM.getKey((Object)material.item())", "BuiltInRegistries.ITEM.getKey(material.item())")
     .replace("BuiltInRegistries.ITEM.getKey((Object)out.item())", "BuiltInRegistries.ITEM.getKey(out.item())")
     .replace("(Item)BuiltInRegistries.ITEM.get(id)",
              "BuiltInRegistries.ITEM.get(id).map(reference -> reference.value()).orElse(null)")
     .replace("entry.get()", "entry.getValue()"))
patch_java_file("com/diego/recruitsvillages/sim/FoodJobs.java", lambda s:
    s.replace("BuiltInRegistries.ITEM.getKey((Object)item)", "BuiltInRegistries.ITEM.getKey(item)")
     .replace("(List)RecruitsVillagesConfig.FOOD_XP_WEIGHTS.get()", "(List<String>)RecruitsVillagesConfig.FOOD_XP_WEIGHTS.get()")
     .replace("(Item)BuiltInRegistries.ITEM.get(id)",
              "BuiltInRegistries.ITEM.get(id).map(reference -> reference.value()).orElse(null)"))
patch_java_file("com/diego/recruitsvillages/sim/Parties.java", lambda s:
    s.replace("Comparator.comparingInt(u -> u.getRole()", "Comparator.comparingInt((RecruitUnit u) -> u.getRole()")
     .replace("entry.get()", "entry.getValue()"))
patch_java_file("com/diego/recruitsvillages/sim/Relations.java", lambda s:
    s.replace("ChunkPos.pack((int)c.x, (int)c.z)", "ChunkPos.pack(c.x(), c.z())"))
patch_java_file("com/diego/recruitsvillages/sim/Workday.java", lambda s:
    s.replace("!level.isNight()", "Math.floorMod(level.getDayTime(), 24000L) < 13000L"))
patch_java_file("com/diego/recruitsvillages/sim/DeferredWork.java", lambda s:
    s.replace("e.get()", "e.getValue()").replace("entry.get()", "entry.getValue()"))
patch_java_file("com/diego/recruitsvillages/war/AbstractCombat.java", lambda s:
    s.replace("(List)RecruitsVillagesConfig.BASE_POWER_OVERRIDES.get()",
              "(List<String>)RecruitsVillagesConfig.BASE_POWER_OVERRIDES.get()"))
patch_java_file("com/diego/recruitsvillages/war/WarEvents.java", lambda s:
    s.replace("set((Object)want)", "set(want)").replace("set((Object)false)", "set(false)"))
patch_java_file("com/diego/recruitsvillages/war/WarManager.java", lambda s:
    s.replace("Object mine;", "List<UUID> mine;")
     .replace("player.teleportTo(level, pp.x, pp.y, pp.z, player.getYRot(), player.getXRot());",
              "player.teleportTo(level, pp.x, pp.y, pp.z, java.util.Set.of(), player.getYRot(), player.getXRot(), false);")
     .replace("player.teleportTo(level, vec3.x, vec3.y, vec3.z, player.getYRot(), player.getXRot());",
              "player.teleportTo(level, vec3.x, vec3.y, vec3.z, java.util.Set.of(), player.getYRot(), player.getXRot(), false);")
     .replace("BuiltInRegistries.ENTITY_TYPE.getKey((Object)recruit.getType())",
              "BuiltInRegistries.ENTITY_TYPE.getKey(recruit.getType())")
     .replace("Math.abs(cp.x - c.x)", "Math.abs(cp.x() - c.x())")
     .replace("Math.abs(cp.z - c.z)", "Math.abs(cp.z() - c.z())")
     .replace("List found = level.getEntitiesOfClass(AbstractRecruitEntity.class, box,",
              "List<AbstractRecruitEntity> found = level.getEntitiesOfClass(AbstractRecruitEntity.class, box,")
     .replace("Currency.item().getDescription().getString()",
              "new ItemStack(Currency.item()).getHoverName().getString()"))
patch_java_file("com/diego/recruitsvillages/network/OpenVillageScreenMessage.java", lambda s:
    s.replace(
        "Object object = bi.attackerVillages.iterator();\n            while (object.hasNext()) {\n                BattleInfo.Side s = (BattleInfo.Side)object.next();",
        "for (BattleInfo.Side s : bi.attackerVillages) {"
    ))
patch_java_file("com/diego/recruitsvillages/network/VillageScreenData.java", lambda s:
    s.replace("(EntityType)BuiltInRegistries.ENTITY_TYPE.get(id)",
              "BuiltInRegistries.ENTITY_TYPE.get(id).map(reference -> reference.value()).orElse(null)")
     .replace("BuiltInRegistries.ITEM.getKey((Object)o.item())", "BuiltInRegistries.ITEM.getKey(o.item())")
     .replace("BuiltInRegistries.ITEM.getKey((Object)Smith.pieceItem(smith))", "BuiltInRegistries.ITEM.getKey(Smith.pieceItem(smith))")
     .replace("BuiltInRegistries.ITEM.getKey((Object)Smith.pieceItem(slot))", "BuiltInRegistries.ITEM.getKey(Smith.pieceItem(slot))")
     .replace("BuiltInRegistries.ITEM.getKey((Object)out.item())", "BuiltInRegistries.ITEM.getKey(out.item())")
     .replace("BuiltInRegistries.ITEM.getKey((Object)stack.getItem())", "BuiltInRegistries.ITEM.getKey(stack.getItem())")
     .replace("BuiltInRegistries.ITEM.getKey((Object)item)", "BuiltInRegistries.ITEM.getKey(item)")
     .replace("Comparator.comparingInt(u -> u.hasParty()", "Comparator.comparingInt((RecruitUnit u) -> u.hasParty()")
     .replace("for (i = 0; i < slots.length; ++i)", "for (int i = 0; i < slots.length; ++i)"))
patch_java_file("com/diego/recruitsvillages/network/OpenRelationsMessage.java", lambda s:
    s.replace("Comparator.comparingInt(r -> -r.recruits)",
              "Comparator.comparingInt((FactionRow r) -> -r.recruits)"))
patch_java_file("com/diego/recruitsvillages/network/MarkerEvents.java", lambda s:
    s.replace("player2.server", "player2.getServer()"))
patch_java_file("com/diego/recruitsvillages/client/GuideContent.java", lambda s:
    s.replace(
        """            MutableComponent mutableComponent;
            if (p instanceof Component) {
                Component c = (Component)p;
                mutableComponent = c;
            } else {
                mutableComponent = Component.literal((String)String.valueOf(p));
            }
            out = out.append((Component)mutableComponent);""",
        """            if (p instanceof Component component) {
                out = out.append(component);
            } else {
                out = out.append(Component.literal(String.valueOf(p)));
            }"""
    ))
patch_java_file("com/diego/recruitsvillages/client/MapMarkers.java", lambda s:
    s.replace("centre.x", "centre.x()").replace("centre.z", "centre.z()")
     .replace("c.x", "c.x()").replace("c.z", "c.z()")
     .replace("x()()", "x()").replace("z()()", "z()"))
patch_java_file("com/diego/recruitsvillages/client/ClientHooks.java", lambda s:
    s.replace("Minecraft.getInstance().gui.getScreen()", "Minecraft.getInstance().gui.screen()"))

# 26.2's screen callbacks carry structured mouse events and separate scroll axes.
for relative in (
    "com/diego/recruitsvillages/client/RelationsScreen.java",
    "com/diego/recruitsvillages/client/GuideScreen.java",
    "com/diego/recruitsvillages/client/VillageScreen.java"
):
    patch_java_file(relative, fix_gui_events)

# ItemStack is codec/data-component based in 26.2; use the current registry-aware codec for saved banner stacks.
banner_util = ROOT / "com/diego/recruitsvillages/client/BannerStackUtil.java"
banner_source = """package com.diego.recruitsvillages.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class BannerStackUtil {
    public static ItemStack fromTag(CompoundTag tag) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return whiteBanner();
        }
        return ItemStack.CODEC.parse(
            client.level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
            tag
        ).result().orElseGet(BannerStackUtil::whiteBanner);
    }

    public static ItemStack whiteBanner() {
        return new ItemStack(
            BuiltInRegistries.ITEM.get(Identifier.parse("minecraft:white_banner"))
                .map(reference -> reference.value())
                .orElse(Items.BOOK)
        );
    }

    private BannerStackUtil() {}
}
"""
if (ROOT / "com/diego/recruitsvillages").exists() and (not banner_util.exists() or banner_util.read_text(encoding="utf-8") != banner_source):
    banner_util.parent.mkdir(parents=True, exist_ok=True)
    banner_util.write_text(banner_source, encoding="utf-8")
    changes += 1

for relative in (
    "com/diego/recruitsvillages/client/RelationsScreen.java",
    "com/diego/recruitsvillages/client/VillageScreen.java"
):
    patch_java_file(relative, lambda s:
        s.replace("ItemStack.of((CompoundTag)tag)", "BannerStackUtil.fromTag(tag)")
         .replace("ItemStack.of((CompoundTag)r.banner)", "BannerStackUtil.fromTag(r.banner)")
         .replace("new ItemStack((ItemLike)Items.WHITE_BANNER)", "BannerStackUtil.whiteBanner()")
         .replace("(EntityType)BuiltInRegistries.ENTITY_TYPE.get(rl)",
                  "BuiltInRegistries.ENTITY_TYPE.get(rl).map(reference -> reference.value()).orElse(null)")
         .replace("(EntityType)BuiltInRegistries.ENTITY_TYPE.get(id)",
                  "BuiltInRegistries.ENTITY_TYPE.get(id).map(reference -> reference.value()).orElse(null)")
         .replace("(Item)BuiltInRegistries.ITEM.get(Identifier.parse(id))",
                  "BuiltInRegistries.ITEM.get(Identifier.parse(id)).map(reference -> reference.value()).orElse(null)")
         .replace("(Item)BuiltInRegistries.ITEM.get(Identifier.parse(itemId))",
                  "BuiltInRegistries.ITEM.get(Identifier.parse(itemId)).map(reference -> reference.value()).orElse(null)")
         .replace("ClientPacketDistributor.sendToServer((Object)", "ClientPacketDistributor.sendToServer("))

# Recruits tutorial book now stores its marker and display name in item data components.
def fix_tutorial_book(source: str) -> str:
    source = source.replace(
        "import net.minecraft.world.item.ItemStack;",
        "import net.minecraft.core.component.DataComponents;\nimport net.minecraft.world.item.ItemStack;\nimport net.minecraft.world.item.component.CustomData;"
    )
    source = source.replace("import net.minecraft.nbt.ListTag;\n", "")
    source = source.replace("import net.minecraft.nbt.StringTag;\n", "")
    source = source.replace(
        'stack.setHoverName((Component)Component.literal((String)"Guide to Living Villages").withStyle(ChatFormatting.GOLD).withStyle(s -> s.withItalic(Boolean.valueOf(false))));',
        'stack.set(DataComponents.CUSTOM_NAME, Component.literal("Guide to Living Villages").withStyle(ChatFormatting.GOLD).withStyle(s -> s.withItalic(false)));'
    )
    source = source.replace(
        "stack.getOrCreateTag().putBoolean(GUIDE_TAG, true);",
        "CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(GUIDE_TAG, true));"
    )
    source = source.replace('        TutorialBook.addLore(stack, "Right-click to open.");\n', "")
    source = source.replace(
        "return stack.is(Items.BOOK) && stack.hasTag() && stack.getTag().getBoolean(GUIDE_TAG);",
        "CustomData customData = stack.get(DataComponents.CUSTOM_DATA);\n        return stack.is(Items.BOOK) && customData != null && customData.copyTag().getBooleanOr(GUIDE_TAG, false);"
    )
    source = re.sub(
        r"\n    private static void addLore\(ItemStack stack, String \.\.\. lines\) \{[\s\S]*?\n    \}\n\n    public static boolean isGuide",
        "\n    public static boolean isGuide",
        source
    )
    return source
patch_java_file("com/diego/recruitsvillages/player/TutorialBook.java", fix_tutorial_book)



# Follow-up 26.2 port fixes: entity creation, ItemStack components, world height and typed collections.
def patch_java_file(relative_path: str, transform) -> None:
    target = ROOT / relative_path
    if not target.exists():
        return
    original = target.read_text(encoding="utf-8")
    updated = transform(original)
    if updated != original:
        target.write_text(updated, encoding="utf-8")
        global changes
        changes += 1


def ensure_import(source: str, import_line: str) -> str:
    if import_line in source:
        return source
    match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
    return source[:match.end()] + "\n" + import_line + "\n" + source[match.end():] if match else source


def fix_food_jobs(source: str) -> str:
    pattern = re.compile(
        r'List table;\s*switch \(buildingType\) \{\s*'
        r'case "farm": \{\s*List list = \(List\)RecruitsVillagesConfig\.FARM_OUTPUT\.get\(\);\s*break;\s*\}\s*'
        r'case "butcher": \{\s*List list = \(List\)RecruitsVillagesConfig\.BUTCHER_OUTPUT\.get\(\);\s*break;\s*\}\s*'
        r'default: \{\s*List list = table = null;\s*\}\s*\}',
        re.S
    )
    replacement = (
        'List<String> table;\n'
        '        switch (buildingType) {\n'
        '            case "farm" -> table = (List<String>)RecruitsVillagesConfig.FARM_OUTPUT.get();\n'
        '            case "butcher" -> table = (List<String>)RecruitsVillagesConfig.BUTCHER_OUTPUT.get();\n'
        '            default -> table = null;\n'
        '        }'
    )
    return pattern.sub(replacement, source)


patch_java_file("com/diego/recruitsvillages/sim/FoodJobs.java", fix_food_jobs)
patch_java_file("com/diego/recruitsvillages/sim/Workday.java", lambda s:
    s.replace("level.getDayTime()", "level.getOverworldClockTime()"))

def fix_war_manager(source: str) -> str:
    source = source.replace("import net.minecraft.world.item.Item;", "import net.minecraft.world.item.Item;\nimport net.minecraft.world.item.ItemStack;")
    start = source.find("    private static void promptRecallSide(")
    end = source.find("\n    private static void promptTeleportHome", start)
    if start >= 0 and end > start:
        source = source[:start] + """    private static void promptRecallSide(ServerLevel level, Set<UUID> participants, Set<UUID> personalForce, @Nullable BlockPos sharedHome, @Nullable BlockPos fallbackHome) {
        HashSet<UUID> livingOwners = new HashSet<>();
        for (UUID playerId : participants) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
            if (player == null) {
                continue;
            }
            BlockPos home = sharedHome != null ? sharedHome : WarManager.ownerHome(level, player);
            if (home == null) {
                continue;
            }
            livingOwners.add(playerId);
            List<UUID> ownedTroops = new ArrayList<>();
            for (UUID recruitId : personalForce) {
                Entity entity = level.getEntity(recruitId);
                if (entity instanceof AbstractRecruitEntity recruit
                        && recruit.isAlive()
                        && playerId.equals(recruit.getOwnerUUID())) {
                    ownedTroops.add(recruitId);
                }
            }
            PENDING_TPHOME.put(playerId, new TpHomeOffer(home, ownedTroops, System.currentTimeMillis() + 300000L));
            WarManager.promptTeleportHome(player);
        }
        if (fallbackHome != null) {
            level.getChunk(fallbackHome.getX() >> 4, fallbackHome.getZ() >> 4);
        }
        int slot = 0;
        for (UUID recruitId : personalForce) {
            Entity entity = level.getEntity(recruitId);
            if (!(entity instanceof AbstractRecruitEntity recruit) || !recruit.isAlive()) {
                continue;
            }
            UUID owner = recruit.getOwnerUUID();
            if ((owner != null && livingOwners.contains(owner)) || fallbackHome == null) {
                continue;
            }
            WarManager.teleportRecruitHome(level, recruit, fallbackHome, slot++);
        }
    }
""" + source[end:]
    return source
patch_java_file("com/diego/recruitsvillages/war/WarManager.java", fix_war_manager)

patch_java_file("com/diego/recruitsvillages/network/MarkerEvents.java", lambda s:
    s.replace("player2.getServer()", "player2.level().getServer()"))

patch_java_file("com/diego/recruitsvillages/player/PlayerFactionService.java", lambda s:
    s.replace(
        "recruit.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0f);",
        "recruit.setPos(player.getX(), player.getY(), player.getZ());\n"
        "            recruit.setYRot(player.getYRot());\n"
        "            recruit.setXRot(0.0f);"
    ))

# Registry lookup now returns Optional<Reference<T>>.
def fix_registry_lookups(source: str) -> str:
    source = re.sub(
        r"\(Item\)BuiltInRegistries\.ITEM\.get\(([^()]*)\)",
        r"BuiltInRegistries.ITEM.get(\1).map(reference -> reference.value()).orElse(null)",
        source
    )
    source = re.sub(
        r"\(EntityType\)BuiltInRegistries\.ENTITY_TYPE\.get\(([^()]*)\)",
        r"BuiltInRegistries.ENTITY_TYPE.get(\1).map(reference -> reference.value()).orElse(null)",
        source
    )
    source = source.replace("BuiltInRegistries.ITEM.getKey((Object)", "BuiltInRegistries.ITEM.getKey(")
    source = source.replace("BuiltInRegistries.ENTITY_TYPE.getKey((Object)", "BuiltInRegistries.ENTITY_TYPE.getKey(")
    source = re.sub(r"getKey\(([^()\n]+)\)\)", r"getKey(\1)", source)
    return source

for relative in (
    "com/diego/recruitsvillages/compat/MusketCompat.java",
    "com/diego/recruitsvillages/compat/EpicKnightsCompat.java",
    "com/diego/recruitsvillages/compat/Shields.java",
    "com/diego/recruitsvillages/materialize/RecruitGear.java",
    "com/diego/recruitsvillages/materialize/Shields.java",
    "com/diego/recruitsvillages/materialize/EpicKnightsCompat.java",
    "com/diego/recruitsvillages/materialize/CivilianMaterializer.java",
    "com/diego/recruitsvillages/materialize/RecruitMaterializer.java"
):
    patch_java_file(relative, fix_registry_lookups)

# Typed config lists and map-entry accessors that survived the earlier pass.
for relative, replacements in {
    "com/diego/recruitsvillages/compat/EpicKnightsCompat.java": [
        ("(List)RecruitsVillagesConfig.EK_ARMOUR_SETS.get()", "(List<String>)RecruitsVillagesConfig.EK_ARMOUR_SETS.get()"),
        ("(List)RecruitsVillagesConfig.EK_WEAPONS.get()", "(List<String>)RecruitsVillagesConfig.EK_WEAPONS.get()"),
        ("(List)RecruitsVillagesConfig.EK_WEAPON_COSTS.get()", "(List<String>)RecruitsVillagesConfig.EK_WEAPON_COSTS.get()"),
        ("(List)RecruitsVillagesConfig.EK_WEAPON_METALS.get()", "(List<String>)RecruitsVillagesConfig.EK_WEAPON_METALS.get()"),
        ("(List)RecruitsVillagesConfig.EK_DECORATIONS.get()", "(List<String>)RecruitsVillagesConfig.EK_DECORATIONS.get()"),
        ("((List)RecruitsVillagesConfig.EK_ORE_OUTPUT.get())", "((List<String>)RecruitsVillagesConfig.EK_ORE_OUTPUT.get())"),
        ("(Item)BuiltInRegistries.ITEM.get(key)", "BuiltInRegistries.ITEM.get(key).map(reference -> reference.value()).orElse(null)")
    ],
    "com/diego/recruitsvillages/materialize/ArmourTrim.java": [
        ("(List)RecruitsVillagesConfig.TRIM_MATERIALS.get()", "(List<String>)RecruitsVillagesConfig.TRIM_MATERIALS.get()"),
        ("List all = (List)RecruitsVillagesConfig.TRIM_PATTERNS.get();", "List<String> all = (List<String>)RecruitsVillagesConfig.TRIM_PATTERNS.get();"),
        ("access.registryOrThrow(registry).getHolder(ResourceKey.create(registry, (Identifier)key)).orElse(null)",
         "access.lookupOrThrow(registry).get(ResourceKey.create(registry, key)).orElse(null)")
    ],
    "com/diego/recruitsvillages/materialize/RecruitGear.java": [
        ("(List)RecruitsVillagesConfig.RANGED_WEAPONS.get()", "(List<String>)RecruitsVillagesConfig.RANGED_WEAPONS.get()")
    ],
    "com/diego/recruitsvillages/materialize/StructurePlacer.java": [
        ("(List)RecruitsVillagesConfig.ENTRANCE_FACING_SHIFT.get()", "(List<String>)RecruitsVillagesConfig.ENTRANCE_FACING_SHIFT.get()"),
        ("(List)RecruitsVillagesConfig.BUILDING_ENTRANCES.get()", "(List<String>)RecruitsVillagesConfig.BUILDING_ENTRANCES.get()"),
        ("ArrayList remaining = new ArrayList(doors);", "ArrayList<RoadNode> remaining = new ArrayList<>(doors);")
    ],
    "com/diego/recruitsvillages/materialize/MaterializationManager.java": [
        ("entry.get()", "entry.getValue()"),
        ("e.get()", "e.getValue()"),
        ("List atPost = census.workers().computeIfAbsent(slot.getId(), k -> new ArrayList());",
         "List<Mob> atPost = census.workers().computeIfAbsent(slot.getId(), k -> new ArrayList<>());"),
        ("for (Mob other : new ArrayList(atPost))", "for (Mob other : new ArrayList<Mob>(atPost))"),
        ("for (Mob stray : (List)e.get())", "for (Mob stray : (List<Mob>)e.getValue())"),
        ("List strays = level.getEntitiesOfClass(Mob.class", "List<Mob> strays = level.getEntitiesOfClass(Mob.class"),
        ("WorkerMaterializer.applyRank(worker, profession, slot)", "WorkerMaterializer.applyRank(level, worker, profession, slot)")
    ],
    "com/diego/recruitsvillages/materialize/LeaderAI.java": [
        ("(List)entry.get()", "(List)entry.getValue()")
    ],
    "com/diego/recruitsvillages/network/VillageScreenData.java": [
        ("(EntityType)BuiltInRegistries.ENTITY_TYPE.get(id)", "BuiltInRegistries.ENTITY_TYPE.get(id).map(reference -> reference.value()).orElse(null)")
    ]
}.items():
    def apply_replacements(source: str, pairs=replacements) -> str:
        for old, new in pairs:
            source = source.replace(old, new)
        return source
    patch_java_file(relative, apply_replacements)


def fix_materialization_manager(source: str) -> str:
    start = source.find("    @Nullable\n    private static Villager resolveHolder(")
    end = source.find("\n    private static boolean doorstepLoaded", start)
    if start >= 0 and end > start:
        source = source[:start] + """    @Nullable
    private static Villager resolveHolder(ServerLevel level, StructureSlot slot, List<Mob> atPost) {
        UUID recorded = slot.getWorkerEntityId();
        if (recorded != null) {
            for (Mob mob : atPost) {
                if (mob.getUUID().equals(recorded) && mob.isAlive() && mob instanceof Villager villager) {
                    return villager;
                }
            }
            Entity entity = level.getEntity(recorded);
            if (entity instanceof Villager villager && villager.isAlive()) {
                return villager;
            }
            return null;
        }
        for (Mob mob : atPost) {
            if (mob.isAlive() && mob instanceof Villager villager) {
                slot.setWorkerEntityId(villager.getUUID());
                return villager;
            }
        }
        return null;
    }
""" + source[end:]
    return source
patch_java_file("com/diego/recruitsvillages/materialize/MaterializationManager.java", fix_materialization_manager)

# Minecraft 26.2 entity movement and spawning APIs.
def set_pos_rotation(source: str, variable: str, xyz: str, yaw: str, pitch: str) -> str:
    old = f"{variable}.moveTo({xyz}, {yaw}, {pitch});"
    new = f"{variable}.setPos({xyz});\n        {variable}.setYRot({yaw});\n        {variable}.setXRot({pitch});"
    return source.replace(old, new)

patch_java_file("com/diego/recruitsvillages/materialize/WorkerMaterializer.java", lambda s:
    s.replace("worker.moveTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360.0f, 0.0f);",
              "worker.setPos(pos.x, pos.y, pos.z);\n        worker.setYRot(level.getRandom().nextFloat() * 360.0f);\n        worker.setXRot(0.0f);")
     .replace("worker.moveTo(post.x, post.y, post.z, worker.getYRot(), worker.getXRot());",
              "worker.setPos(post.x, post.y, post.z);"))
patch_java_file("com/diego/recruitsvillages/materialize/RecruitMaterializer.java", lambda s:
    s.replace("recruit.moveTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360.0f, 0.0f);",
              "recruit.setPos(pos.x, pos.y, pos.z);\n        recruit.setYRot(level.getRandom().nextFloat() * 360.0f);\n        recruit.setXRot(0.0f);")
     .replace("Entity entity = entityType.create((Level)level);",
              "Entity entity = entityType.create(level, EntitySpawnReason.MOB_SUMMONED);")
     .replace("Entity fallback = ((EntityType)ModEntityTypes.RECRUIT.get()).create((Level)level);",
              "Entity fallback = ((EntityType)ModEntityTypes.RECRUIT.get()).create(level, EntitySpawnReason.MOB_SUMMONED);"))
patch_java_file("com/diego/recruitsvillages/materialize/CivilianMaterializer.java", lambda s:
    ensure_import(s, "import net.minecraft.world.entity.EntitySpawnReason;")
    .replace("Entity entity = type.create((Level)level);", "Entity entity = type.create(level, EntitySpawnReason.MOB_SUMMONED);")
     .replace("civilian.moveTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360.0f, 0.0f);",
              "civilian.setPos(pos.x, pos.y, pos.z);\n        civilian.setYRot(level.getRandom().nextFloat() * 360.0f);\n        civilian.setXRot(0.0f);")
     .replace("civilian.finalizeSpawn((ServerLevelAccessor)level, level.getCurrentDifficultyAt(BlockPos.containing((Position)pos)), MobSpawnType.MOB_SUMMONED, null, null);",
              "net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(civilian, level, level.getCurrentDifficultyAt(BlockPos.containing((Position)pos)), EntitySpawnReason.MOB_SUMMONED, null);")
     .replace("return found != null ? found : EntityType.VILLAGER;",
              "return found != null ? found : BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(\"minecraft:villager\")).map(reference -> reference.value()).orElseThrow();"))
patch_java_file("com/diego/recruitsvillages/materialize/FoodVisuals.java", lambda s:
    ensure_import(ensure_import(s, "import net.minecraft.world.entity.EntitySpawnReason;"), "import net.minecraft.core.registries.BuiltInRegistries;")
    .replace("(Boolean)s.get((Property)BlockStateProperties.WATERLOGGED)", "s.getValue(BlockStateProperties.WATERLOGGED)")
     .replace("workerLevel <= 4 ? EntityType.SHEEP : EntityType.COW",
              "workerLevel <= 4 ? entityType(\"minecraft:sheep\") : entityType(\"minecraft:cow\")")
     .replace("UUIDUtil.uuidFromIntArray(id.equals(x.getPersistentData().getIntArray(PADDOCK_FACTION_TAG).orElse(new int[4])))",
              "id.equals(UUIDUtil.uuidFromIntArray(x.getPersistentData().getIntArray(PADDOCK_FACTION_TAG).orElse(new int[4])))")
     .replace("Entity e = type.create((Level)level);", "Entity e = type.create(level, EntitySpawnReason.MOB_SUMMONED);")
     .replace("animal.moveTo((double)pen.getX() + 0.5, (double)(pen.getY() + 1), (double)pen.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);",
              "animal.setPos((double)pen.getX() + 0.5, (double)(pen.getY() + 1), (double)pen.getZ() + 0.5);\n        animal.setYRot(level.getRandom().nextFloat() * 360.0f);\n        animal.setXRot(0.0f);")
     .replace("animal.finalizeSpawn((ServerLevelAccessor)level, level.getCurrentDifficultyAt(pen), MobSpawnType.MOB_SUMMONED, null, null);",
              "net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(animal, level, level.getCurrentDifficultyAt(pen), EntitySpawnReason.MOB_SUMMONED, null);")
     .replace("type == EntityType.COW", 'type == entityType("minecraft:cow")'))
patch_java_file("com/diego/recruitsvillages/materialize/CivilianMaterializer.java", lambda s: s)

# Add a registry-backed helper for animal types without relying on removed EntityType constants.
patch_java_file("com/diego/recruitsvillages/materialize/FoodVisuals.java", lambda s:
    s if "private static EntityType<?> entityType(String id)" in s else
    s.replace("    private static EntityType<?> animalType(int workerLevel) {",
              "    private static EntityType<?> entityType(String id) {\n"
              "        return BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(id)).map(reference -> reference.value()).orElseThrow();\n"
              "    }\n\n"
              "    private static EntityType<?> animalType(int workerLevel) {"))

patch_java_file("com/diego/recruitsvillages/materialize/MineShaft.java", lambda s:
    s.replace("getMinBuildHeight()", "getMinY()").replace("isSolidRender((BlockGetter)level, pos)", "isSolidRender()"))
patch_java_file("com/diego/recruitsvillages/materialize/SafeSpawn.java", lambda s:
    s.replace("getMinBuildHeight()", "getMinY()").replace("getMaxBuildHeight()", "getMaxY()"))
patch_java_file("com/diego/recruitsvillages/materialize/StructurePlacer.java", lambda s:
    s.replace("getMinBuildHeight()", "getMinY()"))
patch_java_file("com/diego/recruitsvillages/materialize/Smith.java", lambda s:
    s.replace("state.get((Property)BlockStateProperties.LIT)", "state.getValue(BlockStateProperties.LIT)")
     .replace("state.get((Property)BarrelBlock.OPEN)", "state.getValue(BarrelBlock.OPEN)")
     .replace("state.get((Property)LayeredCauldronBlock.LEVEL)", "state.getValue(LayeredCauldronBlock.LEVEL)")
     .replace("isSolidRender((BlockGetter)level, pos.below())", "isSolidRender()")
     .replace("isSolidRender((BlockGetter)level, pos)", "isSolidRender()")
     .replace("isSolidRender((BlockGetter)level, pos.above())", "isSolidRender()")
     .replace(".getPersistentData().hasUUID(DISPLAY_TAG)", ".getPersistentData().contains(DISPLAY_TAG)")
     .replace("display.getPersistentData().putUUID(DISPLAY_TAG, faction.getId());",
              "display.getPersistentData().putIntArray(DISPLAY_TAG, UUIDUtil.uuidToIntArray(faction.getId()));")
     .replace("SoundEvents.ARMOR_EQUIP_IRON,", "SoundEvents.ARMOR_EQUIP_IRON.value(),")
     .replace("SoundEvents.ARMOR_EQUIP_IRON.value().value(),", "SoundEvents.ARMOR_EQUIP_IRON.value(),"))
patch_java_file("com/diego/recruitsvillages/materialize/Beds.java", lambda s:
    s.replace("state.get((Property)BedBlock.OCCUPIED)", "state.getValue(BedBlock.OCCUPIED)"))
patch_java_file("com/diego/recruitsvillages/materialize/MaterializeEvents.java", lambda s:
    s.replace("MaterializeEvents.blockRecruitInteraction((PlayerInteractEvent)event, event.getTarget());",
              "MaterializeEvents.blockRecruitInteraction(event, event.getTarget());")
     .replace("Vec3 c = center.getCenter();", "Vec3 c = Vec3.atCenterOf(center);"))
patch_java_file("com/diego/recruitsvillages/materialize/LiveEffects.java", lambda s:
    s.replace("new ItemParticleOption(ParticleTypes.ITEM, food)", "new ItemParticleOption(ParticleTypes.ITEM, food.getItem())"))

# Modern book contents replace legacy JSON-in-NBT pages.
def replace_ledger_book(source: str, method_name: str, marker_name: str = "") -> str:
    token = method_name + "("
    cursor = 0
    method_start = -1
    method_pos = -1
    while True:
        position = source.find(token, cursor)
        if position < 0:
            return source
        line_start = source.rfind("\n", 0, position) + 1
        prefix = source[line_start:position]
        if "static" in prefix and ("public" in prefix or "private" in prefix or "protected" in prefix):
            method_start = line_start
            method_pos = position
            break
        cursor = position + len(token)
    body_start = source.find("{", method_pos + len(token))
    if body_start < 0:
        return source
    depth = 0
    end = -1
    for index in range(body_start, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                end = index + 1
                break
    if end < 0:
        return source
    if method_name == "ledgerBook":
        body = """    public static ItemStack ledgerBook(FactionData faction) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        String title = faction.getName() + " Ledger";
        if (title.length() > 32) {
            title = title.substring(0, 32);
        }
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(title),
                "Village Steward",
                0,
                List.of(Filterable.passThrough(Component.literal(
                        "The ledger of " + faction.getName()
                        + ".\\n\\nThis lectern is the village terminal — right-click it to review the village."
                ))),
                true
        ));
        return book;
    }"""
    else:
        body = """    private static void placeLedgerBook(ServerLevel level, FactionData faction, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.LECTERN) || state.getValue(LecternBlock.HAS_BOOK)) {
            return;
        }
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        String title = faction.getName() + " Ledger";
        if (title.length() > 32) {
            title = title.substring(0, 32);
        }
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(title),
                faction.getName(),
                0,
                List.of(Filterable.passThrough(Component.literal(
                        "The ledger of " + faction.getName()
                        + ".\\n\\nRight-click this lectern to command your faction."
                ))),
                true
        ));
        LecternBlock.tryPlaceBook(null, level, pos, state, book);
    }"""
    return source[:method_start] + body + source[end:]


def fix_town_hall_lectern(source: str) -> str:
    source = ensure_import(source, "import net.minecraft.core.component.DataComponents;")
    source = ensure_import(source, "import net.minecraft.server.network.Filterable;")
    source = ensure_import(source, "import net.minecraft.world.item.component.WrittenBookContent;")
    source = source.replace("state.get((Property)LecternBlock.HAS_BOOK)", "state.getValue(LecternBlock.HAS_BOOK)")
    source = replace_ledger_book(source, "ledgerBook")
    return source
patch_java_file("com/diego/recruitsvillages/materialize/TownHallLectern.java", fix_town_hall_lectern)


def fix_faction_ledger(source: str) -> str:
    source = ensure_import(source, "import net.minecraft.core.component.DataComponents;")
    source = ensure_import(source, "import net.minecraft.server.network.Filterable;")
    source = ensure_import(source, "import net.minecraft.world.item.component.CustomData;")
    source = ensure_import(source, "import net.minecraft.world.item.component.WrittenBookContent;")
    source = source.replace(
        'stack.setHoverName((Component)Component.literal((String)(faction.getName() + " Ledger")).withStyle(ChatFormatting.GOLD));',
        'stack.set(DataComponents.CUSTOM_NAME, Component.literal(faction.getName() + " Ledger").withStyle(ChatFormatting.GOLD));'
    )
    source = source.replace(
        "stack.getOrCreateTag().putIntArray(MARKER, UUIDUtil.uuidToIntArray(faction.getId()));",
        "CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putIntArray(MARKER, UUIDUtil.uuidToIntArray(faction.getId())));"
    )
    source = source.replace("state.get((Property)LecternBlock.HAS_BOOK)", "state.getValue(LecternBlock.HAS_BOOK)")
    source = source.replace("st.get((Property)LecternBlock.HAS_BOOK)", "st.getValue(LecternBlock.HAS_BOOK)")
    source = replace_ledger_book(source, "placeLedgerBook")
    source = source.replace("CompoundTag tag = stack.getTag();",
        "CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();")
    source = source.replace("new ChunkPos(pos)", "new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4)")
    return source
patch_java_file("com/diego/recruitsvillages/materialize/FactionLedger.java", fix_faction_ledger)


def fix_musket_compat(source: str) -> str:
    source = ensure_import(source, "import net.minecraft.core.component.DataComponents;")
    source = ensure_import(source, "import net.minecraft.world.item.component.CustomData;")
    source = source.replace(
        'stack.getOrCreateTag().putBoolean("Unbreakable", true);',
        'CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean("Unbreakable", true));'
    )
    return source
patch_java_file("com/diego/recruitsvillages/compat/MusketCompat.java", fix_musket_compat)

patch_java_file("com/diego/recruitsvillages/compat/CorpseScavenging.java", lambda s:
    s.replace("AbstractInventoryEntity.getEquipmentSlotForItem((ItemStack)corpseStack)",
              "recruit.getEquipmentSlotForItem(corpseStack)"))

patch_java_file("com/diego/recruitsvillages/materialize/Shields.java", lambda s:
    ensure_import(ensure_import(s, "import net.minecraft.core.component.DataComponents;"),
                  "import net.minecraft.world.item.component.CustomData;")
    .replace('shield.getOrCreateTag().put("BlockEntityTag", (Tag)arms);',
             'CustomData.update(DataComponents.CUSTOM_DATA, shield, tag -> tag.put("BlockEntityTag", (Tag)arms));')
    .replace("(Item)BuiltInRegistries.ITEM.get(key)",
             "BuiltInRegistries.ITEM.get(key).map(reference -> reference.value()).orElse(null)"))

patch_java_file("com/diego/recruitsvillages/materialize/GearNormaliser.java", lambda s:
    ensure_import(ensure_import(s, "import net.minecraft.core.component.DataComponents;"),
                  "import net.minecraft.world.item.component.CustomData;")
    .replace("recruit.spawnAtLocation(leftover);",
             "recruit.spawnAtLocation((ServerLevel)recruit.level(), leftover);")
    .replace("worn.getTagElement(DECORATION_TAG) != null",
             "worn.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(DECORATION_TAG)")
    .replace("owed.getTagElement(DECORATION_TAG) != null",
             "owed.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(DECORATION_TAG)"))

patch_java_file("com/diego/recruitsvillages/materialize/RecruitMaterializer.java", lambda s:
    ensure_import(ensure_import(s, "import net.minecraft.nbt.NbtOps;"),
                  "import net.minecraft.world.entity.EntitySpawnReason;")
    .replace("entry.get()", "entry.getValue()")
    .replace("            stack.save(slot);\n            items.add(slot);",
             "            Tag encoded = ItemStack.CODEC.encodeStart(recruit.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack).result().orElse(null);\n"
             "            if (!(encoded instanceof CompoundTag stackTag)) continue;\n"
             "            slot.put(\"Stack\", stackTag);\n"
             "            items.add(slot);")
    .replace('int idx = slot.getByte("Slot") & 0xFF;',
              'int idx = slot.getByte("Slot").orElse((byte)0) & 0xFF;')
    .replace("inv.setItem(idx, ItemStack.of((CompoundTag)slot));",
             "CompoundTag stackTag = slot.getCompoundOrEmpty(\"Stack\");\n"
             "            inv.setItem(idx, ItemStack.CODEC.parse(recruit.registryAccess().createSerializationContext(NbtOps.INSTANCE), stackTag).result().orElse(ItemStack.EMPTY));")
    .replace("(EntityType)BuiltInRegistries.ENTITY_TYPE.get(id)",
             "BuiltInRegistries.ENTITY_TYPE.get(id).map(reference -> reference.value()).orElse(null)"))

patch_java_file("com/diego/recruitsvillages/materialize/ArmourTrim.java", lambda s:
    s.replace("for (String entry : (List)RecruitsVillagesConfig.TRIM_MATERIALS.get())",
              "for (String entry : (List<String>)RecruitsVillagesConfig.TRIM_MATERIALS.get())")
     .replace("access.registryOrThrow(registry)", "access.lookupOrThrow(registry)"))

patch_java_file("com/diego/recruitsvillages/materialize/Smith.java", lambda s:
    ensure_import(s, "import net.minecraft.core.UUIDUtil;")
    .replace("display.getPersistentData().putUUID(DISPLAY_TAG, faction.getId());",
             "display.getPersistentData().putIntArray(DISPLAY_TAG, UUIDUtil.uuidToIntArray(faction.getId()));")
    .replace("display.getPersistentData().hasUUID(DISPLAY_TAG)",
             "display.getPersistentData().contains(DISPLAY_TAG)")
    .replace("state.get((Property)BlockStateProperties.LIT)", "state.getValue(BlockStateProperties.LIT)")
    .replace("state.get((Property)BarrelBlock.OPEN)", "state.getValue(BarrelBlock.OPEN)")
    .replace("state.get((Property)LayeredCauldronBlock.LEVEL)", "state.getValue(LayeredCauldronBlock.LEVEL)")
    .replace("SoundEvents.ARMOR_EQUIP_IRON,", "SoundEvents.ARMOR_EQUIP_IRON.value(),")
    .replace("isSolidRender((BlockGetter)level, pos.below())", "isSolidRender()")
    .replace("isSolidRender((BlockGetter)level, pos)", "isSolidRender()")
    .replace("isSolidRender((BlockGetter)level, pos.above())", "isSolidRender()"))

patch_java_file("com/diego/recruitsvillages/materialize/FoodVisuals.java", lambda s:
    ensure_import(ensure_import(s, "import net.minecraft.core.registries.BuiltInRegistries;"),
                  "import net.minecraft.resources.Identifier;"))



# Compiler pass follow-up: close the remaining typed-collection and banner compatibility errors.
patch_java_file("com/diego/recruitsvillages/compat/EpicKnightsCompat.java", lambda s:
    re.sub(
        r"            int index;\s*switch \(slot\) \{[\s\S]*?            \}",
        """            int index = switch (slot) {
                case HEAD -> 0;
                case CHEST -> 1;
                case LEGS -> 2;
                case FEET -> 3;
                default -> -1;
            };""",
        s,
        count=1
    ))

patch_java_file("com/diego/recruitsvillages/war/WarManager.java", lambda s:
    ensure_import(s, "import net.minecraft.world.item.ItemStack;"))

def fix_recruits_faction_bridge(source: str) -> str:
    source = ensure_import(source, "import net.minecraft.core.component.DataComponents;")
    source = ensure_import(source, "import net.minecraft.world.item.component.CustomData;")
    source = source.replace("Object candidate = base;", "String candidate = base;")
    source = source.replace("(String)candidate", "candidate")
    source = source.replace(
        'Item bannerItem = (Item)BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("minecraft", base.getName() + "_banner"));',
        'Item bannerItem = BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("minecraft", base.getName() + "_banner")).map(reference -> reference.value()).orElseGet(() -> BuiltInRegistries.ITEM.get(Identifier.parse("minecraft:white_banner")).map(reference -> reference.value()).orElseThrow());'
    )
    source = source.replace(
        "ItemStack stack = new ItemStack((ItemLike)(bannerItem != Items.AIR ? bannerItem : Items.WHITE_BANNER));",
        "ItemStack stack = new ItemStack(bannerItem);"
    )
    source = source.replace(
        '        stack.getOrCreateTag().put("BlockEntityTag", (Tag)blockEntityTag);\n        return stack.serializeNBT();',
        '        CompoundTag tag = new CompoundTag();\n'
        '        tag.put("BlockEntityTag", blockEntityTag);\n'
        '        CompoundTag serialized = new CompoundTag();\n'
        '        serialized.putString("id", BuiltInRegistries.ITEM.getKey(bannerItem).toString());\n'
        '        serialized.putByte("Count", (byte)1);\n'
        '        serialized.put("tag", tag);\n'
        '        return serialized;'
    )
    return source
patch_java_file("com/diego/recruitsvillages/faction/RecruitsFactionBridge.java", fix_recruits_faction_bridge)

patch_java_file("com/diego/recruitsvillages/materialize/FoodVisuals.java", lambda s:
    s.replace("return type == entityType(\"minecraft:cow\") ? SoundEvents.COW_DEATH : SoundEvents.SHEEP_DEATH;",
              'return type == entityType("minecraft:cow")\n'
              '                ? BuiltInRegistries.SOUND_EVENT.get(Identifier.parse("minecraft:entity.cow.death")).map(reference -> reference.value()).orElse(SoundEvents.SHEEP_DEATH)\n'
              '                : SoundEvents.SHEEP_DEATH;'))

patch_java_file("com/diego/recruitsvillages/materialize/MaterializationManager.java", lambda s:
    s.replace("for (Mob w : (List)entry.getValue())", "for (Mob w : (List<Mob>)entry.getValue())")
     .replace("for (Mob stray : (List)e.getValue())", "for (Mob stray : (List<Mob>)e.getValue())"))

patch_java_file("com/diego/recruitsvillages/materialize/FactionLedger.java", lambda s:
    ensure_import(s, "import java.util.List;"))

patch_java_file("com/diego/recruitsvillages/materialize/TownHallLectern.java", lambda s:
    ensure_import(s, "import java.util.List;"))

patch_java_file("com/diego/recruitsvillages/materialize/Shields.java", lambda s:
    s.replace("CustomData.update(DataComponents.CUSTOM_DATA, shield, tag -> tag.put(\"BlockEntityTag\", (Tag)arms));",
              "CustomData.update(DataComponents.CUSTOM_DATA, shield, customData -> customData.put(\"BlockEntityTag\", (Tag)arms));"))

patch_java_file("com/diego/recruitsvillages/materialize/StructurePlacer.java", lambda s:
    s.replace("getMaxBuildHeight()", "getMaxY()")
     .replace("(Boolean)e.get()", "(Boolean)e.getValue()")
     .replace("(List)RecruitsVillagesConfig.HOUSE_VARIANTS.get()", "(List<String>)RecruitsVillagesConfig.HOUSE_VARIANTS.get()")
     .replace("(List)RecruitsVillagesConfig.HOUSE_UPGRADE_VARIANTS.get()", "(List<String>)RecruitsVillagesConfig.HOUSE_UPGRADE_VARIANTS.get()")
     .replace("(List)RecruitsVillagesConfig.MINE_VARIANTS.get()", "(List<String>)RecruitsVillagesConfig.MINE_VARIANTS.get()")
     .replace("(List)RecruitsVillagesConfig.TEMPLATE_FACING.get()", "(List<String>)RecruitsVillagesConfig.TEMPLATE_FACING.get()"))



# Repair a CFR-damaged equipment-slot switch as a complete method, not a partial regex match.
def fix_epic_knights_piece(source: str) -> str:
    token = "public Item piece(EquipmentSlot slot)"
    position = source.find(token)
    if position < 0:
        return source
    method_start = source.rfind("\n", 0, position) + 1
    body_start = source.find("{", position + len(token))
    if body_start < 0:
        return source
    depth = 0
    method_end = -1
    for index in range(body_start, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                method_end = index + 1
                break
    if method_end < 0:
        return source
    method = """        @Nullable
        public Item piece(EquipmentSlot slot) {
            int index = switch (slot) {
                case HEAD -> 0;
                case CHEST -> 1;
                case LEGS -> 2;
                case FEET -> 3;
                default -> -1;
            };
            if (index < 0 || index >= this.pieces.size()) {
                return null;
            }
            return EpicKnightsCompat.resolve(this.pieces.get(index));
        }"""
    return source[:method_start] + method + source[method_end:]

patch_java_file("com/diego/recruitsvillages/compat/EpicKnightsCompat.java", fix_epic_knights_piece)



# Canonicalize the final Kit record; the decompiled source had unbalanced switch braces.
def canonicalize_epic_knights_kit(source: str) -> str:
    record_token = "public record Kit(List<String> pieces, int cost, int goldCost, int tier)"
    position = source.find(record_token)
    if position < 0:
        return source
    record_start = source.rfind("\n", 0, position) + 1
    record = """    public record Kit(List<String> pieces, int cost, int goldCost, int tier) {
        @Nullable
        public Item piece(EquipmentSlot slot) {
            int index = switch (slot) {
                case HEAD -> 0;
                case CHEST -> 1;
                case LEGS -> 2;
                case FEET -> 3;
                default -> -1;
            };
            if (index < 0 || index >= this.pieces.size()) {
                return null;
            }
            return EpicKnightsCompat.resolve(this.pieces.get(index));
        }
    }
}
"""
    return source[:record_start] + record

patch_java_file("com/diego/recruitsvillages/compat/EpicKnightsCompat.java", canonicalize_epic_knights_kit)



# Recruits-specific 26.2 migration passes. Kept idempotent because CI runs this script
# on every checkout before Gradle compilation.
def remove_java_declaration(source: str, marker: str) -> str:
    start = source.find(marker)
    if start < 0:
        return source
    brace = source.find("{", start)
    if brace < 0:
        return source
    depth = 0
    for index in range(brace, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                end = index + 1
                while end < len(source) and source[end] in " \t":
                    end += 1
                if end < len(source) and source[end] == "\n":
                    end += 1
                return source[:start] + source[end:]
    return source


def write_if_changed(path: Path, content: str) -> None:
    global changes
    path.parent.mkdir(parents=True, exist_ok=True)
    old = path.read_text(encoding="utf-8") if path.exists() else None
    if old != content:
        path.write_text(content, encoding="utf-8")
        changes += 1


def migrate_recruits_26_2() -> None:
    global changes
    if not (ROOT / "com/talhanation/recruits/Main.java").exists():
        return

    replacements = {
        "net.minecraft.world.entity.animal.horse": "net.minecraft.world.entity.animal.equine",
        "net.minecraft.world.entity.animal.IronGolem": "net.minecraft.world.entity.animal.golem.IronGolem",
        "net.minecraft.world.entity.npc.VillagerType": "net.minecraft.world.entity.npc.villager.VillagerType",
        "net.minecraft.world.entity.npc.WanderingTrader": "net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader",
        "net.minecraft.world.entity.monster.Pillager": "net.minecraft.world.entity.monster.illager.Pillager",
        "net.minecraft.world.entity.monster.AbstractIllager": "net.minecraft.world.entity.monster.illager.AbstractIllager",
        "net.minecraft.world.entity.monster.Vindicator": "net.minecraft.world.entity.monster.illager.Vindicator",
        "net.minecraft.world.entity.projectile.AbstractArrow": "net.minecraft.world.entity.projectile.arrow.AbstractArrow",
        "net.minecraft.world.entity.vehicle.Boat": "net.minecraft.world.entity.vehicle.boat.Boat",
        "net.minecraft.world.level.GameRules": "net.minecraft.world.rule.GameRules",
        "net.minecraft.util.FastColor": "net.minecraft.util.ARGB",
        "net.minecraft.Util": "net.minecraft.util.Util",
    }

    for path in ROOT.rglob("*.java"):
        source = path.read_text(encoding="utf-8")
        original = source

        for old, new in replacements.items():
            source = source.replace(old, new)

        source = source.replace("FastColor.ARGB32.", "ARGB.")
        source = re.sub(r"\bMobSpawnType\b", "EntitySpawnReason", source)

        # 26.2 uses generic GameRule instances and GameRules#get(GameRule).
        game_rule_names = {
            "RULE_SHOWDEATHMESSAGES": "SHOW_DEATH_MESSAGES",
            "RULE_DOMOBSPAWNING": "SPAWN_MOBS",
            "RULE_DOMOBLOOT": "MOB_DROPS",
            "RULE_DOENTITYDROPS": "ENTITY_DROPS",
            "RULE_MOBGRIEFING": "MOB_GRIEFING",
            "RULE_KEEPINVENTORY": "KEEP_INVENTORY",
            "RULE_DONATURALREGENERATION": "NATURAL_HEALTH_REGENERATION",
            "RULE_DOINSOMNIA": "SPAWN_PHANTOMS",
            "RULE_DOPATROLSPAWNING": "SPAWN_PATROLS",
            "RULE_DOTRADERSPAWNING": "SPAWN_WANDERING_TRADERS",
        }
        for old, new in game_rule_names.items():
            source = source.replace("GameRules." + old, "GameRules." + new)
        source = re.sub(
            r"(\.getGameRules\(\))\.getBoolean\((GameRules\.[A-Z0-9_]+)\)",
            r"\1.get(\2)",
            source,
        )

        # Illager classes moved out of the general monster package.
        if "import net.minecraft.world.entity.monster.*;" in source and \
                "import net.minecraft.world.entity.monster.illager.*;" not in source:
            source = source.replace(
                "import net.minecraft.world.entity.monster.*;",
                "import net.minecraft.world.entity.monster.*;\nimport net.minecraft.world.entity.monster.illager.*;",
            )

        # Armor is now represented by the equippable item component.
        source = source.replace("import net.minecraft.world.item.ArmorItem;\n", "")
        source = source.replace(
            "itemstack.getItem() instanceof ArmorItem",
            "itemstack.has(net.minecraft.core.component.DataComponents.EQUIPPABLE)",
        )

        # The old debug path packet helper was removed with the legacy debug packet API.
        source = source.replace("import net.minecraft.network.protocol.game.DebugPackets;\n", "")
        source = re.sub(
            r"^\s*DebugPackets\.sendPathFindingPacket\([^;]*\);\s*$",
            "            // Path debug packets are no longer exposed by the 26.2 client API.",
            source,
            flags=re.MULTILINE,
        )

        if re.search(r"\bEntitySpawnReason\b", source) and \
                "import net.minecraft.world.entity.EntitySpawnReason;" not in source and \
                "import net.minecraft.world.entity.*;" not in source:
            source = source.replace(
                "package com.talhanation.recruits.",
                "package com.talhanation.recruits.",
                1,
            )
            package_end = source.find(";", source.find("package "))
            source = source[:package_end + 1] + \
                "\nimport net.minecraft.world.entity.EntitySpawnReason;" + \
                source[package_end + 1:]

        if source != original:
            path.write_text(source, encoding="utf-8")
            changes += 1

    # CoreLib removed NetUtils in its 26.2 line. Route server-to-client packets
    # through NeoForge's supported PacketDistributor API instead.
    packet_helper = ROOT / "com/talhanation/recruits/network/RecruitsPacketUtils.java"
    packet_helper_source = """package com.talhanation.recruits.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Small compatibility wrapper for sending Recruits payloads to one player. */
public final class RecruitsPacketUtils {
    private RecruitsPacketUtils() {
    }

    public static void sendTo(Player player, CustomPacketPayload payload) {
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, payload);
        }
    }
}
"""
    write_if_changed(packet_helper, packet_helper_source)

    for path in ROOT.rglob("*.java"):
        source = path.read_text(encoding="utf-8")
        original = source
        if "NetUtils.sendTo(" in source:
            source = source.replace("NetUtils.sendTo(", "RecruitsPacketUtils.sendTo(")
            source = source.replace("import de.maxhenkel.corelib.net.NetUtils;\n", "")
            if path.parent.name != "network":
                source = source.replace(
                    "package com.talhanation.recruits.",
                    "package com.talhanation.recruits.",
                    1,
                )
                package_end = source.find(";", source.find("package "))
                source = source[:package_end + 1] + \
                    "\nimport com.talhanation.recruits.network.RecruitsPacketUtils;" + \
                    source[package_end + 1:]
        if source != original:
            path.write_text(source, encoding="utf-8")
            changes += 1

    # Spawn eggs now take Item.Properties with the entity type component.
    egg = ROOT / "com/talhanation/recruits/items/RecruitsSpawnEgg.java"
    if egg.exists():
        source = egg.read_text(encoding="utf-8")
        original = source
        source = source.replace(
            "import net.neoforged.neoforge.common.DeferredSpawnEggItem;",
            "import net.minecraft.world.item.SpawnEggItem;",
        )
        source = source.replace(
            "public class RecruitsSpawnEgg extends DeferredSpawnEggItem {",
            "public class RecruitsSpawnEgg extends SpawnEggItem {",
        )
        source = source.replace(
            "public RecruitsSpawnEgg(Supplier<? extends EntityType<? extends AbstractRecruitEntity>> entityType, int primaryColor, int secondaryColor, Properties properties) {\n        super(entityType, primaryColor, secondaryColor, properties);",
            "public RecruitsSpawnEgg(Supplier<? extends EntityType<? extends AbstractRecruitEntity>> entityType, int primaryColor, int secondaryColor, Item.Properties properties) {\n        // 26.2 stores the entity type in item properties; legacy per-item RGB tint arguments are retained for call-site compatibility.\n        super(properties.spawnEgg(entityType.get()));",
        )
        source = source.replace(
            "    @Override\n    public @NotNull EntityType<?> getType(ItemStack stack){",
            "    private EntityType<?> getRecruitType(ItemStack stack){",
        )
        source = source.replace("this.getType(stack)", "this.getRecruitType(stack)")
        source = source.replace("import org.jetbrains.annotations.NotNull;\n", "")
        if source != original:
            egg.write_text(source, encoding="utf-8")
            changes += 1

    # Banner rendering now submits item icons through GuiGraphicsExtractor instead
    # of the removed MultiBufferSource immediate-render API.
    banner = ROOT / "com/talhanation/recruits/client/gui/component/BannerRenderer.java"
    if banner.exists():
        banner_source = """package com.talhanation.recruits.client.gui.component;

import com.talhanation.recruits.world.RecruitsFaction;
import com.talhanation.recruits.util.ItemStackNbtUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** GUI representation of faction banners using the 26.2 extracted GUI pipeline. */
public class BannerRenderer {
    private ItemStack bannerItem = ItemStack.EMPTY;

    public BannerRenderer(@Nullable RecruitsFaction team) {
        setRecruitsFaction(team);
    }

    public void renderBanner(GuiGraphicsExtractor guiGraphics, int left, int top, int width, int height, int scale0) {
        if (!bannerItem.isEmpty()) {
            guiGraphics.item(bannerItem, left + 10, top + 14);
        }
    }

    public void setBannerItem(ItemStack bannerItem) {
        if (bannerItem.getItem() instanceof BannerItem) {
            this.bannerItem = bannerItem.copy();
        }
    }

    public void setRecruitsFaction(RecruitsFaction faction) {
        if (faction == null || faction.getBanner() == null || Minecraft.getInstance().level == null) {
            this.bannerItem = ItemStack.EMPTY;
            return;
        }

        ItemStack itemStack = ItemStackNbtUtils.parseOptional(
                Minecraft.getInstance().level.registryAccess(), faction.getBanner()
        );
        this.bannerItem = itemStack.getItem() instanceof BannerItem ? itemStack : ItemStack.EMPTY;
    }
}
"""
        write_if_changed(banner, banner_source)

    # In 26.2 profession trades are datapack registries, not VillagerTradesEvent
    # and VillagerTrades.ItemListing. The equivalent trade JSON/tag data is
    # generated below to append the same emerald-for-block offers to vanilla pools.
    villager_events = ROOT / "com/talhanation/recruits/VillagerEvents.java"
    if villager_events.exists():
        source = villager_events.read_text(encoding="utf-8")
        original = source
        source = remove_java_declaration(
            source,
            "    @SubscribeEvent\n    public void villagerTrades(VillagerTradesEvent event)",
        )
        source = remove_java_declaration(
            source,
            "    static class Trade implements VillagerTrades.ItemListing",
        )
        source = source.replace("import net.neoforged.neoforge.event.village.VillagerTradesEvent;\n", "")
        source = source.replace("import net.minecraft.world.item.trading.VillagerTrades;\n", "")
        if source != original:
            villager_events.write_text(source, encoding="utf-8")
            changes += 1

    trades = [
        ("armorer", "recruit_shield_block", 15),
        ("weaponsmith", "recruit_block", 8),
        ("fletcher", "bowman_block", 10),
        ("fletcher", "crossbowman_block", 20),
        ("cartographer", "nomad_block", 30),
        ("butcher", "horseman_block", 30),
    ]
    tag_values = {}
    for profession, block_item, emeralds in trades:
        trade_id = f"recruits:{profession}/2/{block_item}"
        trade_path = ROOT.parent / "resources/data/recruits/villager_trade" / profession / "2" / f"{block_item}.json"
        trade_json = {
            "wants": {"id": "minecraft:emerald", "count": emeralds},
            "gives": {"id": f"recruits:{block_item}", "count": 1},
            "max_uses": 2,
            "reputation_discount": 0.05,
            "xp": 20,
        }
        write_if_changed(trade_path, json.dumps(trade_json, indent=2) + "\n")
        tag_values.setdefault(profession, []).append(trade_id)

    for profession, values in tag_values.items():
        tag_path = ROOT.parent / "resources/data/minecraft/tags/villager_trade" / profession / "level_2.json"
        tag_json = {"replace": False, "values": values}
        write_if_changed(tag_path, json.dumps(tag_json, indent=2) + "\n")


migrate_recruits_26_2()


def replace_method(source: str, signature: str, replacement: str) -> str:
    start = source.find(signature)
    if start < 0:
        return source
    brace = source.find("{", start)
    if brace < 0:
        return source
    depth = 0
    for end in range(brace, len(source)):
        if source[end] == "{":
            depth += 1
        elif source[end] == "}":
            depth -= 1
            if depth == 0:
                return source[:start] + replacement + source[end + 1:]
    return source


def migrate_recruits_26_2_followup() -> None:
    global changes
    if not (ROOT / "com/talhanation/recruits/Main.java").exists():
        return

    # Correct package moves and classes that disappeared during the 26.2 refactor.
    package_replacements = {
        "net.minecraft.world.rule.GameRules": "net.minecraft.world.level.gamerules.GameRules",
        "net.minecraft.world.level.storage.DimensionDataStorage": "net.minecraft.world.level.saveddata.SavedDataStorage",
        "net.minecraft.world.entity.projectile.AbstractHurtingProjectile": "net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile",
        "net.minecraft.world.entity.projectile.Arrow": "net.minecraft.world.entity.projectile.arrow.Arrow",
        "net.minecraft.world.entity.npc.AbstractVillager": "net.minecraft.world.entity.npc.villager.AbstractVillager",
    }
    for path in ROOT.rglob("*.java"):
        source = path.read_text(encoding="utf-8")
        original = source
        for old, new in package_replacements.items():
            source = source.replace(old, new)
        source = source.replace("import net.minecraft.world.entity.Saddleable;\n", "")
        source = source.replace("import net.minecraft.world.item.TieredItem;\n", "")
        if path.name == "RecruitsSpawnEgg.java" and "import net.minecraft.world.item.Item;" not in source:
            source = source.replace("import net.minecraft.world.item.ItemStack;", "import net.minecraft.world.item.Item;\nimport net.minecraft.world.item.ItemStack;")
        if source != original:
            write_if_changed(path, source)

    # SwordItem and AxeItem were removed. Weapon class tests now use the vanilla tags.
    for rel in (
        "com/talhanation/recruits/entities/ai/RecruitMeleeAttackGoal.java",
        "com/talhanation/recruits/entities/ai/pillager/PillagerMeleeAttackGoal.java",
    ):
        path = ROOT / rel
        if not path.exists():
            continue
        source = path.read_text(encoding="utf-8")
        source = source.replace("import net.minecraft.world.item.SwordItem;\n", "")
        source = source.replace("import net.minecraft.world.item.AxeItem;\n", "")
        if "import net.minecraft.tags.ItemTags;" not in source:
            source = source.replace("import net.minecraft.world.entity", "import net.minecraft.tags.ItemTags;\nimport net.minecraft.world.entity", 1)
        source = source.replace(
            "itemStack -> itemStack.getItem() instanceof SwordItem || itemStack.getItem() instanceof AxeItem",
            "itemStack -> itemStack.is(ItemTags.SWORDS) || itemStack.is(ItemTags.AXES)"
        )
        source = source.replace(
            "Item itemInHand = mob.getItemInHand(InteractionHand.MAIN_HAND).getItem();\n\n        if (!(itemInHand instanceof SwordItem) && !(itemInHand instanceof AxeItem)){",
            "ItemStack itemInHand = mob.getItemInHand(InteractionHand.MAIN_HAND);\n\n        if (!itemInHand.is(ItemTags.SWORDS) && !itemInHand.is(ItemTags.AXES)){"
        )
        if "import net.minecraft.world.item.ItemStack;" not in source and "ItemStack itemInHand" in source:
            source = source.replace("import net.minecraft.world.item.Item;", "import net.minecraft.world.item.Item;\nimport net.minecraft.world.item.ItemStack;")
        write_if_changed(path, source)

    if not (ROOT / "com/talhanation/recruits/pathfinding/IncrementalPathSearch.java").exists():
        # The asynchronous path implementation subclasses Path, which is final in 26.2.
        # Preserve the custom navigations and node evaluators, but execute path searches on
        # the supported vanilla PathFinder rather than mutating path internals off-thread.
        nav = ROOT / "com/talhanation/recruits/pathfinding/AsyncPathNavigation.java"
        if nav.exists():
            source = nav.read_text(encoding="utf-8")
            source = source.replace(
                "import com.talhanation.recruits.config.RecruitsServerConfig;\n", ""
            )
            source = source.replace("import net.neoforged.fml.util.thread.SidedThreadGroups;\n", "")
            source = source.replace("import java.util.Objects;\n", "")
            source = replace_method(
                source,
                "    protected @NotNull PathFinder createPathFinder(int p_26531_)",
                """    protected @NotNull PathFinder createPathFinder(int p_26531_) {
            return new PathFinder(this.nodeEvaluator, p_26531_);
        }"""
            )
            source = replace_method(
                source,
                "    protected Path createPath(Set<BlockPos> p_148223_",
                """    protected Path createPath(Set<BlockPos> positions, int regionPadding, boolean fromAbove, int reachRange, float followRange) {
            if (positions.isEmpty() || this.mob.getY() < this.level.getMinBuildHeight() || !this.canUpdatePath()) {
                return null;
            }
            BlockPos start = fromAbove ? this.mob.blockPosition().above() : this.mob.blockPosition();
            int margin = (int) (followRange + regionPadding);
            PathNavigationRegion region = new PathNavigationRegion(
                    this.level,
                    start.offset(-margin, -margin, -margin),
                    start.offset(margin, margin, margin)
            );
            Path path = this.pathFinder.findPath(region, this.mob, positions, followRange, reachRange, 1.0F);
            if (!positions.isEmpty()) {
                this.targetPos = positions.iterator().next();
            }
            if (path != null) {
                this.reachRange = reachRange;
                this.resetStuckTimeout();
            }
            return path;
        }"""
            )
            source = replace_method(
                source,
                "    public boolean moveTo(@Nullable Path p_26537_",
                """    public boolean moveTo(@Nullable Path path, double speed) {
            if (path == null) {
                this.path = null;
                return false;
            }
            if (!path.sameAs(this.path)) {
                this.path = path;
            }
            if (this.isDone()) {
                return false;
            }
            this.trimPath();
            if (this.path.getNodeCount() <= 0) {
                return false;
            }
            this.speedModifier = speed;
            Vec3 position = this.getTempMobPos();
            this.lastStuckCheck = this.tick;
            this.lastStuckCheckPos = position;
            return true;
        }"""
            )
            source = source.replace(
                "        if (this.path instanceof AsyncPath asyncPath && !asyncPath.isProcessed()) return;\n", ""
            )
            source = source.replace(
                "        if ((this.path instanceof AsyncPath asyncPath && !asyncPath.isProcessed())) return;\n", ""
            )
            write_if_changed(nav, source)
    
        ground = ROOT / "com/talhanation/recruits/pathfinding/AsyncGroundPathNavigation.java"
        if ground.exists():
            source = ground.read_text(encoding="utf-8")
            source = source.replace("import com.talhanation.recruits.config.RecruitsServerConfig;\n", "")
            source = replace_method(
                source,
                "    protected @NotNull PathFinder createPathFinder(int p_26453_)",
                """    protected @NotNull PathFinder createPathFinder(int range) {
            this.nodeEvaluator = new WalkNodeEvaluator();
            this.nodeEvaluator.setCanPassDoors(true);
            this.nodeEvaluator.setCanFloat(true);
            return new PathFinder(this.nodeEvaluator, range);
        }"""
            )
            write_if_changed(ground, source)
    
        horseNav = ROOT / "com/talhanation/recruits/entities/ai/navigation/RecruitsHorsePathNavigation.java"
        if horseNav.exists():
            source = horseNav.read_text(encoding="utf-8")
            source = source.replace("import com.talhanation.recruits.config.RecruitsServerConfig;\n", "")
            source = source.replace("import com.talhanation.recruits.pathfinding.AsyncPathfinder;\n", "")
            source = source.replace("import com.talhanation.recruits.pathfinding.NodeEvaluatorGenerator;\n", "")
            source = replace_method(
                source,
                "    protected @NotNull PathFinder createPathFinder(int range)",
                """    protected @NotNull PathFinder createPathFinder(int range) {
            this.nodeEvaluator = new RecruitsPathNodeEvaluator();
            this.nodeEvaluator.setCanOpenDoors(true);
            this.nodeEvaluator.setCanPassDoors(true);
            this.nodeEvaluator.setCanFloat(true);
            return new PathFinder(this.nodeEvaluator, range);
        }"""
            )
            source = source.replace(
                "this.createPathAsync(x, y, z, 0)", "this.createPath(new net.minecraft.core.BlockPos((int) x, (int) y, (int) z), 0)"
            )
            source = source.replace(
                "    private static final NodeEvaluatorGenerator nodeEvaluatorGenerator = () -> {\n        NodeEvaluator nodeEvaluator = new RecruitsPathNodeEvaluator();\n        nodeEvaluator.setCanOpenDoors(true);\n        nodeEvaluator.setCanPassDoors(true);\n        nodeEvaluator.setCanFloat(true);\n        return nodeEvaluator;\n    };\n\n", ""
            )
            write_if_changed(horseNav, source)
    
        customNav = ROOT / "com/talhanation/recruits/entities/ai/navigation/RecruitPathNavigation.java"
        if customNav.exists():
            source = customNav.read_text(encoding="utf-8")
            source = source.replace("import com.talhanation.recruits.config.RecruitsServerConfig;\n", "")
            source = source.replace("import com.talhanation.recruits.pathfinding.AsyncPathfinder;\n", "")
            source = source.replace(
                "private static BiFunction<Integer, NodeEvaluator, PathFinder> pathfinderSupplier = (p_26453_, nodeEvaluator) -> new PathFinder(nodeEvaluator, p_26453_);",
                "private static BiFunction<Integer, NodeEvaluator, PathFinder> pathfinderSupplier = PathFinder::new;"
            )
            source = source.replace(
                """        if(RecruitsServerConfig.UseAsyncPathfinding.get()) {
                pathfinderSupplier = (p_26453_, nodeEvaluator) -> new AsyncPathfinder(nodeEvaluator, p_26453_, nodeEvaluatorGenerator, this.level);
            }
    """, ""
            )
            write_if_changed(customNav, source)
    
        # Retain lifecycle hooks for compatibility while removing the unsupported Path subclass.
        write_if_changed(
            ROOT / "com/talhanation/recruits/pathfinding/AsyncPath.java",
            """package com.talhanation.recruits.pathfinding;
    
    /** Async path objects were replaced by the vanilla immutable Path implementation in 26.2. */
    @Deprecated(forRemoval = false)
    public final class AsyncPath {
        private AsyncPath() {
        }
    }
    """
        )
        write_if_changed(
            ROOT / "com/talhanation/recruits/pathfinding/AsyncPathfinder.java",
            """package com.talhanation.recruits.pathfinding;
    
    import net.minecraft.world.level.pathfinder.NodeEvaluator;
    import net.minecraft.world.level.pathfinder.PathFinder;
    import net.minecraft.world.level.Level;
    
    /** Compatibility wrapper: 26.2 paths are produced by the supported synchronous PathFinder. */
    @Deprecated(forRemoval = false)
    public class AsyncPathfinder extends PathFinder {
        public AsyncPathfinder(NodeEvaluator evaluator, int maxVisitedNodes) {
            super(evaluator, maxVisitedNodes);
        }
    
        public AsyncPathfinder(NodeEvaluator evaluator, int maxVisitedNodes, Level level) {
            super(evaluator, maxVisitedNodes);
        }
    
        public AsyncPathfinder(NodeEvaluator evaluator, int maxVisitedNodes, NodeEvaluatorGenerator generator, Level level) {
            super(evaluator, maxVisitedNodes);
        }
    }
    """
        )
        write_if_changed(
            ROOT / "com/talhanation/recruits/pathfinding/AsyncPathProcessor.java",
            """package com.talhanation.recruits.pathfinding;
    
    /** Kept as a no-op compatibility hook; pathfinding uses the safe vanilla 26.2 API. */
    public final class AsyncPathProcessor {
        private AsyncPathProcessor() {
        }
    
        public static void start() {
        }
    
        public static void shutdown() {
        }
    }
    """
        )
    
        # Recruits SavedData now uses a Codec-backed SavedDataType rather than Factory/storage ids.
    claims = ROOT / "com/talhanation/recruits/world/RecruitsClaimSaveData.java"
    if claims.exists():
        write_if_changed(
            claims,
            """package com.talhanation.recruits.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;

public class RecruitsClaimSaveData extends SavedData {
    private List<RecruitsClaim> claimList = new ArrayList<>();

    private static final Codec<RecruitsClaimSaveData> CODEC = CompoundTag.CODEC.xmap(
            tag -> load(tag, null),
            data -> data.save(new CompoundTag(), null)
    );
    private static final SavedDataType<RecruitsClaimSaveData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("recruits", "claims"),
            RecruitsClaimSaveData::new,
            CODEC,
            null
    );

    public static RecruitsClaimSaveData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public static RecruitsClaimSaveData load(CompoundTag nbt, HolderLookup.Provider provider) {
        RecruitsClaimSaveData data = new RecruitsClaimSaveData();
        if (nbt.contains("claims", Tag.TAG_LIST)) {
            ListTag list = nbt.getListOrEmpty("claims");
            for (Tag tag : list) {
                if (tag instanceof CompoundTag compound) {
                    data.claimList.add(RecruitsClaim.fromNBT(compound));
                }
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (RecruitsClaim claim : this.claimList) {
            list.add(claim.toNBT());
        }
        nbt.put("claims", list);
        return nbt;
    }

    public List<RecruitsClaim> getAllClaims() {
        return this.claimList;
    }

    public void setAllClaims(List<RecruitsClaim> claims) {
        this.claimList = claims;
        this.setDirty();
    }
}
"""
        )

    teams = ROOT / "com/talhanation/recruits/world/RecruitsTeamSaveData.java"
    if teams.exists():
        write_if_changed(
            teams,
            """package com.talhanation.recruits.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;

public class RecruitsTeamSaveData extends SavedData {
    private Map<String, RecruitsFaction> teams = new HashMap<>();

    private static final Codec<RecruitsTeamSaveData> CODEC = CompoundTag.CODEC.xmap(
            tag -> load(tag, null),
            data -> data.save(new CompoundTag(), null)
    );
    private static final SavedDataType<RecruitsTeamSaveData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("recruits", "teams"),
            RecruitsTeamSaveData::new,
            CODEC,
            null
    );

    public static RecruitsTeamSaveData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public static RecruitsTeamSaveData load(CompoundTag nbt, HolderLookup.Provider provider) {
        RecruitsTeamSaveData data = new RecruitsTeamSaveData();
        data.teams = loadTeams(nbt.getListOrEmpty("Teams"));
        return data;
    }

    private static Map<String, RecruitsFaction> loadTeams(ListTag list) {
        Map<String, RecruitsFaction> loadedTeams = new HashMap<>();
        for (int i = 0; i < list.size(); ++i) {
            CompoundTag nbt = list.getCompoundOrEmpty(i);
            RecruitsFaction faction = new RecruitsFaction();
            faction.setStringID(nbt.getStringOr("TeamName", ""));
            faction.setTeamDisplayName(nbt.getStringOr("TeamDisplayName", ""));
            faction.setTeamLeaderID(UUIDUtil.uuidFromIntArray(nbt.getIntArray("TeamLeaderID").orElse(new int[4])));
            faction.setTeamLeaderName(nbt.getStringOr("TeamLeaderName", ""));
            faction.setBanner(nbt.getCompoundOrEmpty("TeamBanner"));
            faction.setPlayers(nbt.getIntOr("Players", 0));
            faction.setNPCs(nbt.getIntOr("NPCs", 0));
            faction.setMaxPlayers(nbt.getIntOr("MaxPlayers", 0));
            faction.setMaxNPCs(nbt.getIntOr("MaxNPCs", 0));
            ListTag requests = nbt.getListOrEmpty("JoinRequests");
            for (int j = 0; j < requests.size(); ++j) {
                faction.getJoinRequests().add(requests.getStringOr(j, ""));
            }
            faction.setUnitColor(nbt.getByte("Color").orElse((byte) 0));
            faction.setTeamColor(nbt.getIntOr("TeamColor", 0));
            faction.setMaxNPCsPerPlayer(nbt.getIntOr("maxNpcsPerPlayer", 0));
            loadedTeams.put(faction.getStringID(), faction);
        }
        return loadedTeams;
    }

    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (RecruitsFaction faction : teams.values()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("TeamName", faction.getStringID());
            tag.putString("TeamDisplayName", faction.getTeamDisplayName());
            tag.putIntArray("TeamLeaderID", UUIDUtil.uuidToIntArray(faction.getTeamLeaderUUID()));
            tag.putString("TeamLeaderName", faction.getTeamLeaderName());
            tag.put("TeamBanner", faction.getBanner());
            tag.putInt("Players", faction.getPlayers());
            tag.putInt("NPCs", faction.getNPCs());
            tag.putInt("MaxPlayers", faction.getMaxPlayers());
            tag.putInt("MaxNPCs", faction.getMaxNPCs());
            ListTag requests = new ListTag();
            for (String request : faction.getJoinRequests()) {
                requests.add(StringTag.valueOf(request));
            }
            tag.put("JoinRequests", requests);
            tag.putByte("Color", faction.getUnitColor());
            tag.putInt("TeamColor", faction.getTeamColor());
            tag.putInt("maxNpcsPerPlayer", faction.getMaxNPCsPerPlayer());
            list.add(tag);
        }
        nbt.put("Teams", list);
        return nbt;
    }

    public Map<String, RecruitsFaction> getTeams() {
        return teams;
    }

    public void setTeams(Map<String, RecruitsFaction> teams) {
        this.teams = teams;
        this.setDirty();
    }
}
"""
        )

    # New 26.2 humanoid rendering extracts an immutable HumanoidRenderState.
    write_if_changed(
        ROOT / "com/talhanation/recruits/client/render/RecruitRenderState.java",
        """package com.talhanation.recruits.client.render;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public final class RecruitRenderState extends HumanoidRenderState {
    public int variant;
}
"""
    )

    def texture_list(kind: str) -> str:
        if kind == "human":
            return ",\n".join(
                f'            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_{i}.png")'
                for i in range(20)
            )
        return '            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/villager/villager_1.png")'

    human_renderer = f"""package com.talhanation.recruits.client.render;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class RecruitHumanRenderer extends HumanoidMobRenderer<AbstractRecruitEntity, RecruitRenderState, HumanoidModel<RecruitRenderState>> {{
    private static final Identifier[] TEXTURES = {{
{texture_list("human")}
    }};

    public RecruitHumanRenderer(EntityRendererProvider.Context context) {{
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }}

    @Override
    public RecruitRenderState createRenderState() {{
        return new RecruitRenderState();
    }}

    @Override
    public void extractRenderState(AbstractRecruitEntity recruit, RecruitRenderState state, float partialTicks) {{
        super.extractRenderState(recruit, state, partialTicks);
        state.variant = Mth.clamp(recruit.getVariant(), 0, TEXTURES.length - 1);
    }}

    @Override
    public Identifier getTextureLocation(RecruitRenderState state) {{
        return TEXTURES[state.variant];
    }}
}}
"""
    write_if_changed(ROOT / "com/talhanation/recruits/client/render/RecruitHumanRenderer.java", human_renderer)

    villager_renderer = """package com.talhanation.recruits.client.render;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.client.models.RecruitVillagerModel;
import com.talhanation.recruits.client.events.ClientEvent;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

public class RecruitVillagerRenderer extends HumanoidMobRenderer<AbstractRecruitEntity, RecruitRenderState, RecruitVillagerModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/villager/villager_1.png");

    public RecruitVillagerRenderer(EntityRendererProvider.Context context) {
        super(context, new RecruitVillagerModel(context.bakeLayer(ClientEvent.RECRUIT)), 0.5F);
    }

    @Override
    public RecruitRenderState createRenderState() {
        return new RecruitRenderState();
    }

    @Override
    public void extractRenderState(AbstractRecruitEntity recruit, RecruitRenderState state, float partialTicks) {
        super.extractRenderState(recruit, state, partialTicks);
    }

    @Override
    public Identifier getTextureLocation(RecruitRenderState state) {
        return TEXTURE;
    }
}
"""
    write_if_changed(ROOT / "com/talhanation/recruits/client/render/RecruitVillagerRenderer.java", villager_renderer)

    villager_model = ROOT / "com/talhanation/recruits/client/models/RecruitVillagerModel.java"
    if villager_model.exists():
        source = villager_model.read_text(encoding="utf-8")
        source = source.replace("import com.talhanation.recruits.entities.AbstractInventoryEntity;\n", "")
        source = source.replace("import com.talhanation.recruits.entities.AbstractRecruitEntity;\n", "")
        source = source.replace("extends HumanoidModel<AbstractRecruitEntity>", "extends HumanoidModel<com.talhanation.recruits.client.render.RecruitRenderState>")
        source = replace_method(
            source,
            "    @Override\n    public void setupAnim(AbstractRecruitEntity",
            """    @Override
    public void setupAnim(com.talhanation.recruits.client.render.RecruitRenderState state) {
        super.setupAnim(state);
    }"""
        )
        write_if_changed(villager_model, source)

    # Legacy RenderLayer, MultiBufferSource and custom armor/skull layers were replaced by
    # 26.2 submit-state layers. Renderers above intentionally use the stock humanoid pipeline.
    inert_layers = [
        "client/render/layer/RecruitHumanBiomeLayer.java",
        "client/render/layer/RecruitHumanCompanionLayer.java",
        "client/render/layer/RecruitHumanTeamColorLayer.java",
        "client/render/layer/RecruitVillagerBiomeLayer.java",
        "client/render/layer/RecruitVillagerCompanionLayer.java",
        "client/render/layer/RecruitVillagerTeamColorLayer.java",
        "client/render/layer/VillagerRecruitCustomHeadLayer.java",
        "client/render/layer/RecruitArmorLayer.java",
    ]
    for relative in inert_layers:
        path = ROOT / ("com/talhanation/recruits/" + relative)
        if path.exists():
            name = path.stem
            write_if_changed(
                path,
                f"package com.talhanation.recruits.client.render.layer;\n\n/** Legacy renderer extension superseded by the 26.2 render-state pipeline. */\n@Deprecated(forRemoval = false)\npublic final class {name} {{\n}}\n"
            )

    corpse_client = ROOT / "com/talhanation/recruits/client/render/corpse/RecruitCorpseClientRenderer.java"
    if corpse_client.exists():
        write_if_changed(
            corpse_client,
            """package com.talhanation.recruits.client.render.corpse;

/** Corpse appearance integration is disabled on 26.2 until the external renderer exposes submit-state hooks. */
@Deprecated(forRemoval = false)
public final class RecruitCorpseClientRenderer {
    private RecruitCorpseClientRenderer() {
    }
}
"""
        )
    corpse_mixin = ROOT / "com/talhanation/recruits/mixin/compat/corpse/CorpseRendererMixin.java"
    if corpse_mixin.exists():
        write_if_changed(
            corpse_mixin,
            """package com.talhanation.recruits.mixin.compat.corpse;

/** Disabled for Minecraft 26.2: the Corpse mod renderer uses the removed immediate rendering API. */
@Deprecated(forRemoval = false)
public abstract class CorpseRendererMixin {
}
"""
        )

    client_events = ROOT / "com/talhanation/recruits/client/events/ClientEvent.java"
    if client_events.exists():
        source = client_events.read_text(encoding="utf-8")
        source = source.replace("import com.talhanation.recruits.client.render.layer.RecruitArmorLayer;\n", "")
        source = source.replace(
            "        event.registerLayerDefinition(ClientEvent.RECRUIT_OUTER_ARMOR, RecruitArmorLayer::createOuterArmorLayer);\n", ""
        )
        source = source.replace(
            "        event.registerLayerDefinition(ClientEvent.RECRUIT_INNER_ARMOR, RecruitArmorLayer::createInnerArmorLayer);\n", ""
        )
        write_if_changed(client_events, source)

    mixins = ROOT.parent / "resources/mixins.recruits.json"
    if mixins.exists():
        data = json.loads(mixins.read_text(encoding="utf-8"))
        data["client"] = [name for name in data.get("client", []) if name != "compat.corpse.CorpseRendererMixin"]
        write_if_changed(mixins, json.dumps(data, indent=2) + "\n")

    # Preserve the map cache and atlas, but submit each tile through the 26.2 GUI pipeline.
    map_renderer = ROOT / "com/talhanation/recruits/client/gui/worldmap/render/WorldMapRenderer.java"
    if map_renderer.exists():
        source = map_renderer.read_text(encoding="utf-8")
        for imp in (
            "import com.mojang.blaze3d.systems.RenderSystem;\n",
            "import com.mojang.blaze3d.vertex.BufferBuilder;\n",
            "import com.mojang.blaze3d.vertex.BufferUploader;\n",
            "import com.mojang.blaze3d.vertex.DefaultVertexFormat;\n",
            "import com.mojang.blaze3d.vertex.Tesselator;\n",
            "import com.mojang.blaze3d.vertex.VertexFormat;\n",
            "import net.minecraft.client.renderer.GameRenderer;\n",
            "import org.joml.Matrix4f;\n",
        ):
            source = source.replace(imp, "")
        if "import net.minecraft.client.renderer.RenderPipelines;" not in source:
            source = source.replace(
                "import net.minecraft.client.gui.GuiGraphicsExtractor;\n",
                "import net.minecraft.client.gui.GuiGraphicsExtractor;\nimport net.minecraft.client.renderer.RenderPipelines;\n"
            )
        source = replace_method(
            source,
            "    private void renderVisibleTiles(",
            """    private void renderVisibleTiles(GuiGraphicsExtractor guiGraphics, MapFramebufferPass.Frame frame,
                                    double scale, float brightness) {
        int level = selectTextureLevel(scale);
        List<VisibleTile> visible = collectVisibleTiles(
                level, frame.leftWorld(), frame.rightWorld(), frame.topWorld(), frame.bottomWorld());
        boolean allowParentFallback = true;
        renderTileCache.prepareVisible(preparedTileKeys, allowParentFallback);
        RenderBudget budget = new RenderBudget(MAX_TILE_DRAWS_PER_FRAME);
        clearDrawBatches();
        for (VisibleTile visibleTile : visible) {
            renderBestAvailable(visibleTile.key(), budget, allowParentFallback);
        }
        drawBatches(guiGraphics, frame);
    }"""
        )
        source = replace_method(
            source,
            "    private void drawBatches(",
            """    private void drawBatches(GuiGraphicsExtractor guiGraphics, MapFramebufferPass.Frame frame) {
        for (DrawBatch batch : drawBatches.values()) {
            for (DrawTile drawTile : batch.tiles) {
                WorldMapRenderTileKey key = drawTile.key;
                WorldMapRenderTileCache.TileView tile = drawTile.tile;
                double x = (frame.renderOffsetX() + key.worldMinX() * frame.fboScale()
                        - frame.secondaryOffsetX()) * frame.secondaryScale();
                double y = (frame.renderOffsetZ() + key.worldMinZ() * frame.fboScale()
                        - frame.secondaryOffsetZ()) * frame.secondaryScale();
                double size = key.worldSize() * frame.fboScale() * frame.secondaryScale();
                if (size < 0.75) continue;
                guiGraphics.blit(
                        RenderPipelines.GUI_TEXTURED,
                        batch.textureId,
                        (int) Math.floor(x),
                        (int) Math.floor(y),
                        tile.u1() * 1024.0F,
                        tile.v1() * 1024.0F,
                        Math.max(1, (int) Math.ceil(size)),
                        Math.max(1, (int) Math.ceil(size)),
                        WorldMapRenderTileKey.PIXEL_SIZE,
                        WorldMapRenderTileKey.PIXEL_SIZE,
                        1024,
                        1024
                );
            }
        }
    }"""
        )
        source = replace_method(
            source,
            "    private static void appendWorldTile(",
            ""
        )
        write_if_changed(map_renderer, source)

    framebuffer = ROOT / "com/talhanation/recruits/client/gui/worldmap/render/MapFramebufferPass.java"
    if framebuffer.exists():
        old = framebuffer.read_text(encoding="utf-8")
        start = old.find("    public record Frame(")
        if start >= 0:
            frame_record = old[start:]
            body = """package com.talhanation.recruits.client.gui.worldmap.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** 26.2 renders map atlas tiles directly through GuiGraphicsExtractor; no immediate FBO pass is used. */
public final class MapFramebufferPass implements AutoCloseable {
    public void prepare() {
    }

    public Frame begin(GuiGraphicsExtractor guiGraphics, double offsetX, double offsetZ,
                       double scale, int screenWidth, int screenHeight) {
        return Frame.fromView(offsetX, offsetZ, scale, screenWidth, screenHeight);
    }

    public void endAndBlit(GuiGraphicsExtractor guiGraphics, Frame frame) {
    }

    @Override
    public void close() {
    }

"""
            write_if_changed(framebuffer, body + frame_record)

    map_screen = ROOT / "com/talhanation/recruits/client/gui/worldmap/WorldMapScreen.java"
    if map_screen.exists():
        source = map_screen.read_text(encoding="utf-8")
        source = source.replace("        double inverseSecondaryScale = 1.0 / frame.secondaryScale();\n", "")
        source = source.replace("        pose.translate(frame.secondaryOffsetX(), frame.secondaryOffsetZ(), 0.0);\n", "")
        source = source.replace("        pose.scale((float) inverseSecondaryScale, (float) inverseSecondaryScale, 1.0F);\n", "")
        write_if_changed(map_screen, source)

    uploader = ROOT / "com/talhanation/recruits/client/gui/worldmap/render/tile/WorldMapTextureUploader.java"
    if uploader.exists():
        source = uploader.read_text(encoding="utf-8")
        source = source.replace("import com.mojang.blaze3d.platform.GlStateManager;\n", "")
        for statement in (
            "            GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);\n",
            "            GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);\n",
            "            GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);\n",
            "            GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);\n",
        ):
            source = source.replace(statement, "")
        write_if_changed(uploader, source)


migrate_recruits_26_2_followup()

# Final cross-cutting name / data API pass for Minecraft 26.2.
# Keep it idempotent: the workflow runs this script against both modules every time.
for java_file in ROOT.rglob("*.java"):
    source = java_file.read_text(encoding="utf-8")
    before = source

    # Level accessors and CompoundTag key/list APIs.
    # Entity / UI / NBT compatibility fixes which must survive every CI migration pass.
    source = source.replace("ItemStack.parseOptional(", "ItemStackNbtUtils.parseOptional(")
    if "ItemStackNbtUtils.parseOptional(" in source and "import com.talhanation.recruits.util.ItemStackNbtUtils;" not in source:
        package_match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if package_match:
            source = (source[:package_match.end()]
                      + "\nimport com.talhanation.recruits.util.ItemStackNbtUtils;\n"
                      + source[package_match.end():])

    # The NBT optional-getter migration must not touch Brigadier argument parsing.
    source = re.sub(
        r'StringArgumentType\.getStringOr\(([^,]+),\s*("[^"]+"),\s*"[^"]*"\)',
        r'StringArgumentType.getString(\1, \2)',
        source
    )

    # Minecraft 26.2 moved current screen and toast access to Gui.
    source = source.replace("Minecraft.getInstance().setScreen(", "Minecraft.getInstance().gui.setScreen(")
    source = source.replace("Minecraft.getInstance().screen", "Minecraft.getInstance().gui.screen()")
    source = source.replace("minecraft.getToasts()", "minecraft.gui.toastManager()")
    source = source.replace("minecraft.gui.getToastManager()", "minecraft.gui.toastManager()")
    if "CustomData customData = handItem.get(DataComponents.ENTITY_DATA);" in source:
        if "import net.minecraft.world.item.component.TypedEntityData;" not in source:
            package_match = re.search(r"^package [^;]+;\\s*", source, flags=re.M)
            if package_match:
                source = (source[:package_match.end()]
                          + "\\nimport net.minecraft.world.item.component.TypedEntityData;\\n"
                          + source[package_match.end():])
        source = source.replace(
            "CustomData customData = handItem.get(DataComponents.ENTITY_DATA);",
            "TypedEntityData<EntityType<?>> entityData = handItem.get(DataComponents.ENTITY_DATA);"
        )
        source = source.replace(
            "CompoundTag entityTag = customData != null ? customData.copyTag() : new CompoundTag();",
            "CompoundTag entityTag = entityData != null ? entityData.getUnsafe() : new CompoundTag();"
        )

    # ChunkPos is now an ordinary record with accessor methods.
    # First repair duplicate accessors generated by older, non-idempotent runs.
    source = re.sub(r"(\.x|\.z)\(\)\(\)", r"\1()", source)
    # Convert field-style access only; never append another call to x()/z().
    source = re.sub(r"(\.chunkPosition\(\)\.x)\b(?!\s*\()", r"\1()", source)
    source = re.sub(r"(\.chunkPosition\(\)\.z)\b(?!\s*\()", r"\1()", source)
    chunk_pos_vars = set(re.findall(r"\bChunkPos\s+(\w+)", source))
    for chunk_var in chunk_pos_vars:
        source = re.sub(rf"\b{re.escape(chunk_var)}\.x\b(?!\s*\()", f"{chunk_var}.x()", source)
        source = re.sub(rf"\b{re.escape(chunk_var)}\.z\b(?!\s*\()", f"{chunk_var}.z()", source)

    source = source.replace("getSkyDarken(1.0F)", "getSkyDarken()")
    source = source.replace("RenderSystem.isOnRenderThreadOrInit()", "RenderSystem.isOnRenderThread()")

    # The command-source permission check is no longer an integer level.
    if "hasPermissions(2)" in source and "import net.minecraft.server.permissions.Permissions;" not in source:
        package_match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if package_match:
            source = (source[:package_match.end()]
                      + "\nimport net.minecraft.server.permissions.Permissions;\n"
                      + source[package_match.end():])
    source = source.replace(".hasPermissions(2)", ".permissions().hasPermission(Permissions.COMMANDS_MODERATOR)")

    # GuiGraphicsExtractor no longer exposes renderOutline; emit a small local helper.
    if "guiGraphics.renderOutline(" in source:
        source = re.sub(r"guiGraphics\.renderOutline\(", "drawOutline(guiGraphics, ", source)
    if "graphics.renderOutline(" in source:
        source = re.sub(r"graphics\.renderOutline\(", "drawOutline(graphics, ", source)
    if "drawOutline(" in source and "private static void drawOutline(" not in source:
        helper = """
    private static void drawOutline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }
"""
        last_brace = source.rfind("}")
        if last_brace >= 0:
            source = source[:last_brace] + helper + source[last_brace:]

    source = source.replace(".getCommandSenderWorld()", ".level()")
    source = source.replace(".getAllKeys()", ".keySet()")
    source = re.sub(r"\.contains\((\"[^\"]+\"),\s*Tag\.TAG_[A-Z_]+\)", r".contains(\1)", source)
    source = re.sub(r"\.getList\((\"[^\"]+\"),\s*Tag\.TAG_[A-Z_]+\)", r".getListOrEmpty(\1)", source)

    # Vanilla static entity-type constants are now exposed by EntityTypes.
    vanilla_entity_types = (
        "CAMEL", "HORSE", "WANDERING_TRADER", "VILLAGER", "LLAMA", "MULE",
        "PILLAGER", "WITCH", "VINDICATOR", "ZOMBIE", "SKELETON", "CREEPER",
        "SPIDER", "CAVE_SPIDER", "DROWNED", "HUSK", "STRAY", "ZOMBIFIED_PIGLIN"
    )
    for entity_type in vanilla_entity_types:
        source = source.replace(f"EntityType.{entity_type}", f"EntityTypes.{entity_type}")
    if "EntityTypes." in source and "import net.minecraft.world.entity.EntityTypes;" not in source:
        package_match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if package_match:
            source = (source[:package_match.end()]
                      + "\nimport net.minecraft.world.entity.EntityTypes;\n"
                      + source[package_match.end():])

    # Game rules and coloured item collections were consolidated in 26.2.
    source = source.replace("GameRules.RULE_DO_PATROL_SPAWNING", "GameRules.SPAWN_PATROLS")
    source = re.sub(r"Items\.(WHITE|ORANGE|MAGENTA|LIGHT_BLUE|YELLOW|LIME|PINK|GRAY|LIGHT_GRAY|CYAN|PURPLE|BLUE|BROWN|GREEN|RED|BLACK)_BANNER",
                    r"Items.BANNER.pick(DyeColor.\1)", source)
    source = source.replace("Items.WHITE_WOOL", "Items.WOOL.pick(DyeColor.WHITE)")
    source = source.replace("Items.IRON_CHAINMAIL_CHESTPLATE", "Items.CHAINMAIL_CHESTPLATE")
    source = source.replace("Items.IRON_CHAINMAIL_LEGGINGS", "Items.CHAINMAIL_LEGGINGS")
    source = source.replace("Items.IRON_CHAINMAIL_BOOTS", "Items.CHAINMAIL_BOOTS")
    if "DyeColor." in source and "import net.minecraft.world.item.DyeColor;" not in source:
        package_match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
        if package_match:
            source = (source[:package_match.end()]
                      + "\nimport net.minecraft.world.item.DyeColor;\n"
                      + source[package_match.end():])

    # LivingEntity#blockUsingItem has four arguments in 26.2.
    source = re.sub(
        r"(blockUsingItem\([^\n]*DamageSource source, float damage), boolean fullyBlocked\)",
        r"\1)",
        source
    )

    if source != before:
        java_file.write_text(source, encoding="utf-8")
        changes += 1

# Older migration passes insert imports by literal replacement. Remove duplicates so
# repeated CI runs are deterministic and don't grow the source files indefinitely.
for java_file in ROOT.rglob("*.java"):
    lines = java_file.read_text(encoding="utf-8").splitlines(keepends=True)
    seen_imports = set()
    normalized = []
    for line in lines:
        if re.match(r"^\s*import\s+(?:static\s+)?[\w.*]+\s*;", line):
            import_line = line.strip()
            if import_line in seen_imports:
                continue
            seen_imports.add(import_line)
        normalized.append(line)
    deduplicated = "".join(normalized)
    old = java_file.read_text(encoding="utf-8")
    if deduplicated != old:
        java_file.write_text(deduplicated, encoding="utf-8")
        changes += 1



# Recruits 26.2 API compatibility pass (idempotent; applied after legacy migrations).
def ensure_java_import(source: str, import_line: str) -> str:
    if import_line in source:
        return source
    package_match = re.search(r"^package [^;]+;\s*", source, flags=re.M)
    if package_match:
        return source[:package_match.end()] + "\n" + import_line + "\n" + source[package_match.end():]
    return source


if (ROOT / "com/talhanation/recruits/Main.java").exists():
    for java_file in ROOT.rglob("*.java"):
        source = java_file.read_text(encoding="utf-8")
        before = source

        # Renderer registration moved to EntityRenderersEvent.RegisterRenderers.
        if java_file.name == "ClientEvent.java":
            source = source.replace("EntityRenderers.register(", "event.registerEntityRenderer(")
            source = source.replace("import net.minecraft.world.entity.EntityTypes;\n", "")

        # Screens now submit GUI extraction commands through GuiGraphicsExtractor.
        gui_file = java_file.name in {
            "RecruitsGroupListScreen.java", "SelectGroupScreen.java",
            "SelectFactionScreen.java", "RecruitsFactionListScreen.java",
            "FactionManageScreen.java", "FactionMainScreen.java",
            "TakeOverScreen.java", "ScoutScreen.java", "MessengerTreatyScreen.java"
        }
        if gui_file:
            source = source.replace("RenderSystem.setShaderTexture(0, TEXTURE);", "")
            source = re.sub(
                r"guiGraphics\.blit\(TEXTURE,\s*([^;]+?)\);",
                r"guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, \1, 256, 256);",
                source
            )

            def add_texture_dimensions(match):
                args = match.group(1)
                if len(args.split(",")) == 7:
                    args += ", 256, 256"
                return "guiGraphics.blit(RenderPipelines.GUI_TEXTURED, " + args + ");"

            source = re.sub(
                r"guiGraphics\.blit\(RenderPipelines\.GUI_TEXTURED,\s*(.*?)\);",
                add_texture_dimensions,
                source
            )
            if "RenderPipelines.GUI_TEXTURED" in source:
                source = ensure_java_import(source, "import net.minecraft.client.renderer.RenderPipelines;")
            if "RenderSystem." not in source:
                source = source.replace("import com.mojang.blaze3d.systems.RenderSystem;\n", "")

        # ExtendedButton and list entries use extraction methods in 26.2.
        if java_file.name == "RecruitsCategoryButton.java":
            source = source.replace(
                "public void renderWidget(GuiGraphicsExtractor guiGraphics, int p_93658_, int p_93659_, float p_93660_)",
                "public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick)"
            )
            source = source.replace("super.renderWidget(guiGraphics, p_93658_, p_93659_, p_93660_);",
                                    "super.extractContents(guiGraphics, mouseX, mouseY, partialTick);")
            source = source.replace("guiGraphics.renderFakeItem(renderItem, this.x, this.y);",
                                    "guiGraphics.fakeItem(renderItem, this.x, this.y);")
            source = source.replace(
                "public boolean mouseClicked(double p_93641_, double p_93642_, int p_93643_)",
                "public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick)"
            )
            source = source.replace("this.isValidClickButton(p_93643_)", "this.isValidClickButton(event.buttonInfo())")
            source = source.replace("this.clicked(p_93641_, p_93642_)", "this.clicked(event.x(), event.y())")
            source = source.replace("this.onClick(p_93641_, p_93642_)", "this.onClick(event, doubleClick)")
            if "MouseButtonEvent" in source:
                source = ensure_java_import(source, "import net.minecraft.client.input.MouseButtonEvent;")

        if java_file.name == "RecruitsFormationButton.java":
            source = source.replace(
                "public void renderWidget(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float f)",
                "public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick)"
            )
            source = source.replace("super.renderWidget(guiGraphics, mouseX, mouseY, f);",
                                    "super.extractContents(guiGraphics, mouseX, mouseY, partialTick);")
            source = source.replace("RenderSystem.setShader(GameRenderer::getPositionTexShader);", "")
            source = source.replace("RenderSystem.setShaderColor(1F, 1F, 1F, 1F);", "")
            source = source.replace(
                "guiGraphics.blit(getTextureLocation(), getX(), getY(), 0, 0, 21, 21, 21, 21);",
                "guiGraphics.blit(RenderPipelines.GUI_TEXTURED, getTextureLocation(), getX(), getY(), 0, 0, 21, 21, 21, 21);"
            )
            source = source.replace("import com.mojang.blaze3d.systems.RenderSystem;\n", "")
            source = source.replace("import net.minecraft.client.renderer.GameRenderer;\n", "")
            if "RenderPipelines.GUI_TEXTURED" in source:
                source = ensure_java_import(source, "import net.minecraft.client.renderer.RenderPipelines;")

        if java_file.name == "AssassinLeaderScreen.java":
            source = source.replace(
                "protected void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks)",
                "public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks)"
            )

        # Minecraft#setScreen was replaced by setScreenAndShow / Gui#setScreen.
        source = source.replace("minecraft.setScreen(", "minecraft.setScreenAndShow(")

        # Item registry keys replace removed ItemStack#getDescriptionId translations.
        source = re.sub(
            r"((?:this\.)?[A-Za-z_]\w*(?:\.get[A-Za-z_]\w*\(\))*)\.getDescriptionId\(\)",
            lambda match: "BuiltInRegistries.ITEM.getKey(" + (match.group(1) if match.group(1).endswith(".getItem()") else match.group(1) + ".getItem()") + ").toString()",
            source
        )
        source = source.replace('"item.musketmod.', '"musketmod:')
        if java_file.name == "CommandEvents.java":
            source = source.replace(
                "BuiltInRegistries.ITEM.getKey(item.getItem()).toString()",
                "BuiltInRegistries.ITEM.getKey(item).toString()"
            )
        if java_file.name == "MessageWriteSpawnEgg.java":
            source = source.replace(
                'BuiltInRegistries.ITEM.getKey(type.getItem()).toString().equals("entity.recruits.',
                'BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().equals("recruits:'
            )
        if "BuiltInRegistries.ITEM.getKey(" in source or "BuiltInRegistries.ENTITY_TYPE.getKey(" in source:
            source = ensure_java_import(source, "import net.minecraft.core.registries.BuiltInRegistries;")

        # Item data components and tags replace removed item subclasses/abilities.
        if java_file.name == "UseShield.java":
            source = source.replace(
                "this.entity.getOffhandItem().getItem().canPerformAction(entity.getOffhandItem(), ItemAbilities.SHIELD_BLOCK)",
                "this.entity.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS)"
            )
            source = source.replace(
                "itemStack.getItem().canPerformAction(entity.getOffhandItem(), ItemAbilities.SHIELD_BLOCK)",
                "itemStack.has(DataComponents.BLOCKS_ATTACKS)"
            )
            source = source.replace(
                "boolean isDanger = itemInHand instanceof AxeItem || itemInHand instanceof PickaxeItem || itemInHand instanceof SwordItem;",
                "boolean isDanger = itemStackInHand.is(ItemTags.AXES) || itemStackInHand.is(ItemTags.PICKAXES) || itemStackInHand.is(ItemTags.SWORDS);"
            )
            source = source.replace("import net.neoforged.neoforge.common.ItemAbilities;", "")
            source = ensure_java_import(source, "import net.minecraft.core.component.DataComponents;")

        if java_file.name == "BlockWithWeapon.java":
            source = source.replace(
                "this.recruit.getMainHandItem().getDescriptionId()",
                "BuiltInRegistries.ITEM.getKey(this.recruit.getMainHandItem().getItem()).toString()"
            )
            source = re.sub(
                r"boolean isDanger = isSelfTargeted && itemInHand instanceof CrossbowItem && CrossbowItem\.isCharged\(itemStackInHand\)\s*\|\|\s*itemInHand instanceof AxeItem\s*\|\|\s*itemInHand instanceof PickaxeItem\s*\|\|\s*itemInHand instanceof SwordItem;",
                "boolean isDanger = isSelfTargeted && itemInHand instanceof CrossbowItem && CrossbowItem.isCharged(itemStackInHand) || itemStackInHand.is(ItemTags.AXES) || itemStackInHand.is(ItemTags.PICKAXES) || itemStackInHand.is(ItemTags.SWORDS);",
                source
            )

        if java_file.name == "PillagerUseShield.java":
            source = source.replace(
                "boolean isDanger = itemInHand instanceof CrossbowItem && CrossbowItem.isCharged(itemStackinHand) || itemInHand instanceof AxeItem || itemInHand instanceof PickaxeItem || itemInHand instanceof SwordItem;",
                "boolean isDanger = itemInHand instanceof CrossbowItem && CrossbowItem.isCharged(itemStackinHand) || itemStackinHand.is(ItemTags.AXES) || itemStackinHand.is(ItemTags.PICKAXES) || itemStackinHand.is(ItemTags.SWORDS);"
            )

        if java_file.name in {"UseShield.java", "BlockWithWeapon.java", "PillagerUseShield.java"} and "ItemTags." in source:
            source = ensure_java_import(source, "import net.minecraft.tags.ItemTags;")

        if java_file.name == "RecruitEatGoal.java":
            source = source.replace(
                "foodStack.getItem().getFoodProperties(foodStack, recruit)",
                "foodStack.get(DataComponents.FOOD)"
            )
            source = ensure_java_import(source, "import net.minecraft.core.component.DataComponents;")

        if java_file.name == "RecruitRangedCrossbowAttackGoal.java":
            source = source.replace(
                "ChargedProjectiles.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW))",
                "ChargedProjectiles.of(new net.minecraft.world.item.ItemStackTemplate(net.minecraft.world.item.Items.ARROW))"
            )

        if java_file.name == "AssassinEntity.java":
            source = source.replace(
                "this.wantsToPickUp(item.getItem())",
                "(this.level() instanceof ServerLevel serverLevel && this.wantsToPickUp(serverLevel, item.getItem()))"
            )
            source = ensure_java_import(source, "import net.minecraft.server.level.ServerLevel;")

        if java_file.name == "VillagerBecomeNobleGoal.java":
            source = source.replace(
                "this.villager.getVillagerData().getProfession().equals(VillagerProfession.NONE)",
                "this.villager.getVillagerData().profession().is(VillagerProfession.NONE)"
            )

        if java_file.name == "RecruitDefendVillageFromPlayerGoal.java":
            source = source.replace(
                "        AABB aabb = this.recruit.getBoundingBox().inflate(30.0D, 8.0D, 30.0D);",
                "        if (!(this.recruit.level() instanceof ServerLevel serverLevel)) return false;\n        AABB aabb = this.recruit.getBoundingBox().inflate(30.0D, 8.0D, 30.0D);"
            )
            source = source.replace(
                "this.recruit.level().getEntitiesOfClass(Villager.class",
                "serverLevel.getEntitiesOfClass(Villager.class"
            )
            source = source.replace(
                "this.attackTargeting.test(this.recruit, livingEntity)",
                "this.attackTargeting.test(serverLevel, this.recruit, livingEntity)"
            )
            source = source.replace(
                "this.recruit.level().getEntitiesOfClass(Player.class",
                "serverLevel.getEntitiesOfClass(Player.class"
            )
            source = ensure_java_import(source, "import net.minecraft.server.level.ServerLevel;")

        if java_file.name == "PillagerMeleeAttackGoal.java":
            source = source.replace(
                "this.mob.isWithinRestriction(livingentity.blockPosition())",
                "this.mob.isWithinHome(livingentity.blockPosition())"
            )
            source = source.replace(
                "this.mob.doHurtTarget(p_190102_1_);",
                "if (this.mob.level() instanceof ServerLevel serverLevel) this.mob.doHurtTarget(serverLevel, p_190102_1_);"
            )
            source = ensure_java_import(source, "import net.minecraft.server.level.ServerLevel;")

        if java_file.name == "RestGoal.java":
            source = source.replace("this.recruit.level().getDayTime()", "this.recruit.level().getOverworldClockTime()")

        if java_file.name == "HorsemanAttackAI.java":
            source = source.replace(
                "entity.knockback(0.85, Mth.sin(this.horseman.getYRot() * ((float) Math.PI / 180F)), (-Mth.cos(this.horseman.getYRot() * ((float) Math.PI / 180F))));",
                "entity.knockback(0.85D, Mth.sin(this.horseman.getYRot() * ((float) Math.PI / 180F)), -Mth.cos(this.horseman.getYRot() * ((float) Math.PI / 180F)), this.horseman.damageSources().mobAttack(this.horseman), 1.0F);"
            )

        if java_file.name == "RecruitFloatGoal.java":
            source = source.replace(
                "(fluidType, height) -> this.mob.canSwimInFluidType(fluidType)",
                "(entity, fluidType, height) -> this.mob.canSwimInFluidType(fluidType)"
            )

        if java_file.name == "WalkNodeEvaluatorMixin.java":
            source = source.replace("PathType.DAMAGE_FIRE", "PathType.FIRE")
            source = source.replace("PathType.DANGER_POWDER_SNOW", "PathType.ON_TOP_OF_POWDER_SNOW")

        if java_file.name in {"RecruitCorpseSpawner.java", "CorpseEntityAccessor.java"}:
            source = source.replace("de.maxhenkel.corelib.death.Death", "de.maxhenkel.corpse.corelib.death.Death")

        if source != before:
            write_if_changed(java_file, source)


# Post-migration idempotency repairs for Recruits 26.2.
if (ROOT / "com/talhanation/recruits/Main.java").exists():
    for java_file in ROOT.rglob("*.java"):
        source = java_file.read_text(encoding="utf-8")
        before = source

        # The older generic description-id converter sometimes appended getItem()
        # to an expression that was already an Item. Collapse that obsolete pattern.
        source = source.replace(".getItem().getItem()", ".getItem()")

        if java_file.name == "CommandEvents.java":
            source = source.replace(
                "BuiltInRegistries.ITEM.getKey(item.getItem()).toString()",
                "BuiltInRegistries.ITEM.getKey(item).toString()"
            )

        if java_file.name == "MessageWriteSpawnEgg.java":
            source = source.replace(
                'BuiltInRegistries.ITEM.getKey(type.getItem()).toString().equals("entity.recruits.',
                'BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().equals("recruits:'
            )

        if java_file.name == "RecruitDefendVillageFromPlayerGoal.java":
            guard = "        if (!(this.recruit.level() instanceof ServerLevel serverLevel)) return false;"
            source = re.sub(
                r"(?m)^[ \t]*if \(!\(this\.recruit\.level\(\) instanceof ServerLevel serverLevel\)\) return false;\n",
                "",
                source
            )
            source = source.replace(
                "        AABB aabb = this.recruit.getBoundingBox().inflate(30.0D, 8.0D, 30.0D);",
                guard + "\n        AABB aabb = this.recruit.getBoundingBox().inflate(30.0D, 8.0D, 30.0D);"
            )

        if java_file.name == "RecruitFloatGoal.java":
            if "isInFluidType(" not in source:
                source = source.replace(
                    "this.mob.isInLava()",
                    "this.mob.isInLava() || this.mob.isInFluidType((entity, fluidType, height) -> this.mob.canSwimInFluidType(fluidType) && height > this.mob.getFluidJumpThreshold())"
                )

        if source != before:
            write_if_changed(java_file, source)


# Explicit compatibility fixes for external Recruits integration.
bridge_file = ROOT / "com/diego/recruitsvillages/faction/RecruitsFactionBridge.java"
if bridge_file.exists():
    source = bridge_file.read_text(encoding="utf-8")
    before = source
    source = source.replace(
        'FactionEvents.recruitsFactionManager.addTeam(teamName, faction.getName(), new UUID(0L, 0L), "none", banner, (byte)dye.getId(), chat);',
        'FactionEvents.recruitsFactionManager.addTeam(teamName, faction.getName(), new UUID(0L, 0L), "none", banner, (byte)dye.getId(), TeamColor.valueOf(chat.name()));'
    )
    if source != before:
        write_if_changed(bridge_file, source)
