package dev.vanta.combat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import java.nio.file.*;
import java.util.List;

/** Test modules only run in your own worlds, or on servers you list in config/vanta-test-servers.txt. */
public final class Guard {
    private static List<String> servers = List.of();

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("vanta-test-servers.txt");
        try {
            if (!Files.exists(file)) Files.writeString(file, "# One test server address per line, exactly as you join it\nlocalhost\n127.0.0.1\n");
            servers = Files.readAllLines(file).stream().map(s -> s.trim().toLowerCase())
                    .filter(s -> !s.isEmpty() && !s.startsWith("#")).toList();
        } catch (Exception e) {
            servers = List.of();
        }
    }

    public static boolean allowed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.isIntegratedServerRunning()) return true;
        var entry = mc.getCurrentServerEntry();
        return entry != null && servers.contains(entry.address.trim().toLowerCase());
    }
}
