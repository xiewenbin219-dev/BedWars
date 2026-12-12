/*
 * Copyright (C) 2023 ScreamingSandals
 *
 * This file is part of Screaming BedWars.
 *
 * Screaming BedWars is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Screaming BedWars is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Screaming BedWars. If not, see <https://www.gnu.org/licenses/>.
 */

package org.screamingsandals.bedwars.game.exp;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Villager;
import org.screamingsandals.bedwars.Main;
import org.screamingsandals.bedwars.utils.MiscUtils;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * 经验起床战争：开箱即用的地图与竞技场自举。
 * <p>
 * 首次启动时自动：
 * <ol>
 *   <li>创建空世界 {@code bedwars}（竞技场）与 {@code lobby}（Hypixel 风格主厅）；</li>
 *   <li>按 Hypixel 经典 4 队布局生成地图（4 个队岛 + 中心岛 + 4 钻石位 + 2 绿宝石位）；</li>
 *   <li>写出 {@code plugins/BedWars/arenas/ExpBedWars.yml}，让插件加载这个竞技场；</li>
 *   <li>在主厅放选择 NPC。</li>
 * </ol>
 * 已存在的世界与竞技场文件不会被覆盖，可放心重启。
 */
public final class ExpBedWarsSetup {

    public static final String ARENA_WORLD = "bedwars";
    public static final String LOBBY_WORLD = "lobby";
    public static final int BASE_Y = 64;
    public static final int TEAM_DIST = 34;
    public static final int ISLAND_R = 8;
    public static final int CENTER_R = 11;
    public static final String ARENA_NAME = "ExpBedWars";

    private static final String[][] TEAMS = {
            {"RED", "&c红队"},
            {"BLUE", "&9蓝队"},
            {"GREEN", "&a绿队"},
            {"YELLOW", "&e黄队"},
    };

    private ExpBedWarsSetup() {
    }

    // ------------------------------------------------------------------ entry

    public static void setup(Main plugin) {
        if (!plugin.getConfig().getBoolean("exp-bedwars.auto-setup", true)) {
            return;
        }
        try {
            boolean genArena = plugin.getConfig().getBoolean("exp-bedwars.generate-arena-map", true);
            boolean genLobby = plugin.getConfig().getBoolean("exp-bedwars.generate-lobby", true);
            World arena = ensureWorld(ARENA_WORLD);
            if (genArena && !isBuilt(arena)) {
                buildArena(arena);
                plugin.getLogger().info("[ExpBedWars] arena map generated: " + ARENA_WORLD);
            } else {
                plugin.getLogger().info("[ExpBedWars] using existing arena world: " + ARENA_WORLD);
            }
            World lobby = ensureWorld(LOBBY_WORLD);
            if (genLobby && !isBuilt(lobby)) {
                buildLobby(lobby);
                plugin.getLogger().info("[ExpBedWars] lobby generated: " + LOBBY_WORLD);
            } else {
                spawnLobbyNpcs(lobby, lobbyNpcLocation(plugin, lobby));
                plugin.getLogger().info("[ExpBedWars] using existing lobby world: " + LOBBY_WORLD);
            }
            writeArenaFile(plugin);
        } catch (Throwable t) {
            plugin.getLogger().log(Level.SEVERE, "[ExpBedWars] auto setup failed", t);
        }
    }

    // ------------------------------------------------------------------ world

    private static World ensureWorld(String name) {
        World w = Bukkit.getWorld(name);
        if (w != null) {
            return w;
        }
        WorldCreator creator = new WorldCreator(name);
        creator.environment(World.Environment.NORMAL);
        creator.type(WorldType.FLAT);
        creator.generateStructures(false);
        creator.generatorSettings("3;air;1");
        w = creator.createWorld();
        if (w == null) {
            throw new IllegalStateException("cannot create world " + name);
        }
        try {
            w.setGameRuleValue("doDaylightCycle", "false");
            w.setGameRuleValue("doMobSpawning", "false");
            w.setGameRuleValue("doFireTick", "false");
            w.setGameRuleValue("doWeatherCycle", "false");
            w.setGameRuleValue("keepInventory", "false");
            w.setGameRuleValue("naturalRegeneration", "true");
        } catch (Throwable ignored) {
        }
        w.setTime(6000L);
        w.setAutoSave(true);
        w.setSpawnLocation(0, BASE_Y + 2, 0);
        return w;
    }

