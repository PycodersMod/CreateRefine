package com.pycoder.createrefine.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.pycoder.createrefine.probability.RefinementProbabilityConfig;
import com.pycoder.createprobabilitytuning.api.FailureHandlers;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public final class RefinementConfigLoader {
    public ConfigSnapshot load(Path path) throws IOException {
        JsonElement parsed;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            parsed = JsonParser.parseReader(reader);
        } catch (JsonParseException exception) {
            throw new IOException("配置不是有效 JSON: " + exception.getMessage(), exception);
        }
        if (parsed == null || !parsed.isJsonObject()) {
            throw new IOException("配置根节点必须是 JSON 对象");
        }
        JsonObject root = parsed.getAsJsonObject();
        int schemaVersion = readSchemaVersion(root);
        JsonElement recipeElement = root.get("recipes");
        if (recipeElement == null || !recipeElement.isJsonObject()) {
            throw new IOException("配置缺少 recipes 对象");
        }

        Map<String, ConfiguredRefinement> recipes = new LinkedHashMap<>();
        ArrayList<String> diagnostics = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : recipeElement.getAsJsonObject().entrySet()) {
            String id = entry.getKey();
            if (!entry.getValue().isJsonObject()) {
                diagnostics.add(id + ": 配方定义必须是 JSON 对象，已跳过");
                continue;
            }
            JsonObject definition = entry.getValue().getAsJsonObject();
            try {
                ResourceLocation recipeId = ResourceLocation.tryParse(id);
                if (recipeId == null) throw new IllegalArgumentException("配方 ID 格式无效");
                TagKey<Item> inputTag = readInputTag(definition);
                int priority = readPriority(definition);
                validateFailureHandler(definition);
                RefinementProbabilityConfig probability = RefinementProbabilityConfig.fromRecipe(definition);
                recipes.put(id, new ConfiguredRefinement(recipeId, inputTag, priority, definition, probability));
            } catch (RuntimeException exception) {
                diagnostics.add(id + ": " + exception.getMessage() + "，已跳过");
            }
        }
        return new ConfigSnapshot(schemaVersion, recipes, diagnostics);
    }

    private static TagKey<Item> readInputTag(JsonObject definition) {
        JsonElement recipe = definition.get("recipe");
        if (recipe == null || !recipe.isJsonObject()) {
            throw new IllegalArgumentException("缺少 recipe 对象");
        }
        JsonElement ingredient = recipe.getAsJsonObject().get("ingredient");
        if (ingredient == null || !ingredient.isJsonObject()) {
            throw new IllegalArgumentException("recipe.ingredient 必须是对象");
        }
        JsonElement tagElement = ingredient.getAsJsonObject().get("tag");
        if (tagElement == null || !tagElement.isJsonPrimitive() || !tagElement.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("recipe.ingredient.tag 必须是物品标签 ID");
        }
        ResourceLocation tagId = ResourceLocation.tryParse(tagElement.getAsString());
        if (tagId == null) throw new IllegalArgumentException("物品标签 ID 格式无效");
        return TagKey.create(Registries.ITEM, tagId);
    }

    private static void validateFailureHandler(JsonObject definition) {
        JsonElement handler = definition.get("failure_handler");
        if (handler == null || handler.isJsonNull()) return;
        if (!handler.isJsonPrimitive() || !handler.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("failure_handler 必须是处理器 ID 字符串");
        }
        String id = handler.getAsString();
        if (ResourceLocation.tryParse(id) == null) {
            throw new IllegalArgumentException("failure_handler 必须使用命名空间 ID");
        }
        if (!FailureHandlers.isRegistered(id)) {
            throw new IllegalArgumentException("CPT 未注册失败处理器: " + id);
        }
    }

    private static int readPriority(JsonObject definition) {
        JsonElement priority = definition.get("priority");
        if (priority == null) return 0;
        if (!priority.isJsonPrimitive() || !priority.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("priority 必须是整数");
        }
        double number = priority.getAsDouble();
        if (!Double.isFinite(number) || number != Math.rint(number)
                || number < Integer.MIN_VALUE || number > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("priority 必须是有效整数");
        }
        return (int) number;
    }

    private static int readSchemaVersion(JsonObject root) throws IOException {
        JsonElement version = root.get("schema_version");
        if (version == null || !version.isJsonPrimitive() || !version.getAsJsonPrimitive().isNumber()) {
            throw new IOException("schema_version 必须是整数");
        }
        double number = version.getAsDouble();
        if (!Double.isFinite(number) || number != Math.rint(number) || number != 1) {
            throw new IOException("不支持的 schema_version: " + number);
        }
        return (int) number;
    }
}
