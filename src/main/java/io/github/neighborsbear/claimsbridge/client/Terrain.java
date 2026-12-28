package io.github.neighborsbear.claimsbridge.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import io.github.neighborsbear.claimsbridge.ClaimsBridge;

/** The ground around the player in the colors of a vanilla map, one pixel a block. Only what the client has loaded. */
final class Terrain implements AutoCloseable {
    private static final ResourceLocation ID = ClaimsBridge.id("land_terrain");
    private static final int UNKNOWN = 0xFF202020;

    private final int chunks;
    private final DynamicTexture texture;

    Terrain(int chunks) {
        this.chunks = chunks;
        texture = new DynamicTexture(chunks * 16, chunks * 16, false);
        Minecraft.getInstance().getTextureManager().register(ID, texture);
    }

    void update(ClientLevel level, ChunkPos first, int eyeY) {
        NativeImage image = texture.getPixels();
        int size = chunks * 16;
        for (int x = 0; x < size; x++) {
            int above = Integer.MIN_VALUE;
            for (int z = -1; z < size; z++) {
                int blockX = first.getMinBlockX() + x;
                int blockZ = first.getMinBlockZ() + z;
                LevelChunk chunk = (LevelChunk) level.getChunkSource().getChunk(blockX >> 4, blockZ >> 4, ChunkStatus.FULL, false);
                if (chunk == null) {
                    above = Integer.MIN_VALUE;
                    if (z >= 0) image.setPixelRGBA(x, z, UNKNOWN);
                    continue;
                }
                BlockPos.MutableBlockPos pos = top(level, chunk, blockX, blockZ, eyeY);
                BlockState state = chunk.getBlockState(pos);
                MapColor color = state.getMapColor(level, pos);
                int y = pos.getY();
                MapColor.Brightness light;
                if (color == MapColor.WATER) {
                    int depth = 0;
                    while (depth < 10 && !chunk.getBlockState(pos.move(0, -1, 0)).getFluidState().isEmpty()) depth++;
                    light = depth < 3 ? MapColor.Brightness.HIGH : depth < 7 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOW;
                } else {
                    light = above == Integer.MIN_VALUE || y == above ? MapColor.Brightness.NORMAL : y > above ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
                }
                above = y;
                if (z >= 0) image.setPixelRGBA(x, z, color == MapColor.NONE ? UNKNOWN : color.calculateRGBColor(light));
            }
        }
        texture.upload();
    }

    private static BlockPos.MutableBlockPos top(ClientLevel level, LevelChunk chunk, int x, int z, int eyeY) {
        int bottom = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        if (level.dimensionType().hasCeiling()) {
            // Below the roof: the first floor under open space from where the player stands
            pos.setY(Math.min(eyeY + 8, level.getMaxBuildHeight() - 1));
            while (pos.getY() > bottom && !chunk.getBlockState(pos).isAir()) pos.move(0, -1, 0);
        } else {
            pos.setY(chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
        }
        while (pos.getY() > bottom && chunk.getBlockState(pos).getMapColor(level, pos) == MapColor.NONE) pos.move(0, -1, 0);
        return pos;
    }

    void draw(GuiGraphics graphics, int x, int y, int size) {
        int pixels = chunks * 16;
        graphics.blit(ID, x, y, size, size, 0, 0, pixels, pixels, pixels, pixels);
    }

    @Override
    public void close() {
        Minecraft.getInstance().getTextureManager().release(ID);
    }
}
