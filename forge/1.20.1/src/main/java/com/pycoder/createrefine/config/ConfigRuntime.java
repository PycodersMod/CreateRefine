package com.pycoder.createrefine.config;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

public final class ConfigRuntime {
    private final Path path;
    private final RefinementConfigLoader loader;
    private final AtomicReference<ConfigSnapshot> current = new AtomicReference<>(ConfigSnapshot.empty());

    public ConfigRuntime(Path path, RefinementConfigLoader loader) {
        this.path = path;
        this.loader = loader;
    }

    public ConfigSnapshot reload() throws IOException {
        ConfigSnapshot next = loader.load(path);
        current.set(next);
        return next;
    }

    public ConfigSnapshot current() {
        return current.get();
    }
}
