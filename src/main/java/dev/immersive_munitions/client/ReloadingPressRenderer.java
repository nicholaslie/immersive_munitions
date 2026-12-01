package dev.immersive_munitions.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.crafting.AmmoAssemblyRecipe;
import dev.immersive_munitions.press.ReloadingPressBlock;
import dev.immersive_munitions.press.ReloadingPressBlockEntity;
import dev.immersive_munitions.registry.ModReloadingPress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Reloading Press's moving and live parts over its block model (art/reloading_press/PressArt.java): the lever,
 * the ram rising into the die, the turret turning a quarter on each upstroke, the gunpowder in the glass hopper, the
 * case on the shell plate (the finished round once its bullet is seated), and the two boxes' labels, each showing its
 * part lying on its side and how many are loaded.
 */
@EventBusSubscriber(modid = ImmersiveMunitions.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ReloadingPressRenderer implements BlockEntityRenderer<ReloadingPressBlockEntity> {
    private static final ResourceLocation TURRET = part("turret"), GLASS = part("glass"), POWDER = part("powder"),
            RAM = part("ram"), LEVER = part("lever");

    // positions in model pixels (PressArt.java), for the press facing south
    private static final float TURRET_X = 8, TURRET_Z = 6;
    private static final float LEVER_X = 13, LEVER_Y = 7.5f, LEVER_Z = 6, LEVER_UP = -40, LEVER_DOWN = 5;
    private static final float RAM_X = 8, RAM_Z = 9, PLATE_TOP = 9.5f, RAM_TRAVEL = 3;
    private static final float POWDER_FLOOR = 19;
    private static final float LABEL_Z = 15.72f, LABEL_Y = 3.525f, CASING_LABEL_X = 3.8f, PROJECTILE_LABEL_X = 12.2f;
    private static final float LABEL_RIGHT = 2.05f, LABEL_BOTTOM = -0.98f;      // from a label's centre, for its count
    private static final float CASING_SCALE = 0.32f, ICON_SCALE = 0.2f, PLATE_SCALE = 0.3f, TEXT_SCALE = 0.0065f;

    public ReloadingPressRenderer(BlockEntityRendererProvider.Context context) {}

    private static ResourceLocation part(String name) {
        return ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, "block/reloading_press_" + name);
    }

    @SubscribeEvent
    public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        for (ResourceLocation model : List.of(TURRET, GLASS, POWDER, RAM, LEVER)) event.register(ModelResourceLocation.standalone(model));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModReloadingPress.BLOCK_ENTITY.get(), ReloadingPressRenderer::new);
    }

    @Override
    public void render(ReloadingPressBlockEntity press, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = press.getLevel();
        if (level == null) return;
        Direction facing = press.getBlockState().getValue(ReloadingPressBlock.FACING);
        // how far through a pull: 0..0.5 the lever goes down and the ram up into the die, 0.5..1 back, the turret turning
        float t = Mth.clamp((level.getGameTime() + partialTick - press.pullStart()) / ReloadingPressBlockEntity.PULL_TICKS, 0, 1);
        boolean pulling = t < 1;
        float stroke = !pulling ? 0 : t < 0.5f ? ease(t / 0.5f) : 1 - ease((t - 0.5f) / 0.5f);
        float turn = press.turns() - (pulling ? 1 - (t < 0.5f ? 0 : ease((t - 0.5f) / 0.5f)) : 0);

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(-0.5, 0, -0.5);

        // the lever, about its pivot
        pose.pushPose();
        pivot(pose, LEVER_X, LEVER_Y, LEVER_Z, Axis.XP.rotationDegrees(Mth.lerp(stroke, LEVER_UP, LEVER_DOWN)));
        drawPart(LEVER, pose, buffers, RenderType.solid(), light, overlay);
        pose.popPose();

        // the ram and what sits on it
        float rise = stroke * RAM_TRAVEL;
        pose.pushPose();
        pose.translate(0, rise / 16, 0);
        drawPart(RAM, pose, buffers, RenderType.solid(), light, overlay);
        ItemStack onPlate = onPlate(press, level);
        if (!onPlate.isEmpty()) drawStanding(onPlate, RAM_X, PLATE_TOP, RAM_Z, PLATE_SCALE, pose, buffers, level, light, overlay);
        pose.popPose();

        // the turret, its dies, and the powder hopper riding on it
        pose.pushPose();
        pivot(pose, TURRET_X, 0, TURRET_Z, Axis.YP.rotationDegrees(turn * 90));
        drawPart(TURRET, pose, buffers, RenderType.solid(), light, overlay);
        ItemStack powder = press.items().getStackInSlot(ReloadingPressBlockEntity.GUNPOWDER);
        if (!powder.isEmpty()) {
            float fill = Math.max(0.06f, (float) powder.getCount() / powder.getMaxStackSize());
            pose.pushPose();
            pose.translate(0, POWDER_FLOOR / 16, 0);
            pose.scale(1, fill, 1);
            pose.translate(0, -POWDER_FLOOR / 16, 0);
            drawPart(POWDER, pose, buffers, RenderType.solid(), light, overlay);
            pose.popPose();
        }
        drawPart(GLASS, pose, buffers, RenderType.translucent(), light, overlay);
        pose.popPose();

        // the boxes' labels: the part lying on its side, and how many are loaded
        label(press.items().getStackInSlot(ReloadingPressBlockEntity.CASING), CASING_LABEL_X, CASING_SCALE, false, pose, buffers, level, light, overlay);
        label(press.items().getStackInSlot(ReloadingPressBlockEntity.PROJECTILE), PROJECTILE_LABEL_X, ICON_SCALE, true, pose, buffers, level, light, overlay);
        pose.popPose();
    }

    // the turret and hopper stand above the block: keep drawing them while only they are on screen
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(ReloadingPressBlockEntity press) {
        return new net.minecraft.world.phys.AABB(press.getBlockPos()).expandTowards(0, 0.5, 0);
    }

    // the case on the shell plate, or the finished round once the bullet is seated (the third step)
    private static ItemStack onPlate(ReloadingPressBlockEntity press, Level level) {
        ItemStack casing = press.items().getStackInSlot(ReloadingPressBlockEntity.CASING);
        if (casing.isEmpty()) return ItemStack.EMPTY;
        if (press.step() < 3) return casing;
        RecipeHolder<AmmoAssemblyRecipe> recipe = AmmoAssemblyRecipe.findForCasing(level, casing,
                press.items().getStackInSlot(ReloadingPressBlockEntity.PROJECTILE));
        ItemStack round = recipe == null ? ItemStack.EMPTY : AmmoAssemblyRecipe.output(recipe.value().ammoId, 1);
        return round.isEmpty() ? casing : round;
    }

    private static void label(ItemStack stack, float cx, float scale, boolean icon, PoseStack pose, MultiBufferSource buffers,
                              Level level, int light, int overlay) {
        if (stack.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(cx / 16, LABEL_Y / 16, LABEL_Z / 16);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180));            // face the front
        pose.mulPose(Axis.ZP.rotationDegrees(90));             // lying on its side, nose to the right
        pose.scale(scale, scale, scale * 0.1f);
        // projectiles show their unlabeled inventory icon (their world sprite is drawn at true scale and would be tiny)
        BakedModel model = icon ? LabeledItemModels.screenModel(stack) : null;
        if (model != null) mc.getItemRenderer().render(stack, ItemDisplayContext.FIXED, false, pose, buffers, light, overlay, model);
        else mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0);
        pose.popPose();
        // the count, small, in the label's lower right corner
        Font font = mc.font;
        String count = String.valueOf(stack.getCount());
        pose.translate(LABEL_RIGHT / 16, LABEL_BOTTOM / 16, 0.002);
        pose.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        font.drawInBatch(count, -font.width(count), -font.lineHeight, 0xff2b2118, false, pose.last().pose(), buffers,
                Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }

    // a flat item standing up and facing the front, its lowest drawn pixel at height y (model pixels)
    private static void drawStanding(ItemStack stack, float x, float y, float z, float scale, PoseStack pose, MultiBufferSource buffers,
                                     Level level, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = FlatRoundRenderer.flatModel(stack);
        if (model == null) model = mc.getItemRenderer().getModel(stack, level, null, 0);
        float bottom = bottomOf(model.getParticleIcon(ModelData.EMPTY));
        pose.pushPose();
        pose.translate(x / 16, y / 16 - scale * (0.5f - bottom), z / 16);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(scale, scale, scale);
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0);
        pose.popPose();
    }

    private static final Map<TextureAtlasSprite, Float> BOTTOMS = new WeakHashMap<>();

    // where a sprite's lowest drawn pixel is, as a fraction of its height from the top
    private static float bottomOf(TextureAtlasSprite sprite) {
        return BOTTOMS.computeIfAbsent(sprite, s -> {
            int w = s.contents().width(), h = s.contents().height();
            for (int y = h - 1; y >= 0; y--)
                for (int x = 0; x < w; x++)
                    if (!s.contents().isTransparent(0, x, y)) return (y + 1) / (float) h;
            return 1f;
        });
    }

    private static void pivot(PoseStack pose, float x, float y, float z, org.joml.Quaternionf rotation) {
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(rotation);
        pose.translate(-x / 16, -y / 16, -z / 16);
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    // a part model, each face shaded by where it faces now, as the game shades blocks
    private static void drawPart(ResourceLocation name, PoseStack pose, MultiBufferSource buffers, RenderType layer, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(name));
        VertexConsumer out = buffers.getBuffer(layer);
        int[] lights = {light, light, light, light};
        for (BakedQuad quad : model.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null)) {
            Vector3f n = quad.getDirection().step();
            pose.last().normal().transform(n);
            float shade = n.x() * n.x() * 0.6f + n.z() * n.z() * 0.8f + n.y() * n.y() * (n.y() > 0 ? 1.0f : 0.5f);
            out.putBulkData(pose.last(), quad, new float[]{shade, shade, shade, shade}, 1, 1, 1, 1, lights, overlay, false);
        }
    }
}
