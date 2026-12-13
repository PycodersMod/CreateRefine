package com.pycoder.createrefine;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Mod(CreateRefine.MOD_ID)
public final class CreateRefine {
    public static final String MOD_ID = "create_refine";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CreateRefine() {
        Path config = FMLPaths.CONFIGDIR.get().resolve("create_refine.json");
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
}
