package com.zambranogg.oneblock;

import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

public class VoidNetherGenerator extends ChunkGenerator {

    @Override
    public void generateSurface(@NotNull WorldInfo worldInfo,
                                @NotNull java.util.Random random,
                                int chunkX, int chunkZ,
                                @NotNull ChunkData chunkData) {
        // No generamos nada — chunk completamente vacío
    }

    @Override
    public boolean shouldGenerateDecorations() { return false; }

    @Override
    public boolean shouldGenerateMobs()         { return false; }

    @Override
    public boolean shouldGenerateStructures()   { return false; }

    @Override
    public boolean shouldGenerateCaves()        { return false; }
}
