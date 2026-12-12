#!/usr/bin/env python3
"""生成 Experience BedWars 的 shop.yml（SimpleInventories v1 格式，全部物品用 XP 等级购买）。"""
import sys

MATS = [m.strip() for m in open('/tmp/mat18.txt') if m.strip()]

SKIP = {
    'AIR', 'WATER', 'STATIONARY_WATER', 'LAVA', 'STATIONARY_LAVA', 'FIRE', 'PORTAL',
    'END_PORTAL', 'BED_BLOCK', 'PISTON_EXTENSION', 'PISTON_MOVING_PIECE', 'BARRIER',
    'COMMAND', 'COMMAND_CHAIN', 'COMMAND_REPEATING', 'BURNING_FURNACE', 'DOUBLE_STEP',
    'DOUBLE_STONE_SLAB2', 'WOOD_DOUBLE_STEP', 'SKULL', 'DRAGON_EGG', 'LOCKED_CHEST',
    'WALL_SIGN', 'SIGN_POST', 'WOODEN_DOOR', 'IRON_DOOR_BLOCK', 'SPRUCE_DOOR',
    'BIRCH_DOOR', 'JUNGLE_DOOR', 'ACACIA_DOOR', 'DARK_OAK_DOOR', 'CAULDRON', 'BREWING_STAND',
    'FLOWER_POT', 'CARROT', 'POTATO', 'SKULL_ITEM',
}

# 全物品页排除（技术性/无用/会崩客户端的）
def usable(m):
    if m in SKIP:
        return False
    if m.startswith('PISTON'):
        return False
    if m.endswith('_OFF'):
        return False
    return True

ALL = [m for m in MATS if usable(m)]


def stack(m, amount=1, extra='', indent=6):
    sp = ' ' * indent
    out = ["%stype: %s" % (sp, m.lower())]
    if amount != 1:
        out.append("%samount: %d" % (sp, amount))
    if extra:
        out.append(extra)
    return '\n'.join(out)


def item(price, mat, amount=1, extra='', props=None):
    lines = ["   - price: %d of xp" % price]
    if props:
        lines.append('     properties: "%s"' % props)
    lines.append("     stack:")
    lines.append(stack(mat, amount, extra, indent=6))
    return '\n'.join(lines)


def cat(icon_type, icon_name, icon_lore, body):
    lines = ['- stack: "%s;1;%s;%s"' % (icon_type, icon_name, icon_lore)]
    lines.append('  items:')
    lines.append(body)
    return '\n'.join(lines)


HEADER = """#
# Experience BedWars — 商店（所有物品均用 XP 等级购买）
# 由 tools/gen_shop.py 生成，勿手改后忘记重新生成。
#
# 价格格式: "N of xp"  -> 扣除 N 个经验等级
#

data:
"""

parts = [HEADER]

# ---------------- 护甲 ----------------
armor = []
armor.append(item(1, 'LEATHER_HELMET', 1, '      enchants:\n        protection: 1', props='applycolorbyteam'))
armor.append(item(1, 'LEATHER_CHESTPLATE', 1, '      enchants:\n        protection: 1', props='applycolorbyteam'))
armor.append(item(1, 'LEATHER_LEGGINGS', 1, '      enchants:\n        protection: 1', props='applycolorbyteam'))
armor.append(item(1, 'LEATHER_BOOTS', 1, '      enchants:\n        protection: 1', props='applycolorbyteam'))
armor.append(item(2, 'CHAINMAIL_CHESTPLATE', 1, '      enchants:\n        protection: 1'))
armor.append(item(3, 'CHAINMAIL_CHESTPLATE', 1, '      enchants:\n        protection: 2'))
armor.append(item(4, 'IRON_CHESTPLATE', 1, '      enchants:\n        protection: 1'))
armor.append(item(4, 'IRON_HELMET', 1, '      enchants:\n        protection: 1'))
armor.append(item(5, 'IRON_LEGGINGS', 1, '      enchants:\n        protection: 1'))
armor.append(item(5, 'IRON_BOOTS', 1, '      enchants:\n        protection: 1'))
armor.append(item(8, 'DIAMOND_CHESTPLATE', 1, '      enchants:\n        protection: 2'))
armor.append(item(8, 'DIAMOND_HELMET', 1, '      enchants:\n        protection: 2'))
armor.append(item(8, 'DIAMOND_LEGGINGS', 1, '      enchants:\n        protection: 2'))
armor.append(item(7, 'DIAMOND_BOOTS', 1, '      enchants:\n        protection: 2'))
parts.append(cat('diamond_chestplate', '&b护甲', '&7用经验升级你的护甲', '\n'.join(armor)))

