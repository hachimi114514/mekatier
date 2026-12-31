// Put this in kubejs/server_scripts/ (requires KubeJS + KubeJS Mekanism).
// Works with Mekanism Recipe Tier 1.5.0+; .requiredTier(...) / .autoUpgrade(...) / .allowedTiers(...)
// are available on every mekanism recipe builder.
// Every tier MUST be written as "namespace:keyword" (e.g. 'mekanism:elite'); numbers and bare keywords
// are rejected.
ServerEvents.recipes(event => {
    // Only elite or ultimate smelting factories may run this one (default: auto-upgrade).
    event.recipes.mekanism.smelting('minecraft:iron_ingot', 'minecraft:iron_ore')
        .requiredTier('mekanism:elite')

    // Advanced or better.
    event.recipes.mekanism.enriching('mekanism:ingot_steel', 'minecraft:iron_ingot')
        .requiredTier('mekanism:advanced')

    // Explicit basic: basic factories (and up) only — plain machines can't run it.
    event.recipes.mekanism.crushing('minecraft:sand', 'minecraft:dirt')
        .requiredTier('mekanism:basic')

    // Turn off auto-upgrade and pin an exact list: advanced + ultimate only.
    event.recipes.mekanism.crushing('minecraft:flint', 'minecraft:gravel')
        .requiredTier('mekanism:advanced').autoUpgrade(false).allowedTiers(['mekanism:advanced', 'mekanism:ultimate'])

    // Auto-upgrade off, no list -> exact "elite" only (no ultimate).
    event.recipes.mekanism.crushing('minecraft:gravel', 'minecraft:cobblestone')
        .requiredTier('mekanism:elite').autoUpgrade(false)

    // 'mekanism:none' in the list lets plain machines run it too.
    event.recipes.mekanism.crushing('minecraft:sand', 'minecraft:dirt')
        .requiredTier('mekanism:elite').autoUpgrade(false).allowedTiers(['mekanism:none', 'mekanism:elite'])

    // allowedTiers alone -> auto-upgrade is implicitly off.
    event.recipes.mekanism.crushing('minecraft:gravel', 'minecraft:cobblestone')
        .allowedTiers(['mekanism:elite'])

    // Add-on tiers use their own namespace.
    event.recipes.mekanism.smelting('minecraft:diamond', 'minecraft:glowstone')
        .requiredTier('mekanism_extras:absolute')

    event.recipes.mekanism.smelting('minecraft:emerald', 'minecraft:diamond')
        .requiredTier('evolvedmekanism:quantum')

    // No requiredTier -> default rule: "无需" normally, or the steam tier while Mekanism Steam Era is loaded.
    // ('mekanism:none' explicitly means the "无需"/"普通" tier and is stored as its own rule.)
    event.recipes.mekanism.smelting('minecraft:gold_ingot', 'minecraft:gold_ore')
})
