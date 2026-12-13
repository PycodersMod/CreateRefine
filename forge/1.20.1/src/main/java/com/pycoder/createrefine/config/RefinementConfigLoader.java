package com.pycoder.createrefine.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.pycoder.createrefine.probability.RefinementProbabilityConfig;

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
                RefinementProbabilityConfig probability = RefinementProbabilityConfig.fromRecipe(definition);
                recipes.put(id, new ConfiguredRefinement(id, definition, probability));
            } catch (RuntimeException exception) {
                diagnostics.add(id + ": " + exception.getMessage() + "，已跳过");
            }
        }
        return new ConfigSnapshot(schemaVersion, recipes, diagnostics);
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
