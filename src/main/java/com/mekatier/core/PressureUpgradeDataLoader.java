package com.mekatier.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mekatier.MekatierMod;
import java.io.BufferedReader;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Server datapack reload listener for {@code data/<namespace>/mekatier/pressure_upgrades.json}.
 *
 * <p>Each file is a JSON object keyed by {@link PressureUpgradeKind#dataKey()}; each value may set
 * {@code speed}, {@code energy}, {@code tier_jump} (also accepted as {@code tierJump}) and
 * {@code max_install} (also accepted as {@code maxInstall}). Values omitted from a file fall back to the
 * defaults from {@code MekatierConfig}, and later files (other namespaces, lexicographically) can
 * override earlier ones; the mod's own namespace is applied first so datapacks win.
 */
public final class PressureUpgradeDataLoader
        extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static final Gson GSON = new GsonBuilder().setLenient().create();

    public PressureUpgradeDataLoader() {
    }

    @Override
    protected Map<ResourceLocation, JsonElement> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        Comparator<ResourceLocation> order = Comparator
                .comparingInt((ResourceLocation id) -> MekatierMod.MODID.equals(id.getNamespace()) ? 0 : 1)
                .thenComparing(ResourceLocation::toString);
        Map<ResourceLocation, JsonElement> files = new TreeMap<>(order);
        Map<ResourceLocation, Resource> found = resourceManager.listResources(
                PressureUpgradeEffects.DATA_DIRECTORY,
                id -> id.getPath().equals(PressureUpgradeEffects.DATA_PATH));
        for (Map.Entry<ResourceLocation, Resource> entry : found.entrySet()) {
            try (BufferedReader reader = entry.getValue().openAsReader()) {
                JsonElement element = GsonHelper.fromJson(GSON, reader, JsonElement.class);
                if (element != null) {
                    files.put(entry.getKey(), element);
                }
            } catch (Exception e) {
                MekatierMod.LOGGER.warn("Failed to read pressure upgrade data {}: {}", entry.getKey(), e.getMessage());
            }
        }
        return files;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<PressureUpgradeKind, PressureUpgradeEffects.Effect> loaded = new EnumMap<>(PressureUpgradeKind.class);
        for (Map.Entry<ResourceLocation, JsonElement> file : files.entrySet()) {
            if (!(file.getValue() instanceof JsonObject root)) {
                MekatierMod.LOGGER.warn("Pressure upgrade data {} must be a JSON object", file.getKey());
                continue;
            }
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                PressureUpgradeKind kind = PressureUpgradeKind.byKey(entry.getKey());
                if (kind == null) {
                    MekatierMod.LOGGER.warn("Unknown pressure upgrade '{}' in {}", entry.getKey(), file.getKey());
                    continue;
                }
                if (!(entry.getValue() instanceof JsonObject object)) {
                    MekatierMod.LOGGER.warn("Pressure upgrade '{}' in {} must be a JSON object", entry.getKey(), file.getKey());
                    continue;
                }
                PressureUpgradeEffects.Effect base = loaded.getOrDefault(kind, PressureUpgradeEffects.defaults());
                loaded.put(kind, parse(kind, object, base, file.getKey()));
            }
        }
        PressureUpgradeEffects.replaceAll(loaded);
        if (!loaded.isEmpty()) {
            MekatierMod.LOGGER.info("Loaded pressure upgrade overrides for {} variant(s) from data packs", loaded.size());
        }
    }

    private static PressureUpgradeEffects.Effect parse(PressureUpgradeKind kind, JsonObject object,
            PressureUpgradeEffects.Effect base, ResourceLocation source) {
        double speed = readDouble(object, "speed", base.speed(), kind, source);
        double energy = readDouble(object, "energy", base.energy(), kind, source);
        int tierJump = readInt(object, "tier_jump", "tierJump", base.tierJump(),
                PressureUpgradeEffects.MIN_TIER_JUMP, PressureUpgradeEffects.MAX_TIER_JUMP, kind, source);
        int maxInstall = readInt(object, "max_install", "maxInstall", base.maxInstall(),
                PressureUpgradeEffects.MIN_INSTALL, PressureUpgradeEffects.MAX_INSTALL, kind, source);
        if (speed < PressureUpgradeEffects.MIN_MULTIPLIER || speed > PressureUpgradeEffects.MAX_MULTIPLIER) {
            MekatierMod.LOGGER.warn("Pressure upgrade '{}' speed {} in {} is out of range, clamping",
                    kind.dataKey(), speed, source);
        }
        if (energy < PressureUpgradeEffects.MIN_MULTIPLIER || energy > PressureUpgradeEffects.MAX_MULTIPLIER) {
            MekatierMod.LOGGER.warn("Pressure upgrade '{}' energy {} in {} is out of range, clamping",
                    kind.dataKey(), energy, source);
        }
        return new PressureUpgradeEffects.Effect(speed, energy, tierJump, maxInstall);
    }

    private static double readDouble(JsonObject object, String key, double fallback,
            PressureUpgradeKind kind, ResourceLocation source) {
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            double value = element.getAsDouble();
            if (Double.isFinite(value) && value > 0.0D) {
                return value;
            }
        }
        MekatierMod.LOGGER.warn("Invalid {} for pressure upgrade '{}' in {}, keeping {}", key, kind.dataKey(), source, fallback);
        return fallback;
    }

    private static int readInt(JsonObject object, String key, String alias, int fallback, int min, int max,
            PressureUpgradeKind kind, ResourceLocation source) {
        JsonElement element = object.has(key) ? object.get(key) : object.get(alias);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        if (element.isJsonPrimitive()) {
            JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isNumber()) {
                int value = primitive.getAsInt();
                if (value >= min && value <= max) {
                    return value;
                }
                MekatierMod.LOGGER.warn("{} {} for pressure upgrade '{}' in {} is out of range [{}..{}], clamping",
                        key, value, kind.dataKey(), source, min, max);
                return Math.max(min, Math.min(max, value));
            }
        }
        MekatierMod.LOGGER.warn("Invalid {} for pressure upgrade '{}' in {}, keeping {}", key, kind.dataKey(), source, fallback);
        return fallback;
    }
}
