package net.optifine.util.render.client.renderer.chunk.proxy;

import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.chunk.ChunkCompileTaskGenerator;
import net.minecraft.client.renderer.chunk.CompiledChunk;
import net.minecraft.client.renderer.chunk.ListedRenderChunk;
import net.minecraft.client.renderer.chunk.SetVisibility;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import net.optifine.util.render.client.renderer.SchematicRenderCache;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.proxy.ClientProxy;

public class SchematicRenderChunkList extends ListedRenderChunk {
    private final World localWorld;

    public SchematicRenderChunkList(World world, RenderGlobal renderGlobal, BlockPos pos, int index) {
        super(world, renderGlobal, index);
        this.localWorld = world;
    }

    @Override
    public void func_178581_b(float x, float y, float z, ChunkCompileTaskGenerator generator) {
        generator.func_178540_f().lock();
        try {
            if (generator.func_178546_a() == ChunkCompileTaskGenerator.Status.COMPILING) {
                BlockPos pos = this.func_178568_j();
                SchematicWorld schematic = (this.localWorld instanceof SchematicWorld)
                    ? (SchematicWorld) this.localWorld
                    : ClientProxy.schematic;

                if (schematic == null || pos.func_177958_n() < 0 || pos.func_177952_p() < 0
                        || pos.func_177958_n() >= schematic.getWidth() || pos.func_177952_p() >= schematic.getLength()) {
                    SetVisibility visibility = new SetVisibility();
                    visibility.func_178618_a(true);

                    CompiledChunk compiledChunk = new CompiledChunk();
                    compiledChunk.func_178488_a(visibility);
                    generator.func_178543_a(compiledChunk);
                    return;
                }
            }
        } finally {
            generator.func_178540_f().unlock();
        }

        super.func_178581_b(x, y, z, generator);
    }

    protected ChunkCache createRegionRenderCache(World world, BlockPos from, BlockPos to, int subtract) {
        return new SchematicRenderCache(world, from, to, subtract);
    }
}