    /** 世界是否已有地图（真实 Hypixel 地图或之前生成的地图），避免误覆盖 */
    private static boolean isBuilt(World w) {
        return w.getBlockAt(0, BASE_Y, 0).getType() != Material.AIR
                || w.getBlockAt(0, BASE_Y + 22, 0).getType() != Material.AIR
                || w.getBlockAt(48, BASE_Y + 23, 0).getType() != Material.AIR;
    }

    // ------------------------------------------------------------------ arena map

    private static void buildArena(World w) {
        // 中心岛
        for (int dy = 1; dy <= 9; dy++) {
            disk(w, 0, 0, BASE_Y - dy, Math.max(1, CENTER_R - dy));
        }
        disk(w, 0, 0, BASE_Y, CENTER_R);
        ring(w, 0, 0, BASE_Y, CENTER_R);
        // 中心塔
        for (int y = 1; y <= 4; y++) {
            block(w, 0, BASE_Y + y, 0, q("QUARTZ_BLOCK"));
            block(w, 1, BASE_Y + y, 0, q("QUARTZ_BLOCK"));
            block(w, 0, BASE_Y + y, 1, q("QUARTZ_BLOCK"));
            block(w, 1, BASE_Y + y, 1, q("QUARTZ_BLOCK"));
        }
        for (int x = -2; x <= 3; x++) {
            for (int z = -2; z <= 3; z++) {
                block(w, x, BASE_Y + 5, z, q("QUARTZ_BLOCK"));
            }
        }
        // 4 个队岛（菱形/斜角布局，与 Hypixel 4 队一致）
        int[][] dirs = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < dirs.length; i++) {
            buildTeamIsland(w, dirs[i][0] * TEAM_DIST, dirs[i][1] * TEAM_DIST, teamColorBlock(i));
        }
    }

    private static void buildTeamIsland(World w, int cx, int cz, Material color) {
        for (int dy = 1; dy <= 7; dy++) {
            disk(w, cx, cz, BASE_Y - dy, Math.max(1, ISLAND_R - dy));
        }
        disk(w, cx, cz, BASE_Y, ISLAND_R);
        disk(w, cx, cz, BASE_Y, ISLAND_R - 2);
        // 队色装饰环
        for (int dx = -ISLAND_R; dx <= ISLAND_R; dx++) {
            for (int dz = -ISLAND_R; dz <= ISLAND_R; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 <= ISLAND_R * ISLAND_R && d2 > (ISLAND_R - 2) * (ISLAND_R - 2)) {
                    block(w, cx + dx, BASE_Y, cz + dz, color);
                }
            }
        }
        // 床（脚 + 头）
        bed(w, cx, BASE_Y + 1, cz, (byte) 0, (byte) 8);
    }

    private static void buildLobby(World w) {
        // 主平台
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                block(w, x, BASE_Y, z, (Math.abs(x) == 20 || Math.abs(z) == 20) ? q("QUARTZ_BLOCK") : q("STONE_BRICK"));
            }
        }
        // 边缘包边（防掉）
        for (int x = -21; x <= 21; x++) {
            for (int z = -21; z <= 21; z++) {
                if (Math.abs(x) == 21 || Math.abs(z) == 21) {
                    block(w, x, BASE_Y - 1, z, q("QUARTZ_BLOCK"));
                    block(w, x, BASE_Y - 2, z, q("QUARTZ_BLOCK"));
                }
            }
        }
        // 中央水池 + 柱子
        disk(w, 0, 0, BASE_Y + 1, 4);
        for (int y = 1; y <= 5; y++) {
            block(w, 0, BASE_Y + y + 1, 0, q("QUARTZ_BLOCK"));
        }
        // 4 根立柱
        int[][] corners = {{-16, -16}, {16, -16}, {16, 16}, {-16, 16}};
        for (int[] c : corners) {
            for (int y = 1; y <= 8; y++) {
                block(w, c[0], BASE_Y + y, c[1], q("QUARTZ_BLOCK"));
            }
        }
        // 顶部装饰
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                if (Math.abs(x) == 20 || Math.abs(z) == 20 || (Math.abs(x) % 4 == 0 && Math.abs(z) % 4 == 0)) {
                    block(w, x, BASE_Y + 9, z, q("QUARTZ_BLOCK"));
                }
            }
        }
        w.setSpawnLocation(0, BASE_Y + 1, 10);
        spawnLobbyNpcs(w, new org.bukkit.Location(w, 0.5, BASE_Y + 1, -4.5));
    }

    /** 主厅 NPC 位置：优先 config 的 exp-bedwars.lobby-npc，否则用世界出生点前方 */
    public static org.bukkit.Location lobbyNpcLocation(Main plugin, World w) {
        String raw = plugin.getConfig().getString("exp-bedwars.lobby-npc", "");
        if (raw != null && raw.contains(";")) {
            String[] p = raw.split(";");
            try {
                return new org.bukkit.Location(w,
                        Double.parseDouble(p[0].trim()),
                        Double.parseDouble(p[1].trim()),
                        Double.parseDouble(p[2].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        org.bukkit.Location spawn = w.getSpawnLocation();
        return new org.bukkit.Location(w, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() - 3.5);
    }

    /** 主厅 NPC（选择游戏） */
    public static List<Villager> spawnLobbyNpcs(World w, org.bukkit.Location at) {
        List<Villager> npcs = new ArrayList<>();
        for (org.bukkit.entity.Entity e : w.getEntities()) {
            if (e instanceof Villager && e.getCustomName() != null
                    && e.getCustomName().contains(ExpLobbyListener.NPC_MARKER)) {
                e.remove();
            }
        }
        Villager v = (Villager) w.spawnEntity(at, EntityType.VILLAGER);
        v.setCustomName(ExpLobbyListener.NPC_MARKER + " &a&l右键加入游戏");
        v.setCustomNameVisible(true);
        v.setRemoveWhenFarAway(false);
        v.setCanPickupItems(false);
        // 职业在不同版本枚举名不同（1.8 PRIEST / 1.14+ CLERIC），用反射设置，失败则保持默认
        try {
            Class<?> professionClass = Class.forName("org.bukkit.entity.Villager$Profession");
            Object profession = null;
            for (Object constant : professionClass.getEnumConstants()) {
                String n = ((Enum<?>) constant).name();
                if (n.equals("PRIEST") || n.equals("CLERIC")) {
                    profession = constant;
                    break;
                }
            }
            if (profession != null) {
                v.setProfession((Villager.Profession) profession);
            }
        } catch (Throwable ignored) {
        }
        npcs.add(v);
        return npcs;
    }

    // ------------------------------------------------------------------ arena file

    private static void writeArenaFile(Main plugin) {
        File dir = new File(plugin.getDataFolder(), "arenas");
        if (!dir.exists() && !dir.mkdirs()) {
            plugin.getLogger().warning("[ExpBedWars] cannot create arenas folder");
            return;
        }
        File file = new File(dir, ARENA_NAME + ".yml");
        if (file.exists()) {
            return;
        }

        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("name", ARENA_NAME);
        cfg.set("world", ARENA_WORLD);
        cfg.set("pos1", loc(-62, 44, -62));
        cfg.set("pos2", loc(62, 88, 62));
        cfg.set("lobbySpawn", loc(0, BASE_Y + 18, 0));
        cfg.set("lobbySpawnWorld", ARENA_WORLD);
        cfg.set("specSpawn", loc(0, BASE_Y + 20, 0));
        cfg.set("minPlayers", 1);
        cfg.set("pauseCountdown", 15);
        cfg.set("gameTime", 3600);

        int[][] dirs = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        Map<String, Object> teams = new LinkedHashMap<>();
        List<Map<String, Object>> spawners = new ArrayList<>();
        List<Map<String, Object>> stores = new ArrayList<>();

        for (int i = 0; i < TEAMS.length; i++) {
            String id = TEAMS[i][0];
            int cx = dirs[i][0] * TEAM_DIST;
            int cz = dirs[i][1] * TEAM_DIST;

            Map<String, Object> team = new LinkedHashMap<>();
            team.put("isNewColor", true);
            team.put("color", id);
            team.put("actualName", TEAMS[i][1]);
            team.put("maxPlayers", 4);
            team.put("bed", loc(cx, BASE_Y + 1, cz));
            team.put("spawn", loc(cx, BASE_Y + 1, cz - 3));
            teams.put(id, team);

            // 队伍 XP 生成器（铁 + 金，普通资源，玩家吸取后换算经验）
            spawners.add(spawner(cx - 4, BASE_Y + 1, cz + 3, "iron", 1, id));
            spawners.add(spawner(cx + 4, BASE_Y + 1, cz + 3, "gold", 1, id));

            // 队伍商店 NPC
            Map<String, Object> store = new LinkedHashMap<>();
            store.put("loc", loc(cx + 6, BASE_Y + 1, cz - 3));
            store.put("type", "VILLAGER");
            store.put("parent", "true");
            store.put("team", id);
            stores.add(store);
        }

        // 中心 4 个钻石位
        int[][] dg = {{8, 0}, {-8, 0}, {0, 8}, {0, -8}};
        for (int[] p : dg) {
            spawners.add(spawner(p[0], BASE_Y + 1, p[1], "diamond", 1, null));
        }
        // 2 个绿宝石位
        int[][] eg = {{6, 6}, {-6, -6}};
        for (int[] p : eg) {
            spawners.add(spawner(p[0], BASE_Y + 1, p[1], "emerald", 1, null));
        }

        cfg.set("teams", teams);
        cfg.set("spawners", spawners);
        cfg.set("stores", stores);
        try {
            cfg.save(file);
            plugin.getLogger().info("[ExpBedWars] arena file written: " + file.getAbsolutePath());
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "[ExpBedWars] cannot write arena file", e);
        }
    }

    private static Map<String, Object> spawner(int x, int y, int z, String type, double level, String team) {
        Map<String, Object> m = new HashMap<>();
        m.put("location", loc(x, y, z));
        m.put("type", type);
        m.put("startLevel", level);
        m.put("hologramEnabled", true);
        m.put("maxSpawnedResources", -1);
        if (team != null) {
            m.put("team", team);
        }
        return m;
    }

    private static String loc(int x, int y, int z) {
        return x + ";" + y + ";" + z + ";0;0";
    }

    // ------------------------------------------------------------------ blocks

    private static Material q(String name) {
        return MiscUtils.getMaterialFromString(name, "STONE").getMaterial();
    }

    private static Material teamColorBlock(int index) {
        switch (index) {
            case 0:
                return q("REDSTONE_BLOCK");
            case 1:
                return q("LAPIS_BLOCK");
            case 2:
                return q("EMERALD_BLOCK");
            default:
                return q("GOLD_BLOCK");
        }
    }

    private static void disk(World w, int cx, int cz, int y, int r) {
        Material floor = q("QUARTZ_BLOCK");
        if (y < BASE_Y) {
            floor = q("STONE");
        }
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z <= r * r) {
                    block(w, cx + x, y, cz + z, floor);
                }
            }
        }
    }

    private static void ring(World w, int cx, int cz, int y, int r) {
        for (int a = 0; a < 720; a++) {
            double t = a * Math.PI / 360.0;
            int x = (int) Math.round(Math.cos(t) * r);
            int z = (int) Math.round(Math.sin(t) * r);
            Block b = w.getBlockAt(cx + x, y, cz + z);
            if (b.getType() == Material.AIR) {
                b.setType(q("QUARTZ_BLOCK"), false);
            }
        }
    }

    private static void block(World w, int x, int y, int z, Material m) {
        w.getBlockAt(x, y, z).setType(m, false);
    }

    /** 放置床：1.8 需要 data 区分脚/头，用反射调用 setTypeIdAndData（床 id=26） */
    private static void bed(World w, int x, int y, int z, byte footData, byte headData) {
        try {
            Method m = Block.class.getMethod("setTypeIdAndData", int.class, byte.class, boolean.class);
            m.invoke(w.getBlockAt(x, y, z), 26, footData, false);
            m.invoke(w.getBlockAt(x, y, z + 1), 26, headData, false);
        } catch (Throwable t) {
            Material bed = MiscUtils.getMaterialFromString("BED_BLOCK", "BED").getMaterial();
            w.getBlockAt(x, y, z).setType(bed, false);
            w.getBlockAt(x, y, z + 1).setType(bed, false);
        }
    }
}
