package net.optifine.util.render.client.renderer.chunk.overlay;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.chunk.ChunkCompileTaskGenerator;
import net.minecraft.client.renderer.chunk.CompiledChunk;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import net.optifine.util.core.client.renderer.GeometryTessellator;
import net.optifine.util.render.client.renderer.chunk.CompiledOverlay;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.handler.ConfigurationHandler;
import net.optifine.util.render.proxy.ClientProxy;

public class RenderOverlay extends RenderChunk {
    private final VertexBuffer vertexBuffer;
    private final World localWorld;

    public RenderOverlay(World world, RenderGlobal renderGlobal, int index) {
        super(world, renderGlobal, index);
        this.localWorld = world;
        this.vertexBuffer = OpenGlHelper.func_176075_f() ? new VertexBuffer(DefaultVertexFormats.field_181706_f) : null;
    }

    @Override
    public VertexBuffer func_178565_b(int layer) {
        return this.vertexBuffer;
    }

    @Override
    public void func_178581_b(float x, float y, float z, ChunkCompileTaskGenerator generator) {
        CompiledOverlay compiledOverlay = new CompiledOverlay();
        BlockPos from = this.func_178568_j();
        BlockPos to = from.func_177982_a(15, 15, 15);
        BlockPos fromEx = from.func_177982_a(-1, -1, -1);
        BlockPos toEx = to.func_177982_a(1, 1, 1);
        ChunkCache chunkCache;
        SchematicWorld schematic;

        generator.func_178540_f().lock();
        try {
            if (generator.func_178546_a() != ChunkCompileTaskGenerator.Status.COMPILING) {
                return;
            }
            schematic = (this.localWorld instanceof SchematicWorld)
                ? (SchematicWorld) this.localWorld
                : ClientProxy.schematic;

            if (schematic == null || from.func_177958_n() < 0 || from.func_177952_p() < 0
                    || from.func_177958_n() >= schematic.getWidth() || from.func_177952_p() >= schematic.getLength()) {
                generator.func_178543_a(CompiledChunk.field_178502_a);
                return;
            }

            chunkCache = new ChunkCache(schematic, fromEx, toEx, 1);
            generator.func_178543_a(compiledOverlay);
        } finally {
            generator.func_178540_f().unlock();
        }

        VisGraph visgraph = new VisGraph();

        if (!chunkCache.func_72806_N()) {
            ++field_178592_a;

            WorldClient mcWorld = Minecraft.func_71410_x().field_71441_e;
            BlockRenderLayer layer = BlockRenderLayer.TRANSLUCENT;
            BufferBuilder buffer = generator.func_178545_d().func_179038_a(layer);

            GeometryTessellator.setStaticDelta(ConfigurationHandler.blockDelta);

            RenderOverlay.BlockType[][][] types = new RenderOverlay.BlockType[18][18][18];
            BlockPos.MutableBlockPos mcPos = new BlockPos.MutableBlockPos();

            for (BlockPos.MutableBlockPos pos : BlockPos.func_177975_b(fromEx, toEx)) {
                if (!schematic.isInside(pos) || !schematic.layerMode.shouldUseLayer(schematic, pos.func_177956_o())) {
                    continue;
                }

                int secX = pos.func_177958_n() - fromEx.func_177958_n();
                int secY = pos.func_177956_o() - fromEx.func_177956_o();
                int secZ = pos.func_177952_p() - fromEx.func_177952_p();

                IBlockState schBlockState = schematic.func_180495_p(pos);
                Block schBlock = schBlockState.func_177230_c();

                if (schBlockState.func_185914_p()) {
                    visgraph.func_178606_a(pos);
                }

                mcPos.func_181079_c(
                    pos.func_177958_n() + schematic.position.func_177958_n(),
                    pos.func_177956_o() + schematic.position.func_177956_o(),
                    pos.func_177952_p() + schematic.position.func_177952_p()
                );

                IBlockState mcBlockState = mcWorld.func_180495_p(mcPos);
                Block mcBlock = mcBlockState.func_177230_c();

                boolean isSchAirBlock = schematic.func_175623_d(pos);
                boolean isMcAirBlock = mcWorld.func_175623_d(mcPos) || ConfigurationHandler.isExtraAirBlock(mcBlock);

                if (ConfigurationHandler.highlightAir) {
                    if (!isMcAirBlock && isSchAirBlock) {
                        types[secX][secY][secZ] = RenderOverlay.BlockType.EXTRA_BLOCK;
                        continue;
                    }
                }

                if (ConfigurationHandler.highlight) {
                    if (!isMcAirBlock) {
                        if (schBlock != mcBlock) {
                            types[secX][secY][secZ] = RenderOverlay.BlockType.WRONG_BLOCK;
                        } else if (schBlock.func_176201_c(schBlockState) != mcBlock.func_176201_c(mcBlockState)) {
                            types[secX][secY][secZ] = RenderOverlay.BlockType.WRONG_META;
                        }
                    } else if (!isSchAirBlock) {
                        types[secX][secY][secZ] = RenderOverlay.BlockType.MISSING_BLOCK;
                    }
                }
            }

            for (BlockPos.MutableBlockPos pos : BlockPos.func_177975_b(from, to)) {
                int secX = pos.func_177958_n() - fromEx.func_177958_n();
                int secY = pos.func_177956_o() - fromEx.func_177956_o();
                int secZ = pos.func_177952_p() - fromEx.func_177952_p();

                RenderOverlay.BlockType type = types[secX][secY][secZ];

                if (type != null) {
                    if (!compiledOverlay.func_178492_d(layer)) {
                        compiledOverlay.func_178493_c(layer);
                        this.func_178573_a(buffer, from);
                    }

                    int sides = a(types, secX, secY, secZ);
                    GeometryTessellator.drawCuboid(buffer, pos, sides, 0x3F000000 | type.color);
                    compiledOverlay.func_178486_a(layer);
                }
            }

            if (compiledOverlay.func_178492_d(layer)) {
                if (layer == BlockRenderLayer.TRANSLUCENT && !compiledOverlay.func_178491_b(layer)) {
                    buffer.func_181674_a(x, y, z);
                    compiledOverlay.func_178494_a(buffer.func_181672_a());
                }
                buffer.func_178977_d();
            }
        }

        compiledOverlay.func_178488_a(visgraph.func_178607_a());
    }

