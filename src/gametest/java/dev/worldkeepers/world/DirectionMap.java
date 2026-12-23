package dev.worldkeepers.world;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;

import java.util.HashMap;
import java.util.Map;

public final class DirectionMap {
    private final Map<String, GlobalPos> points = new HashMap<>();
    private final Map<String, BlockPos> hubs = new HashMap<>();

    public DirectionMap(MinecraftServer server, long seed) {
        for (String ns : Content.namespaces()) {
            var sites = WorldSystem.sites(server, ns);
            if (sites.isEmpty()) {
                var entries = Layout.entries(ns);
                if (entries.isEmpty()) continue;
                var land = new Terrain(ns, Content.world(ns), seed, 0, 0);
                var layout = Layout.lay(entries, land, BlockPos.ZERO, Map.of());
                sites = entries.stream().map(e -> layout.get(Content.str(e, "id", ""))).toList();
            }
            hubs.put(ns, sites.getFirst().center());
            for (var site : sites) {
                Travel.add(points, Worldkeepers.dimension(ns), site, Build.get(Content.str(site.json(), "build", "")));
            }
            for (var site : sites) points.putIfAbsent(site.id(), GlobalPos.of(Worldkeepers.dimension(ns), site.center()));
        }
    }

    public BlockPos hub(String ns) {
        return hubs.get(ns);
    }

    public BlockPos find(String id) {
        var at = points.get(id);
        return at == null ? null : at.pos();
    }
}
