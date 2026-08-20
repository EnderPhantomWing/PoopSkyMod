package com.tterrag.registrate.fabric.util;

import java.util.function.Supplier;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

/** Executes client-only registrations without loading client classes on a dedicated server. */
public final class EnvExecutor {
    private EnvExecutor() {}
    public static void runWhenOn(EnvType environment, Supplier<Runnable> action) {
        if (FabricLoader.getInstance().getEnvironmentType() == environment) {
            action.get().run();
        }

    }
}
