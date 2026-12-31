# Mekanism Recipe Tier (mekatier)

一款给 **Minecraft 1.21.1 / NeoForge** 的 **Mekanism 10.7.x** 扩展模组：让整合包作者在编写 Mekanism 配方时，可以可选地声明这条配方所需的**最低机器等级**；并配套 JEI 等级标签与「增压升级」，让不同等级的机器按配方要求分工。

## 功能概览

- **配方等级**：任意 Mekanism 配方（JSON / 数据包 / KubeJS / 附加模组）都可以可选地声明所需最低工厂等级；不写则保持原版行为（装了 Mekanism Steam Era 时默认变为蒸汽等级）。
- **等级过滤**：等级不够的机器会跳过该配方并继续寻找可用配方，普通机器与各等级工厂各司其职。
- **JEI 等级标签**：在 Mekanism 及兼容附加模组的 JEI 配方页左下角显示所需等级与悬停说明。
- **增压升级**：给工厂（以及 Steam Era 的蒸汽机器）安装对应等级的增压升级，即可越级执行更高等级配方，并附带可配置的处理速度 / 能量（或蒸汽）消耗倍率；支持数据包按等级覆盖。
- **等级体系**：原版 基础 / 高级 / 精英 / 终极，以及 Mekanism Extras（绝对系）与 Evolved Mekanism（超频系）两套互不通用的附加等级；支持自动向上兼容与精确等级列表。

## 前置

- **必需**：Minecraft 1.21.1、NeoForge 21.1.x、Mekanism 10.7.x。
- **可选**：
  - **KubeJS + KubeJS Mekanism（+ KubeJS Mekanism Extends）**：KubeJS 脚本写法。
  - **JEI**：配方页等级标签。
  - **Jade + MekaJadeUpgrades**：Jade 提示里显示增压升级图标。
  - **Configured / Another Config Manager**：游戏内配置界面（未装时使用 NeoForge 内置配置屏）。
  - **Mekanism Extras / Evolved Mekanism / Evolved Mekanism Extras / More Machine (MekMM) / Mekanism Sun**：附加等级、工厂与配方类型兼容。

## 联动

- **Mekanism Steam Era**：加载后，未写等级的默认配方变为**蒸汽**等级（所有机器包括裸蒸汽机器都能跑）；原「无需」等级改显示为**普通**，裸蒸汽机器需要安装**蒸汽增压升级**才能执行显式声明 `mekanism:none` 的普通配方；同时注册蒸汽增压升级物品。
- **附加模组**：Mekanism Extras、Evolved Mekanism、Evolved Mekanism Extras、More Machine (MekMM)、Mekanism Sun 的工厂与配方类型自动兼容；两大附加模组的等级家族互不通用。
- **KubeJS**：配方构造器提供 `.requiredTier(...)` / `.autoUpgrade(...)` / `.allowedTiers(...)` 链式方法。
- **JEI**：显示每个配方所需等级；Steam Era 的蒸汽机器也会作为催化剂出现在对应配方页。

## 安装与构建

- 把 jar 放入 `mods/` 即可，需要 Mekanism 10.7.x。多人游戏中客户端与服务端需使用一致的配置（含增压升级注册项），否则可能无法进服。
- 从源码构建：将编译依赖 jar（Mekanism、KubeJS/Rhino、JEI、Jade）放入 `libs/`，运行 `./gradlew build`，产物在 `build/libs/`。

## 📖 文档

详细的配方 JSON 字段、完整等级表、KubeJS API、JEI 显示、增压升级与数据包覆盖、配置项及常见问题，请见 **[GitHub Wiki](https://github.com/hachimi114514/mekatier/wiki)**。Wiki 的 Markdown 源文件也存放在本仓库的 [`wiki/`](wiki) 目录中。

## ⚠️ 开源与 AI 生成声明

- **开源协议**：本项目以 [MIT License](LICENSE) 开源。
- **代码**：**代码完全由人工智能（AI）生成**，未经过系统性的专业代码审计。
- **贴图**：**贴图由人工绘制 + AI 修改**（包含物品贴图与预览图）。
- **测试**：**仅进行了人工初步测试**，不保证没有 bug、兼容性问题或数值失衡；在整合包/存档中使用前请自行备份，使用风险自负。
- 欢迎提 Issue / PR 帮忙改进，但请理解作者与代码生成工具均不对使用后果承担责任。
