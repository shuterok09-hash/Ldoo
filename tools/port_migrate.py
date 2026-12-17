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

print(f"NeoForge package migration updated {changes} Java source files.")
