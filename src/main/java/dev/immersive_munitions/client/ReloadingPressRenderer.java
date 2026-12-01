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
 * The Turret Press's moving and live parts over its block model (art/reloading_press/PressArt.java). One pull of the
 * lever: the handle eases down, its short arm swings up and the two links push the ram up (the linkage is solved each
 * frame, so the ram is driven, not lifted); a short dwell at the bottom; a quicker return, the turret indexing a quarter
 * turn into its next station with a small overshoot. On the powder pull the measure's rotor handle swings. The round is
 * drawn from the game's own casing and projectile sprites, flat like the Ammunition Assembler's: the case on the shell
 * holder, the bullet resting on its mouth once the powder is in and pressed home on the seating pull.
 */
@EventBusSubscriber(modid = ImmersiveMunitions.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ReloadingPressRenderer implements BlockEntityRenderer<ReloadingPressBlockEntity> {
    private static final ResourceLocation TURRET = part("turret"), GLASS = part("glass"), POWDER = part("powder"),
            RAM = part("ram"), LEVER = part("lever"), LINK = part("link"), MEASURE_HANDLE = part("measure_handle");

    // positions in model pixels (PressArt.java), for the press facing south
    private static final float TURRET_X = 8, TURRET_Z = 6;
    private static final float PIVOT_Y = 5.5f, PIVOT_Z = 12, ARM = 2, RAM_Z = 9, RAM_PIN_Y = 5, HAND_UP = 40, HAND_DOWN = -5;
    private static final float LINK_LEN = (float) Math.hypot(PIVOT_Z - ARM * Math.cos(Math.toRadians(HAND_UP)) - RAM_Z,
            PIVOT_Y - ARM * Math.sin(Math.toRadians(HAND_UP)) - RAM_PIN_Y);
    private static final float HOLDER_TOP = 8.8f, ROUND_X = 8, ROUND_SCALE = 0.3f, REST_LIFT = 0.35f;
    private static final float SEAT_FRONT = 0.006f;   // the bullet a hair in front of the case, as the Ammunition Assembler draws it: no flicker where they overlap
    private static final float MEASURE_X = 2.5f, MEASURE_Y = 17.95f, MEASURE_Z = 6, MEASURE_UP = 70, MEASURE_DOWN = 10;
    private static final float POWDER_FLOOR = 19;
    // a pull's timing, as fractions of PULL_TICKS: down, then a dwell at the bottom, then the return
    private static final float DOWN = 0.5f, DWELL = 0.625f, RETURN = 0.9375f;

    public ReloadingPressRenderer(BlockEntityRendererProvider.Context context) {}

    private static ResourceLocation part(String name) {
        return ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, "block/reloading_press_" + name);
    }

    @SubscribeEvent
    public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        for (ResourceLocation model : List.of(TURRET, GLASS, POWDER, RAM, LEVER, LINK, MEASURE_HANDLE))
            event.register(ModelResourceLocation.standalone(model));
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

        // how far through a pull, and the stroke (0 at rest, 1 with the ram up in the die)
        float t = Mth.clamp((level.getGameTime() + partialTick - press.pullStart()) / ReloadingPressBlockEntity.PULL_TICKS, 0, 1);
        boolean pulling = t < 1;
        float back = Mth.clamp((t - DWELL) / (RETURN - DWELL), 0, 1);          // through the return
        float stroke = !pulling ? 0 : t < DOWN ? ease(t / DOWN) : t < DWELL ? 1 : (1 - back) * (1 - back);
        float turn = press.turns() - (pulling ? 1 - (t < DWELL ? 0 : overshoot(back)) : 0);
        int station = Math.floorMod(press.turns() - (pulling ? 1 : 0), ReloadingPressBlockEntity.STEPS);   // the die over the ram

        // the linkage: the handle's angle, the short arm's pin, the ram's pin on the links' far end
        float hand = Mth.lerp(stroke, HAND_UP, HAND_DOWN);
        float armZ = PIVOT_Z - ARM * Mth.cos(hand * Mth.DEG_TO_RAD), armY = PIVOT_Y - ARM * Mth.sin(hand * Mth.DEG_TO_RAD);
        float dz = RAM_Z - armZ;
        float ramPinY = armY + Mth.sqrt(Math.max(0, LINK_LEN * LINK_LEN - dz * dz));
        float rise = ramPinY - RAM_PIN_Y;

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(-0.5, 0, -0.5);

        // the lever, about its pivot (modelled level, pointing forward)
        pose.pushPose();
        pivot(pose, 8, PIVOT_Y, PIVOT_Z, Axis.XP.rotationDegrees(-hand));
        drawPart(LEVER, pose, buffers, RenderType.solid(), light, overlay);
        pose.popPose();

        // the links, from the short arm's pin to the ram's (modelled along +z from the origin)
        pose.pushPose();
        pose.translate(0, armY / 16, armZ / 16);
        pose.mulPose(Axis.XP.rotation((float) Math.atan2(-(ramPinY - armY), dz)));
        drawPart(LINK, pose, buffers, RenderType.solid(), light, overlay);
        pose.popPose();

        // the ram and the round on it
        pose.pushPose();
        pose.translate(0, rise / 16, 0);
        drawPart(RAM, pose, buffers, RenderType.solid(), light, overlay);
        drawRound(press, level, station, pulling, t, pose, buffers, light, overlay);
        pose.popPose();

        // the turret, its dies, the powder measure and its hopper
        pose.pushPose();
        pivot(pose, TURRET_X, 0, TURRET_Z, Axis.YP.rotationDegrees(turn * 90));
        drawPart(TURRET, pose, buffers, RenderType.solid(), light, overlay);
        // the measure's rotor handle swings with the stroke on the powder pull
        float measure = pulling && station == 1 ? stroke : 0;
        pose.pushPose();
        pivot(pose, MEASURE_X, MEASURE_Y, MEASURE_Z, Axis.XP.rotationDegrees(Mth.lerp(measure, MEASURE_UP, MEASURE_DOWN)));
        drawPart(MEASURE_HANDLE, pose, buffers, RenderType.solid(), light, overlay);
        pose.popPose();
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
        pose.popPose();
    }

    // the turret and hopper stand above the block and the lever's ball reaches past its front
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(ReloadingPressBlockEntity press) {
        return new net.minecraft.world.phys.AABB(press.getBlockPos()).inflate(0.3).expandTowards(0, 0.5, 0);
    }

    /**
     * The round on the shell holder, from the loaded casing and projectile: the case alone while it's sized and charged;
     * once the powder is in, the bullet resting on its mouth, going home over the seating stroke's last part. The moment
     * it's seated the pair gives way to the finished round's own sprite, which stays through the crimp until it comes off.
     */
    private static void drawRound(ReloadingPressBlockEntity press, Level level, int station, boolean pulling, float t,
                                  PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (pulling && station == ReloadingPressBlockEntity.STEPS - 1) {   // the crimp: the round just finished
            ItemStack round = press.lastRound();
            if (!round.isEmpty()) {
                BakedModel roundModel = model(round, level);
                standing(round, roundModel, frameCentre(roundModel), 0, pose, buffers, light, overlay);
            }
            return;
        }
        // mid-round, the parts the press took in; otherwise what's waiting in the slots for the next round
        boolean working = !press.workCasing().isEmpty();
        ItemStack casing = working ? press.workCasing() : press.items().getStackInSlot(ReloadingPressBlockEntity.CASING);
        if (casing.isEmpty()) return;
        ItemStack projectile = working ? press.workProjectile() : press.items().getStackInSlot(ReloadingPressBlockEntity.PROJECTILE);
        int stage = pulling ? station : press.step();
        float seated = 0;
        if (!projectile.isEmpty()) {
            if (pulling && station == 2) seated = t < DOWN ? Mth.clamp((ease(t / DOWN) - 0.6f) / 0.4f, 0, 1) : 1;
            else if (stage == 3) seated = 1;
        }
        if (seated >= 1) {   // seated: the finished round
            ItemStack round = working ? press.workRound().copyWithCount(1) : finishedRound(level, casing, projectile);
            if (!round.isEmpty()) {
                BakedModel roundModel = model(round, level);
                standing(round, roundModel, frameCentre(roundModel), 0, pose, buffers, light, overlay);
                return;
            }
        }
        BakedModel caseModel = model(casing, level);
        float y = frameCentre(caseModel);
        standing(casing, caseModel, y, 0, pose, buffers, light, overlay);
        if (projectile.isEmpty() || (stage != 2 && seated == 0)) return;   // not yet charged: no bullet
        // the bullet resting on the case mouth, lifted by part of its length, then pressed home
        BakedModel bulletModel = model(projectile, level);
        TextureAtlasSprite sprite = bulletModel.getParticleIcon(ModelData.EMPTY);
        float lift = (1 - seated) * REST_LIFT * (bottomOf(sprite) - topOf(sprite)) * ROUND_SCALE;
        standing(projectile, bulletModel, y + lift, SEAT_FRONT, pose, buffers, light, overlay);
    }

    // where to centre a sprite's frame so its lowest drawn pixel stands on the shell holder (blocks)
    private static float frameCentre(BakedModel model) {
        return HOLDER_TOP / 16 - ROUND_SCALE * (0.5f - bottomOf(model.getParticleIcon(ModelData.EMPTY)));
    }

    // the round this casing and projectile make (the Ammunition Assembler's recipe), or nothing
    private static ItemStack finishedRound(Level level, ItemStack casing, ItemStack projectile) {
        RecipeHolder<AmmoAssemblyRecipe> recipe = AmmoAssemblyRecipe.findForCasing(level, casing, projectile);
        return recipe == null ? ItemStack.EMPTY : AmmoAssemblyRecipe.output(recipe.value().ammoId, 1);
    }

    private static BakedModel model(ItemStack stack, Level level) {
        BakedModel model = FlatRoundRenderer.flatModel(stack);
        return model != null ? model : Minecraft.getInstance().getItemRenderer().getModel(stack, level, null, 0);
    }

    // a flat item standing on the shell holder, facing the front, its frame's centre at height y (blocks)
    private static void standing(ItemStack stack, BakedModel model, float y, float front, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(ROUND_X / 16, y, RAM_Z / 16 + front);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(ROUND_SCALE, ROUND_SCALE, ROUND_SCALE);
        Minecraft.getInstance().getItemRenderer().render(stack, ItemDisplayContext.FIXED, false, pose, buffers, light, overlay, model);
        pose.popPose();
    }

    private static final Map<TextureAtlasSprite, float[]> ROWS = new WeakHashMap<>();

    // where a sprite's highest and lowest drawn pixels are, as fractions of its height from the top
    private static float[] rows(TextureAtlasSprite sprite) {
        return ROWS.computeIfAbsent(sprite, s -> {
            int w = s.contents().width(), h = s.contents().height(), top = -1, bottom = -1;
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++)
                    if (!s.contents().isTransparent(0, x, y)) { if (top < 0) top = y; bottom = y; break; }
            return top < 0 ? new float[]{0, 1} : new float[]{top / (float) h, (bottom + 1) / (float) h};
        });
    }

    private static float topOf(TextureAtlasSprite sprite) {
        return rows(sprite)[0];
    }

    private static float bottomOf(TextureAtlasSprite sprite) {
        return rows(sprite)[1];
    }

    private static void pivot(PoseStack pose, float x, float y, float z, org.joml.Quaternionf rotation) {
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(rotation);
        pose.translate(-x / 16, -y / 16, -z / 16);
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    // 0 to 1, running a little past 1 before settling back: the turret's index into its next station
    private static float overshoot(float t) {
        float c = 1.4f, u = t - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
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