    private int a(RenderOverlay.BlockType[][][] types, int x, int y, int z) {
        if (!(x > 0 && x < 17)) {
            throw new IndexOutOfBoundsException("x cannot be in padding: " + x);
        }
        if (!(y > 0 && y < 17)) {
            throw new IndexOutOfBoundsException("y cannot be in padding: " + y);
        }
        if (!(z > 0 && z < 17)) {
            throw new IndexOutOfBoundsException("z cannot be in padding: " + z);
        }

        int sides = 0;
        final RenderOverlay.BlockType type = types[x][y][z];

        if (types[x][y - 1][z] != type) {
            sides |= 0x01;
        }
        if (types[x][y + 1][z] != type) {
            sides |= 0x02;
        }
        if (types[x][y][z - 1] != type) {
            sides |= 0x04;
        }
        if (types[x][y][z + 1] != type) {
            sides |= 0x08;
        }
        if (types[x - 1][y][z] != type) {
            sides |= 0x10;
        }
        if (types[x + 1][y][z] != type) {
            sides |= 0x20;
        }

        return sides;
    }

    public void func_178573_a(BufferBuilder buffer, BlockPos pos) {
        buffer.func_181668_a(7, DefaultVertexFormats.field_181706_f);
        buffer.func_178969_c(-pos.func_177958_n(), -pos.func_177956_o(), -pos.func_177952_p());
    }

    @Override
    public void func_178566_a() {
        super.func_178566_a();
        if (this.vertexBuffer != null) {
            this.vertexBuffer.func_177362_c();
        }
    }

    public enum BlockType {
        EXTRA_BLOCK(12517567),
        WRONG_BLOCK(16711680),
        WRONG_META(12541696),
        MISSING_BLOCK(49151);

        public final int color;

        BlockType(int color) {
            this.color = color;
        }
    }
}
