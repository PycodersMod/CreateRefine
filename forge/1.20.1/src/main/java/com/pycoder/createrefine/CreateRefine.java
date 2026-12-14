package com.pycoder.createrefine;

import com.mojang.logging.LogUtils;
import com.pycoder.createprobabilitytuning.api.FailureHandlers;
import com.pycoder.createrefine.config.ConfigRuntime;
import com.pycoder.createrefine.config.ConfigSnapshot;
import com.pycoder.createrefine.config.RefinementConfigLoader;
import com.pycoder.createrefine.processing.RefinementFailureHandler;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraft.util.Unit;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

@Mod(CreateRefine.MOD_ID)
public final class CreateRefine {
    public static final String MOD_ID = "create_refine";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile ConfigSnapshot CONFIG = ConfigSnapshot.empty();
    private final ConfigRuntime configRuntime;

    public CreateRefine() {
        FailureHandlers.register(RefinementFailureHandler.ID, RefinementFailureHandler::handle);
        Path configPath = FMLPaths.CONFIGDIR.get().resolve("create_refine.json");
        ensureDefaultConfig(configPath);
        configRuntime = new ConfigRuntime(configPath, new RefinementConfigLoader());
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarting);
        MinecraftForge.EVENT_BUS.addListener(this::onAddReloadListener);
        LOGGER.info("{} loaded", MOD_ID);
    }

    public static ConfigSnapshot config() {
        return CONFIG;
    }

    private static void ensureDefaultConfig(Path config) {
        if (Files.exists(config)) return;
        try (InputStream defaults = CreateRefine.class.getResourceAsStream(
                "/defaultconfigs/create_refine.json")) {
            if (defaults == null) throw new IOException("Default CR config resource is missing");
            Files.createDirectories(config.getParent());
            Files.copy(defaults, config);
            LOGGER.info("Created default Create: Refine configuration at {}", config);
        } catch (IOException exception) {
            LOGGER.error("Could not create Create: Refine configuration at {}", config, exception);
        }
    }

    private void onServerStarting(ServerStartingEvent event) {
        reloadConfig();
    }

    private void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new PreparableReloadListener() {
            @Override
            public CompletableFuture<Void> reload(PreparationBarrier barrier,
                                                   net.minecraft.server.packs.resources.ResourceManager resourceManager,
                                                   net.minecraft.util.profiling.ProfilerFiller preparationsProfiler,
                                                   net.minecraft.util.profiling.ProfilerFiller reloadProfiler,
                                                   java.util.concurrent.Executor backgroundExecutor,
                                                   java.util.concurrent.Executor gameExecutor) {
                return barrier.wait(Unit.INSTANCE).thenRunAsync(CreateRefine.this::reloadConfig, gameExecutor);
            }
        });
    }

    private void reloadConfig() {
        try {
            ConfigSnapshot snapshot = configRuntime.reload();
            CONFIG = snapshot;
            snapshot.diagnostics().forEach(message -> LOGGER.warn("Create: Refine config: {}", message));
            LOGGER.info("Loaded {} valid CR recipe definition(s)", snapshot.recipes().size());
        } catch (IOException exception) {
            LOGGER.error("Could not load {}; retaining the last valid Create: Refine config",
                    FMLPaths.CONFIGDIR.get().resolve("create_refine.json"), exception);
        }
    }
}
