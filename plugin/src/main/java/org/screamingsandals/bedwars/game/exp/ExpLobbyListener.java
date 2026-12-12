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
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;
import org.screamingsandals.bedwars.Main;
import org.screamingsandals.bedwars.api.game.GameStatus;
import org.screamingsandals.bedwars.game.Game;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Hypixel 风格主厅：玩家进入服务器先落在主厅，右键 NPC 加入竞技场。
 */
public class ExpLobbyListener implements Listener {

    public static final String NPC_MARKER = "&8[&aEXP&8]";

    private final Main plugin;
    private final Map<UUID, Location> npcHome = new HashMap<>();

    public ExpLobbyListener(Main plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                tick();
            }
        }, 40L, 20L);
    }

    // ---------------------------------------------------------------- tick

    private void tick() {
        World lobby = Bukkit.getWorld(ExpBedWarsSetup.LOBBY_WORLD);
        if (lobby == null) {
            return;
        }
        for (Entity e : lobby.getEntities()) {
            if (!(e instanceof Villager) || e.getCustomName() == null
                    || !e.getCustomName().contains(NPC_MARKER)) {
                continue;
            }
            Location home = npcHome.get(e.getUniqueId());
            if (home == null) {
                npcHome.put(e.getUniqueId(), e.getLocation().clone());
                continue;
            }
            if (e.getLocation().distanceSquared(home) > 0.16) {
                e.teleport(home);
                e.setVelocity(new Vector(0, 0, 0));
            }
        }
    }

    // ---------------------------------------------------------------- join

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        final Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                if (!player.isOnline() || Main.isPlayerInGame(player)) {
                    return;
                }
                toLobby(player);
            }
        }, 10L);
    }

    /** 传送到主厅并给选择器 */
    public void toLobby(Player player) {
        World lobby = Bukkit.getWorld(ExpBedWarsSetup.LOBBY_WORLD);
        if (lobby == null) {
            return;
        }
        lobby.getChunkAt(0, 0).load();
        Location spawn = lobby.getSpawnLocation();
        player.teleport(spawn);
        player.setGameMode(GameMode.ADVENTURE);
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setLevel(0);
        player.setExp(0f);
        player.setHealth(20.0);
        player.setFoodLevel(20);

        ItemStack compass = new ItemStack(Material.COMPASS);
        ItemMeta meta = compass.getItemMeta();
        meta.setDisplayName("§a§l加入经验起床 §7(右键)");
        meta.setLore(java.util.Arrays.asList("§7资源吸取后换算成经验等级", "§74 队 · 每队 4 人"));
        compass.setItemMeta(meta);
        player.getInventory().setItem(0, compass);
    }

    @EventHandler
    public void onInteract(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();
        if (!(clicked instanceof Villager) || clicked.getCustomName() == null
                || !clicked.getCustomName().contains(NPC_MARKER)) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (Main.isPlayerInGame(player)) {
            player.sendMessage("§c你已经在游戏中。");
            return;
        }
        Game game = findWaitingGame();
        if (game == null) {
            player.sendMessage("§c目前没有可加入的游戏（可能正在进行中）。");
            return;
        }
        game.joinToGame(player);
    }

    private Game findWaitingGame() {
        for (String name : Main.getGameNames()) {
            Game game = Main.getGame(name);
            if (game != null && game.getStatus() == GameStatus.WAITING) {
                return game;
            }
        }
        return null;
    }
}
