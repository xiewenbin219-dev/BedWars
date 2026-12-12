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
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.screamingsandals.bedwars.Main;
import org.screamingsandals.simpleinventories.utils.MaterialSearchEngine;

/**
 * Experience BedWars：资源就是经验。
 * <p>
 * 生成器仍然按普通资源掉落物品（默认经验瓶），玩家走近拾取时，
 * 拾取被取消，改为直接把物品数量转换为玩家的 XP 等级，于是「捡资源 = 涨经验等级」，
 * 商店则直接用等级支付（见 {@code ShopInventory#handleBuy}）。
 * <p>
 * 该监听只对游戏内玩家生效，大厅里捡经验瓶不受影响。
 */
public class XpCurrencyListener implements Listener {

    /** 1.8 = EXP_BOTTLE，1.13+ = EXPERIENCE_BOTTLE；经 MaterialSearchEngine 兼容旧名 */
    private final Material xpMaterial = MaterialSearchEngine
            .find(Main.isLegacy() ? "EXP_BOTTLE" : "EXPERIENCE_BOTTLE")
            .getMaterial();

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(PlayerPickupItemEvent event) {
        Player player = event.getPlayer();
        Item item = event.getItem();
        if (item == null || item.isDead()) {
            return;
        }
        ItemStack stack = item.getItemStack();
        if (stack == null || stack.getType() != xpMaterial || xpMaterial == Material.AIR) {
            return;
        }
        if (!Main.isPlayerInGame(player) || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        event.setCancelled(true);

        int amount = Math.max(1, stack.getAmount());
        ItemStack current = item.getItemStack();
        if (current.getAmount() <= amount) {
            item.remove();
        } else {
            current.setAmount(current.getAmount() - amount);
            item.setItemStack(current);
        }

        int before = player.getLevel();
        player.giveExpLevels(amount);
        // 经验等级变化会由客户端播放原版升级音效，不再额外播放（跨版本 Sound 名称不兼容）
        if (player.getLevel() > before) {
            player.updateInventory();
        }
    }
}
