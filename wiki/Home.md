# Mekanism Recipe Tier（mekatier）Wiki

**Mekanism Recipe Tier** 是一个给 **Minecraft 1.21.1 / NeoForge / Mekanism 10.7.x** 用的模组：写 Mekanism 配方时，可以可选地声明这条配方至少需要什么等级的机器才能执行，并在 JEI 配方页左下角显示所需等级；还提供「增压升级」让机器可以越级执行更高等级的配方。

## 快速导航

- [[配方等级]]：`requiredTier` / `autoUpgrade` / `allowedTiers` 的写法、全部等级表、与 Steam Era 的默认规则联动
- [[KubeJS用法]]：`.requiredTier(...)` / `.autoUpgrade(...)` / `.allowedTiers(...)` 链式调用
- [[JEI显示]]：配方页左下角的等级标签、颜色与悬停提示
- [[增压升级]]：精细化管理、旧版模式、蒸汽增压升级、数据包覆盖与配置
- [[安装与构建]]：运行依赖、可选的兼容模组、克隆后如何构建
- [[常见问题]]：机器不动、蒸汽机器跑不了「普通」配方等常见疑问

## 核心概念

- **配方等级**：每条 Mekanism 配方可以带一个 `requiredTier`（写成 `命名空间:关键字`，如 `mekanism:basic`、`mekanism_extras:absolute`、`evolvedmekanism:quantum`、`mekanism_steam_era:steam`）。没写时使用**默认规则**。
- **默认规则**：
  - 没装 **Mekanism Steam Era**：默认是 **无需**（`mekanism:none`），普通机器和任意工厂都能跑，和原版 Mekanism 一样。
  - 装了 **Mekanism Steam Era**：默认变为 **蒸汽**（`mekanism_steam_era:steam`），所有机器（包括裸蒸汽机器）都能跑；显式写 `mekanism:none` 的配方显示为 **普通**，裸蒸汽机器需要装蒸汽增压升级才能跑。
- **机器能力**：普通机器只有「无需/蒸汽」层级；有等级的只有工厂（基础/高级/精英/终极，以及 Mekanism Extras / Evolved Mekanism 的附加等级）。
- **过滤**：机器查找配方时会跳过等级不够的配方并继续往后找，所以同一输入有低等级和高等级配方时低等级机器仍能正常工作。

## 开源与 AI 声明

- 本项目以 [MIT License](https://github.com/hachimi114514/mekatier/blob/main/LICENSE) 开源。
- **代码完全由人工智能（AI）生成**，贴图由**人工绘制 + AI 修改**，**仅进行了人工初步测试**。
- 不保证没有 bug 或兼容性问题，使用前请自行备份，风险自负。

## 相关项目

- [Mekanism Steam Era](https://github.com/hachimi114514/mekanism_steam_era)：提供蒸汽等级与四台蒸汽机器、蒸汽锅炉的扩展模组（可选联动）。
