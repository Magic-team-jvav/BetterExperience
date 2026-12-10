# 更好的体验 1.3

适用于 Minecraft 1.21.1（NeoForge）。联机时客户端和服务端需一起更新。

#### 更新内容

## 新增功能

- 新增空间法杖、液体法杖和虚空法杖，可按形状批量放置方块、批量收放液体，以及搬运受支持的容器并保留其中物品。
- 新增弹药链。可从已注册的弹药中选择，包括药水箭和汇流弹药，设置使用顺序和每种弹药的连射发数。缺弹时自动跳过。也可在世界设置中开启大堆弹药免耗，并适配汇流新版的弹药选择接口。
- 新增首领宝藏袋商店和战利品兑换台。可购买已击败首领的宝藏袋，早期宝藏袋随世界进度降价。也可消耗宝藏袋换取其中指定的候选战利品。
- 新增随身微光转换。安装汇流来世后，使用瓶中微光船解锁，从 O 键菜单进入。可预览产物，并选择单次或全部转换。
- 新增防急眼模式、稀有掉落累计保底和随身增益站。近期连续死亡会触发复活保护，符合条件的稀有掉落按玩家累计，随身携带支持的增益站即可获得对应效果。
- 新增瞬间熔炼与烹饪、瞬间酿造、宠物保护、锻造模板保留等世界便利选项。未安装汇流来世时，可用原版制箭台批量制作箭。

## 功能重构

- 重做法爆魔杖和星爆魔杖的选区爆破操作。
- 重做自动钓鱼机。机器放在水源正上方，抛竿方向随附近水面调整，渲染实际使用的钓竿和浮标。独立运行时以潮涌核心合成，安装汇流来世时可用六件渔夫奖励饰品中的任意一件。渔获可按类别、物品、标签或正则筛选，也可从
  JEI 拖入排除栏。
- 重做药水袋，支持同类药水合并、容量按种类扩展、一键收纳和逐种开关常驻增益。相同药水达到设定数量后可持续提供对应效果。
- 重做自动贩卖机。机器绑定放置者，支持漏斗投货并按物品基础售价结算。收入存入钱币栏或猪猪存钱罐，和已有的钱币合并并自动进位。放置者离线或存不下收入时，待售物品会保留。
- 扩展 JEI 附近补料。左键填一份，Shift＋左键尽可能从附近可交互的箱子和木桶补齐完整份数。适用于原版工作台和汇流的重型工作台、困难模式砧、织布机、锯木机、固化机。
- 重整 O 键设置和拼音搜索。可集中调整自然刷怪速率、数量上限和生物筛选，按物品或模组调整堆叠上限，并分别控制四类生物的方块破坏。
- 调整高堆叠物品的掉落与合并规则。容器破坏时减少拆栈，附近同种且组件一致的掉落物可按实际堆叠上限合并。

## 修复

- 修复关闭自动存钱后，背包里的钱币仍被存入猪猪存钱罐的问题。

旧重铸模块及其方块已移除。

# Better Experience 1.3

For Minecraft 1.21.1 on NeoForge. Update both the client and server for multiplayer.

#### What's new

## New features

- Added the Space Staff, Fluid Staff, and Void Staff for placing blocks in shapes, moving fluids in bulk, and relocating
  supported containers with their contents.
- Added the Ammo Chain. Pick from registered ammo, including tipped arrows and Confluence ammo, and set the firing order
  and shot count for each entry. Missing ammo is skipped. A world option can also prevent ammo consumption above a
  configurable stack threshold. Supports Confluence's updated projectile selection API.
- Added the boss treasure bag shop and loot exchange. Buy bags from bosses defeated in the current world, with discounts
  on early bags as the world progresses, or exchange a bag for a selected eligible drop.
- Added portable Shimmer transmutation with Confluence. Use a Shimmer Ship to unlock it in the O-key menu. Preview the
  results and convert one batch or all complete batches.
- Added Anti-Rage respawn protection for repeated deaths, per-player pity tracking for eligible rare drops, and portable
  buff stations that work from the inventory.
- Added world convenience options including instant smelting, cooking and brewing, pet protection, and reusable smithing
  templates. Without Confluence, use the vanilla Fletching Table to craft arrows in batches.

## Reworked features

- Reworked area mining with the Magic Boom Staff and Star Boom Staff.
- Reworked the Automatic Fishing Machine. Place it directly above a water source. The angler casts toward nearby water
  and renders the rod and bobber in use. The recipe uses a Conduit in standalone play or any of six Angler reward
  accessories with Confluence installed. Filter catches by category, item, tag, or regular expression, or drag an item
  from JEI into the exclusion grid.
- Reworked the Potion Bag with merging, expanding capacity, one-click storage, and per-potion buff toggles. Eligible
  potions grant a sustained buff once their configured quantity is reached.
- Reworked the Auto Sell Machine. It is bound to its owner, accepts hopper input, and sells items at their base price.
  Proceeds merge with existing coins in the coin slots or Piggy Bank, converting denominations automatically. Stock
  stays in the machine if the owner is offline or the proceeds cannot be stored.
- Expanded nearby recipe transfer in JEI. Click to fill one set or Shift-click to fill as many complete sets as possible
  using nearby accessible chests and barrels. Supports the vanilla crafting table and Confluence's Heavy Work Bench,
  Hardmode Anvil, Loom, Sawmill, and Solidifier.
- Reorganized the O-key settings and added pinyin search. Adjust natural spawn rates, caps, and mob filters in one
  place, configure stack limits by item or mod, and control block damage from four mob types individually.
- Changed how oversized stacks drop and merge. Breaking a container creates fewer stacks, and nearby drops with the same
  item and components merge up to the configured limit.

## Fix

- Fixed coins still being deposited into the Piggy Bank after automatic coin storage was turned off.

The previous reforge module and its block have been removed.
