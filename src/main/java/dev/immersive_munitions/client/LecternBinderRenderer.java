package dev.immersive_munitions.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.book.LecternBinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.LecternRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

/**
 * The vanilla lectern's renderer, but a lectern holding the Blueprint Binder (see book/LecternBinder) shows the open
 * binder lying on its sloped top instead of the book. Anything else on a lectern is drawn by vanilla.
 */
@EventBusSubscriber(modid = ImmersiveMunitions.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class LecternBinderRenderer implements BlockEntityRenderer<LecternBlockEntity> {
    private static final ResourceLocation OPEN = ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, "block/blueprint_book_open");
    // the lectern's top board: from z 3 to 16, its face at y 16, tilted 22.5 degrees about (8, 8, 8) (low end toward the reader)
    private static final float SLOPE = 22.5f, TOP_Y = 16.01f, TOP_CENTRE_Z = 9.5f;

    private final LecternRenderer vanilla;

    public LecternBinderRenderer(BlockEntityRendererProvider.Context context) {
        vanilla = new LecternRenderer(context);
    }

    @SubscribeEvent
    public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        event.register(ModelResourceLocation.standalone(OPEN));
    }

    // replaces the vanilla lectern renderer, which it wraps
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockEntityType.LECTERN, LecternBinderRenderer::new);
    }

    @Override
    public void render(LecternBlockEntity lectern, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = lectern.getBlockState();
        if (!state.getValue(LecternBlock.HAS_BOOK) || !LecternBinder.holdsBinder(lectern)) {
            vanilla.render(lectern, partialTicks, pose, buffers, light, overlay);
            return;
        }
        pose.pushPose();
        // the lectern's model faces north; turn it as its blockstate does (clockwise from above)
        float yRot = (state.getValue(LecternBlock.FACING).toYRot() + 180) % 360;
        rotateAbout(pose, 8, 8, 8, Axis.YP.rotationDegrees(-yRot));
        rotateAbout(pose, 8, 8, 8, Axis.XP.rotationDegrees(-SLOPE));
        pose.translate(0, TOP_Y / 16, (TOP_CENTRE_Z - 8) / 16);
        // the binder's model faces south (read from the south); the lectern's reader stands to its north
        rotateAbout(pose, 8, 0, 8, Axis.YP.rotationDegrees(180));
        draw(pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void rotateAbout(PoseStack pose, float x, float y, float z, org.joml.Quaternionf rotation) {
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(rotation);
        pose.translate(-x / 16, -y / 16, -z / 16);
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(OPEN));
        VertexConsumer out = buffers.getBuffer(RenderType.cutout());
        int[] lights = {light, light, light, light};
        Vector3f normal = new Vector3f();
        for (BakedQuad quad : model.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null)) {
            float shade = 1;
            if (quad.isShade()) {
                // the block model's face shading, for the face as it's turned on the slope
                normal.set(quad.getDirection().getStepX(), quad.getDirection().getStepY(), quad.getDirection().getStepZ());
                pose.last().normal().transform(normal);
                shade = Math.min(1, normal.x * normal.x * 0.6f + normal.z * normal.z * 0.8f
                        + normal.y * normal.y * (normal.y > 0 ? 1 : 0.5f));
            }
            out.putBulkData(pose.last(), quad, new float[]{shade, shade, shade, shade}, 1, 1, 1, 1, lights, overlay, false);
        }
    }

    @Override
    public AABB getRenderBoundingBox(LecternBlockEntity lectern) {
        return vanilla.getRenderBoundingBox(lectern).expandTowards(0, 0.25, 0);
    }
}
