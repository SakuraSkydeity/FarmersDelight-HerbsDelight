# 玄枢农草乐事 · Skydeity Herbs
> 作者：skydeity · 版本 0.1.0 · MC 1.21.1 / NeoForge 21.1.248+
---
| 项 | 值 |
|---|---|
| modid | `skydeityherbs` |
| 中文名 | 玄枢农草乐事 |
| 包名 | `skydeity.herbs` / `skydeity.herbs.kitchen` |
| 产物 | `build/libs/SkydeityHerbs-0.1.0.jar` |
| 前置 | **`farmersdelight`（required，`[1.3.4,)`，`ordering = AFTER`）**；neoforge + minecraft 两条照旧 |

## 1. 目录

```
SkydeityHerbs_1.21/
├─ .none/                      活文档（本文件 + ROADMAP-herbs.md）+ FarmersDelight 源码与 jar
├─ build.gradle                只挂 moddev 插件 + 一条 compileOnly（农夫乐事的 jar）
├─ gradle.properties           mod_id / mod_name / 版本 / NeoForge 版本
├─ settings.gradle
├─ gradle/wrapper/ + gradlew.bat
├─ tools/selfcheck.py          资源自检（模型 / blockstate / 语言 / 贴图 / 杂物）
├─ tools/xuanshu_kitchen.py   ★ 厨具方块贴图生成（淡紫粉 + 品红火焰重上色）
├─ tools/clean_crop_stage0.py     0% 生长图清理（抠灰绿罩子 / 灰白雪帽）
├─ tools/herb_foods.py        新增 3 曲奇 + 2 卷饼的 16×16 贴图
├─ tools/xuanshu_bonemeal.py  玄枢骨粉贴图（原版骨粉换蓝紫 + 星辰）
├─ tools/herb_effects.py      ★ 三个状态图标（三心 / 裂心，参考图风格）
├─ tools/ref_textures.py      ★ 参考图抠图缩放（蛋 → herbs_spawn / 灵芝 → 物品贴图）
├─ tools/fried_milk_trim.py   炸牛奶贴图去白边（半透明像素改成邻居色）
├─ tools/_ref/                    两张参考图原件（spawn_ref.jpg / lingzhi_ref.jpg）
├─ tools/_bak_food_328/        七张旧食物贴图备份（派×4 / 卷饼×2 / 曲奇，32px 版）
└─ src/main/
   ├─ java/skydeity/herbs/
   │   ├─ SkydeityHerbs.java        @Mod 主类：注册 BLOCKS / ITEMS / BE / MENUS / TABS
   │   ├─ HerbsBlocks.java          15 个方块（11 作物 + 花块 + 成株 + 厨锅 + 炉灶）
   │   ├─ HerbsItems.java           40 件物品（11 果实 + 11 种子 + 14 成品 + 菟丝子 + 2 设备 + 骨粉）
   │   ├─ HerbsCropBlock.java       三阶段作物，落脚基质五档
   │   ├─ HerbsCreativeTabs.java    单个页签（图标 = 玄枢炉灶）
   │   ├─ EffectFoodItem.java       带药水效果的果实（提示按原版药水样式写）
   │   ├─ effect/
   │   │   ├─ HerbsEffects.java        三个状态注册（DeferredHolder）
   │   │   ├─ HerbsHealEffect.java     欣悦柔心：三项属性按等级翻倍
   │   │   ├─ HerbsDamageEffect.java   断肠蚀骨：正面标记 + 真伤类型 key
   │   │   ├─ HerbsSpawnEffect.java    归魂返生：正面标记
   │   │   └─ HerbsEffectEvents.java   真伤改判 / 死亡拦截传送（游戏总线）
│   ├─ XuanShuBoneMealItem.java  玄枢骨粉（原版骨粉效果，不消耗）
│   ├─ HerbsClientEvents.java    13 个方块的 cutout + 锅界面 + 炉灶渲染器注册
   │   └─ kitchen/
   │       ├─ HerbsBlockEntities.java          两个方块实体类型 + 物品能力
   │       ├─ XuanShuCookingPotBlock.java      厨锅方块（继承 FD CookingPotBlock）
   │       ├─ XuanShuCookingPotBlockEntity.java 厨锅实体（继承 FD 的，只改类型/菜单/名字）
   │       ├─ XuanShuCookingPotMenu.java       菜单（继承 FD 的，改类型 + stillValid）
   │       ├─ XuanShuStoveBlock.java           炉灶方块（继承 FD StoveBlock）
   │       ├─ XuanShuStoveBlockEntity.java     炉灶实体（继承 FD AbstractStoveBlockEntity）
   │       └─ client/
   │           ├─ XuanShuCookingPotScreen.java AE 亮色风界面（面板 + 槽位 + 箭头全代码画）
   │           └─ GuiPaint.java                画笔：面板 / 槽位 / 进度箭 / 火苗
   └─ resources/
      ├─ META-INF/neoforge.mods.toml
      ├─ assets/skydeityherbs/
      │   ├─ blockstates/           15 个（作物 13 / 锅 24 变体 / 炉灶 8 变体）
      │   ├─ models/block/          39 个（作物十字 34 + 锅 3 + 炉灶 2）
      │   ├─ models/item/           39 个（果实与成品 36 + 两件设备 + 骨粉）
      │   ├─ textures/block/        47 张（作物 34 + 锅 7 + 炉灶 6，另 2 个 .mcmeta 是炉灶动画）
      │   ├─ textures/item/         37 张（果实 32×32 / 种子与成品 16×16）
      │   └─ lang/zh_cn.json        64 键（含种子 lore 的 6 个键与「食用后：」）
      └─ data/
          ├─ skydeityherbs/
          │   ├─ recipe/            13 条 `farmersdelight:cooking` + 2 条设备合成
          │   └─ loot_table/blocks/ 15 张
          ├─ farmersdelight/tags/block/heat_sources.json   ★ 把玄枢炉灶挂进热源标签
          └─ minecraft/tags/block/mineable/pickaxe.json
```
