# KubeJS 用法

安装 **KubeJS** 与 **KubeJS Mekanism** 后，本模组会被 KubeJS 当作插件自动加载，所有 `mekanism` 配方构造器上会多出可链式调用的 `.requiredTier(...)`、`.autoUpgrade(...)`、`.allowedTiers(...)`。

```js
// kubejs/server_scripts/xxx.js
ServerEvents.recipes(event => {
    // 只有精英/终极工厂能跑（默认自动向上兼容）
    event.recipes.mekanism.smelting('minecraft:iron_ingot', 'minecraft:iron_ore')
        .requiredTier('mekanism:elite')

    // 必须带命名空间：mekanism:basic / mekanism_extras:absolute / evolvedmekanism:quantum / mekanism_steam_era:steam
    event.recipes.mekanism.enriching('mekanism:ingot_steel', 'minecraft:iron_ingot')
        .requiredTier('mekanism:advanced')

    // 关闭自动向上兼容，只让高级和终极工厂跑
    event.recipes.mekanism.crushing('minecraft:gravel', 'minecraft:cobblestone')
        .requiredTier('mekanism:advanced')
        .autoUpgrade(false)
        .allowedTiers(['mekanism:advanced', 'mekanism:ultimate'])

    // 关闭自动向上兼容、不写数组 -> 精确只要「精英」一个等级
    event.recipes.mekanism.crushing('minecraft:flint', 'minecraft:gravel')
        .requiredTier('mekanism:elite').autoUpgrade(false)

    // 列表里带 mekanism:none 表示普通机器也能跑（装了 Steam Era 时显示为「普通」等级）
    event.recipes.mekanism.crushing('minecraft:sand', 'minecraft:dirt')
        .requiredTier('mekanism:elite').autoUpgrade(false)
        .allowedTiers(['mekanism:none', 'mekanism:elite'])

    // 只写 allowedTiers -> 自动关闭向上兼容
    event.recipes.mekanism.crushing('minecraft:sand', 'minecraft:dirt')
        .allowedTiers(['mekanism:elite'])

    // 直接使用附加模组或 Steam Era 的等级
    event.recipes.mekanism.smelting('minecraft:diamond', 'minecraft:glowstone')
        .requiredTier('mekanism_extras:absolute')

    // 显式声明 mekanism:none：装了 Steam Era 时是「普通」等级（裸蒸汽机器需要蒸汽增压升级）
    event.recipes.mekanism.smelting('minecraft:gold_ingot', 'minecraft:gold_ore')
        .requiredTier('mekanism:none')

    // 不写 requiredTier -> 默认规则（未装 Steam Era 是无需，装了是蒸汽）
    event.recipes.mekanism.crushing('minecraft:gravel', 'minecraft:cobblestone')
})
```

## 支持的命名空间

- `mekanism`（KubeJS Mekanism 提供的全部配方类型）
- `mekmm`（More Machine）
- `evolvedmekanism`（Evolved Mekanism：`alloying` / `melting` / `solidifying` / `chemixing` / `fluid_combining` / `fluid_alloying` / `apt`）
- `mekanismsun`（Mekanism Sun）

## 注意事项

- 参数与 JSON 写法一致，必须是 `namespace:keyword` 形式的字符串；数字与裸关键字（`1`、`'elite'`）不再接受。
- 写错值（如 `'legendary'`）会在 KubeJS 日志里报明确错误（`Invalid requiredTier ...` / `Invalid allowedTiers entry ...`），该条配方不会生成。
- 链式函数会往生成的配方 JSON 里补字段，同时在脚本执行时按配方 ID 单独记录一份规则；即使配方 JSON 被其他模组重写/重新序列化，等级也不会丢。
- 没装 KubeJS 时插件类不会被加载，模组照常工作。
- 完整示例见仓库中的 `examples/kubejs_example.js`。