# ---------------- 剑 ----------------
swords = []
swords.append(item(1, 'WOOD_SWORD', 1))
swords.append(item(2, 'STONE_SWORD', 1))
swords.append(item(4, 'IRON_SWORD', 1))
swords.append(item(8, 'DIAMOND_SWORD', 1, '      enchants:\n        sharpness: 1'))
swords.append(item(3, 'STICK', 1, '      enchants:\n        knockback: 1'))
swords.append(item(4, 'BOW', 1))
swords.append(item(8, 'BOW', 1, '      enchants:\n        power: 1'))
swords.append(item(1, 'ARROW', 8))
parts.append(cat('iron_sword', '&e剑与弓', '&7近战 / 远程', '\n'.join(swords)))

# ---------------- 工具 ----------------
tools = []
tools.append(item(1, 'WOOD_PICKAXE', 1))
tools.append(item(2, 'STONE_PICKAXE', 1))
tools.append(item(3, 'IRON_PICKAXE', 1, '      enchants:\n        efficiency: 1'))
tools.append(item(6, 'DIAMOND_PICKAXE', 1, '      enchants:\n        efficiency: 2'))
tools.append(item(6, 'DIAMOND_AXE', 1))
tools.append(item(2, 'SHEARS', 1))
tools.append(item(2, 'FLINT_AND_STEEL', 1))
tools.append(item(2, 'FISHING_ROD', 1))
parts.append(cat('diamond_pickaxe', '&6工具', '&7拆床、搭桥必备', '\n'.join(tools)))

# ---------------- 方块 ----------------
blocks = []
blocks.append(item(1, 'WOOL', 4, props='applycolorbyteam'))
blocks.append(item(2, 'WOOD', 16))
blocks.append(item(2, 'END_STONE', 12))
blocks.append(item(1, 'GLASS', 8))
blocks.append(item(2, 'LADDER', 8))
blocks.append(item(4, 'OBSIDIAN', 4))
blocks.append(item(1, 'CHEST', 1))
blocks.append(item(2, 'WEB', 2))
parts.append(cat('sandstone', '&a方块', '&7桥、护床、推进', '\n'.join(blocks)))

# ---------------- 食物 / 特殊 ----------------
food = []
food.append(item(1, 'APPLE', 2))
food.append(item(1, 'BREAD', 2))
food.append(item(2, 'COOKED_BEEF', 2))
food.append(item(3, 'GOLDEN_APPLE', 1))
food.append(item(2, 'GOLDEN_CARROT', 2))
parts.append(cat('cooked_beef', '&6食物', '&7战斗中回血', '\n'.join(food)))

special = []
special.append(item(6, 'ENDER_PEARL', 1))
special.append(item(3, 'TNT', 1))
special.append(item(1, 'SNOWBALL', 4))
special.append(item(2, 'EXP_BOTTLE', 3))
special.append(item(3, 'SLIME_BALL', 1))
parts.append(cat('ender_pearl', '&5特殊', '&7战术道具', '\n'.join(special)))

# ---------------- 全部物品 ----------------
allitems = []
for i, m in enumerate(ALL):
    price = (i % 7) + 1
    allitems.append(item(price, m, 1))
parts.append(cat('chest', '&d全部物品', '&7可以购买任意物品', '\n'.join(allitems)))

yaml_text = '\n'.join(parts) + '\n'
open('/tmp/bwsrc/plugin/src/main/resources/shop.yml', 'w').write(yaml_text)
print("entries: armor=%d swords=%d tools=%d blocks=%d food=%d special=%d all=%d" % (
    len(armor), len(swords), len(tools), len(blocks), len(food), len(special), len(allitems)))
print("total lines:", yaml_text.count('\n'))
