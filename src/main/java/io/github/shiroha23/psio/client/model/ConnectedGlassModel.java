package io.github.shiroha23.psio.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import io.github.shiroha23.psio.Psio;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Function;

/**
 * Minimal "compact" connected-textures model for translucent blocks such as Psi Glass.
 * <p>
 * Every face is split into four quadrants. Each quadrant picks one of five texture variants depending on whether
 * the block continues past its horizontal edge, its vertical edge and its corner:
 * <ul>
 *     <li>0: full border (not connected)</li>
 *     <li>1: no border (connected on both edges and the diagonal)</li>
 *     <li>2: top/bottom border only (connected left/right)</li>
 *     <li>3: left/right border only (connected up/down)</li>
 *     <li>4: corner pixel only (connected on both edges but not the diagonal)</li>
 * </ul>
 * JSON: {@code {"loader": "psio:connected", "textures": {"0": ..., "1": ..., "2": ..., "3": ..., "4": ...}}}
 */
public final class ConnectedGlassModel implements IUnbakedGeometry<ConnectedGlassModel> {

    public static final ResourceLocation LOADER_ID = Psio.id("connected");
    public static final IGeometryLoader<ConnectedGlassModel> LOADER = new Loader();

    private static final int VARIANTS = 5;
    private static final ModelProperty<byte[]> CONNECTIONS = new ModelProperty<>();

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
                           ModelState modelState, ItemOverrides overrides) {
        TextureAtlasSprite[] sprites = new TextureAtlasSprite[VARIANTS];
        for (int i = 0; i < VARIANTS; i++) {
            sprites[i] = spriteGetter.apply(context.getMaterial(String.valueOf(i)));
        }
        return new Baked(sprites, context.getTransforms(), overrides, context.useAmbientOcclusion());
    }

    private static final class Loader implements IGeometryLoader<ConnectedGlassModel> {
        @Override
        public ConnectedGlassModel read(JsonObject json, JsonDeserializationContext ctx) throws JsonParseException {
            return new ConnectedGlassModel();
        }
    }

    // ----------------------------------------------------------------------------------------------------------

    /** Texture-space axes of each face, matching vanilla's default UV mapping ({@code BlockElement#uvsByFace}). */
    private static Direction uAxis(Direction face) {
        return switch (face) {
            case DOWN, UP, SOUTH -> Direction.EAST;
            case NORTH -> Direction.WEST;
            case WEST -> Direction.SOUTH;
            case EAST -> Direction.NORTH;
        };
    }

    private static Direction vAxis(Direction face) {
        return switch (face) {
            case DOWN -> Direction.NORTH;
            case UP -> Direction.SOUTH;
            default -> Direction.DOWN;
        };
    }

    static final class Baked implements IDynamicBakedModel {

        private static final FaceBakery BAKERY = new FaceBakery();

        private final TextureAtlasSprite[] sprites;
        private final ItemTransforms transforms;
        private final ItemOverrides overrides;
        private final boolean ambientOcclusion;
        /** [face][quadrant][variant] */
        private final BakedQuad[][][] quads = new BakedQuad[6][4][VARIANTS];

        Baked(TextureAtlasSprite[] sprites, ItemTransforms transforms, ItemOverrides overrides, boolean ambientOcclusion) {
            this.sprites = sprites;
            this.transforms = transforms;
            this.overrides = overrides;
            this.ambientOcclusion = ambientOcclusion;
            for (Direction face : Direction.values()) {
                for (int q = 0; q < 4; q++) {
                    for (int v = 0; v < VARIANTS; v++) {
                        quads[face.get3DDataValue()][q][v] = bakeQuadrant(face, q, sprites[v]);
                    }
                }
            }
        }

        /**
         * Quadrant index: bit 0 = right half of the texture (u >= 8), bit 1 = bottom half (v >= 8).
         */
        private static BakedQuad bakeQuadrant(Direction face, int quadrant, TextureAtlasSprite sprite) {
            float u0 = (quadrant & 1) == 0 ? 0F : 8F;
            float v0 = (quadrant & 2) == 0 ? 0F : 8F;
            // find the element box whose default UVs on this face are exactly [u0, v0, u0+8, v0+8]
            Vector3f from = new Vector3f(0F, 0F, 0F);
            Vector3f to = new Vector3f(16F, 16F, 16F);
            restrict(from, to, uAxis(face), u0);
            restrict(from, to, vAxis(face), v0);
            BlockFaceUV uv = new BlockFaceUV(new float[]{u0, v0, u0 + 8F, v0 + 8F}, 0);
            BlockElementFace elementFace = new BlockElementFace(face, -1, "", uv);
            return BAKERY.bakeQuad(from, to, elementFace, sprite, face, BlockModelRotation.X0_Y0, null, true);
        }

        /** Limits the box along {@code axisDir} to the half that maps to texture coordinate range [t, t+8]. */
        private static void restrict(Vector3f from, Vector3f to, Direction axisDir, float t) {
            // texture coord grows along axisDir; positive axis directions map coordinate t to world t,
            // negative ones map it to 16 - t
            boolean positive = axisDir.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            float lo = positive ? t : 16F - (t + 8F);
            switch (axisDir.getAxis()) {
                case X -> {
                    from.x = lo;
                    to.x = lo + 8F;
                }
                case Y -> {
                    from.y = lo;
                    to.y = lo + 8F;
                }
                case Z -> {
                    from.z = lo;
                    to.z = lo + 8F;
                }
            }
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
            byte[] variants = new byte[24];
            for (Direction face : Direction.values()) {
                Direction u = uAxis(face);
                Direction v = vAxis(face);
                for (int q = 0; q < 4; q++) {
                    Direction horizontal = (q & 1) == 0 ? u.getOpposite() : u;
                    Direction vertical = (q & 2) == 0 ? v.getOpposite() : v;
                    boolean h = connects(level, pos, state, face, horizontal);
                    boolean vv = connects(level, pos, state, face, vertical);
                    int variant;
                    if (h && vv) {
                        BlockPos diagonal = pos.relative(horizontal).relative(vertical);
                        variant = connectsAt(level, diagonal, state, face) ? 1 : 4;
                    } else if (h) {
                        variant = 2;
                    } else if (vv) {
                        variant = 3;
                    } else {
                        variant = 0;
                    }
                    variants[face.get3DDataValue() * 4 + q] = (byte) variant;
                }
            }
            return modelData.derive().with(CONNECTIONS, variants).build();
        }

        private static boolean connects(BlockAndTintGetter level, BlockPos pos, BlockState state, Direction face, Direction dir) {
            return connectsAt(level, pos.relative(dir), state, face);
        }

        /** The block at {@code other} continues this face if it is the same block and its own face is not covered. */
        private static boolean connectsAt(BlockAndTintGetter level, BlockPos other, BlockState state, Direction face) {
            return level.getBlockState(other).is(state.getBlock())
                    && !level.getBlockState(other.relative(face)).is(state.getBlock());
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                        ModelData data, @Nullable RenderType renderType) {
            if (side == null) {
                return List.of();
            }
            byte[] variants = data.get(CONNECTIONS);
            BakedQuad[][] faceQuads = quads[side.get3DDataValue()];
            BakedQuad[] out = new BakedQuad[4];
            for (int q = 0; q < 4; q++) {
                int variant = variants == null ? 0 : variants[side.get3DDataValue() * 4 + q];
                out[q] = faceQuads[q][variant];
            }
            return List.of(out);
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
            return ChunkRenderTypeSet.of(RenderType.translucent());
        }

        @Override
        public List<RenderType> getRenderTypes(ItemStack itemStack, boolean fabulous) {
            return List.of(fabulous ? Sheets.translucentItemSheet() : Sheets.translucentCullBlockSheet());
        }

        @Override
        public boolean useAmbientOcclusion() {
            return ambientOcclusion;
        }

        @Override
        public boolean isGui3d() {
            return true;
        }

        @Override
        public boolean usesBlockLight() {
            return true;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return sprites[0];
        }

        @Override
        public ItemTransforms getTransforms() {
            return transforms;
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }
}
