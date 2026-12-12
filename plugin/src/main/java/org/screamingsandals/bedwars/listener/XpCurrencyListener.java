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

package org.screamingsandals.bedwars.listener;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.screamingsandals.bedwars.Main;
import org.screamingsandals.simpleinventories.utils.MaterialSearchEngine;

import java.util.HashMap;
import java.util.Map;

/**
 * Experience BedWars：资源本身仍是普通物品（铁/金/钻石/绿宝石），
 * 但玩家「吸取」（拾取）的那一刻，物品被移除并换算成对应的经验等级：
 * <pre>
 * 拾取 1 铁锭  -> +1 XP 等级
 * 拾取 1 金锭  -> +2 XP 等级
 * 拾取 1 钻石  -> +5 XP 等级
 * 拾取 1 绿宝石 -> +10 XP 等级
 * </pre>
 * 换算比例来自 config.yml 的 {@code resources.<key>.xp-value}，
 * 只有 {@code xp-currency: true} 且非 {@code virtual} 的资源会被换算。
 * 商店那边（{@code ShopInventory#handleBuy}）则直接用等级支付，
 * 于是一条链路成立：生成器 -> 普通资源 -> 吸取换算经验 -> 用经验买东西。
 */
public class XpCurrencyListener implements Listener {

    /** 材质 -> 每个物品换算的经验等级数 */
    private final Map<Material, Integer> convertedResources = new HashMap<>();

    public XpCurrencyListener() {
        reload();
    }

    /** 支持 /bw reload 后重新读取资源换算表 */
    public void reload() {
        convertedResources.clear();
        ConfigurationSection resources = Main.getConfigurator().config.getConfigurationSection("resources");
        if (resources != null) {
            for (String key : resources.getKeys(false)) {
                if (!resources.getBoolean(key + ".xp-currency", false)) {
                    continue;
                }
                // virtual = 只是商店价格标签，不作为可拾取资源
                if (resources.getBoolean(key + ".virtual", false)) {
                    continue;
                }
                String materialName = resources.getString(key + ".material", "AIR");
                int damage = resources.getInt(key + ".damage", 0);
                if (damage != 0) {
                    materialName += ":" + damage;
                }
                Material material = MaterialSearchEngine.find(materialName).getMaterial();
                if (material == Material.AIR) {
                    continue;
                }
                int value = Math.max(1, resources.getInt(key + ".xp-value", 1));
                convertedResources.put(material, value);
            }
        }
        Main.getInstance().getLogger().info("[ExpBedWars] 资源->经验换算表: " + convertedResources);
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(PlayerPickupItemEvent event) {
        if (convertedResources.isEmpty()) {
            return;
        }
        Player player = event.getPlayer();
        Item item = event.getItem();
        if (item == null || item.isDead()) {
            return;
        }
        if (!Main.isPlayerInGame(player) || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        ItemStack stack = item.getItemStack();
        if (stack == null) {
            return;
        }
        Integer perItem = convertedResources.get(stack.getType());
        if (perItem == null) {
            return;
        }

        // 取消原版拾取：物品不进背包，而是被移除并换算成等级
        event.setCancelled(true);

        int amount = Math.max(1, stack.getAmount());
        ItemStack current = item.getItemStack();
        if (current.getAmount() <= amount) {
            item.remove();
        } else {
            current.setAmount(current.getAmount() - amount);
            item.setItemStack(current);
        }

        player.giveExpLevels(amount * perItem);
        player.updateInventory();
    }
}
