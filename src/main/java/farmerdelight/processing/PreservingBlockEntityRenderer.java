package farmerdelight.processing;

import farmerdelight.core.registry.ModBlocks;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;

/** 渲染加工设备的活动部件和在架食材。 */
public final class PreservingBlockEntityRenderer implements BlockEntityRenderer<PreservingBlockEntity> {
    private static final Identifier PRESS_PLATE = Identifier.of("harvestkit", "block/oil_press_plate");
    private static final Identifier PRESS_SHAFT = Identifier.of("harvestkit", "block/oil_press_shaft");
    private static final Identifier CHURN_SHAFT = Identifier.of("harvestkit", "block/ice_churn_shaft");

    public static void registerModels() {
        ModelLoadingPlugin.register(context -> context.addModels(PRESS_PLATE, PRESS_SHAFT, CHURN_SHAFT));
    }

    public PreservingBlockEntityRenderer(BlockEntityRendererFactory.Context ignored) {
    }

    @Override
    public boolean rendersOutsideBoundingBox(PreservingBlockEntity entity) {
        return entity.getCachedState().isOf(ModBlocks.FERMENTATION_BARREL);
    }

    @Override
    public void render(PreservingBlockEntity entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertices, int light, int overlay) {
        if (rendersOutsideBoundingBox(entity)) {
            int frontLight = net.minecraft.client.render.WorldRenderer.getLightmapCoordinates(
                    entity.getWorld(), entity.tapPos());
            int turns = FermentationBarrelBlock.turns(entity.getCachedState().get(FermentationBarrelBlock.FACING));
            matrices.push();
            matrices.translate(.5, 0, .5);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90 * turns));
            matrices.translate(-.5, 0, -.5);
            new BarrelRenderer(matrices, vertices, frontLight, overlay).draw(entity, tickDelta);
            matrices.pop();
            return;
        }
        BlockState state = entity.getCachedState();
        if (state.isOf(ModBlocks.OIL_PRESS) || state.isOf(ModBlocks.ICE_CHURN)) {
            if (state.get(PreservingBlock.STAGE) == 1) {
                float cycle = (Math.floorMod(entity.getWorld().getTime() - entity.motionStart(), 20) + tickDelta) / 20;
                renderMachine(state, cycle, matrices, vertices, light, overlay);
            }
            return;
        }
        if (!state.isOf(ModBlocks.DRYING_RACK)) return;
        int count = entity.getCachedState().get(DryingRackBlock.LAYERS) * DryingRackBlock.PER_LAYER;
        for (int slot = 0; slot < count; slot++) {
            ItemStack stack = entity.displayStack(slot);
            if (stack.isEmpty()) continue;

            matrices.push();
            float x = (slot & 1) == 0 ? 4.85F : 11.15F;
            float z = (slot & 2) == 0 ? 4.85F : 11.15F;
            float y = 7.49F + (slot / DryingRackBlock.PER_LAYER) * 8;
            matrices.translate(x / 16, y / 16, z / 16);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90));
            matrices.scale(0.37F, 0.37F, 0.37F);
            MinecraftClient.getInstance().getItemRenderer().renderItem(
                    stack, ModelTransformationMode.NONE, light, overlay, matrices, vertices,
                    entity.getWorld(), (int) entity.getPos().asLong() + slot);
            matrices.pop();
        }
    }

    // 压盘随螺杆沉入木槽，横柄每半圈回到对称位置。
    private static void renderMachine(BlockState state, float cycle, MatrixStack matrices,
                                      VertexConsumerProvider vertices, int light, int overlay) {
        boolean press = state.isOf(ModBlocks.OIL_PRESS);
        matrices.push();
        if (press) {
            float stroke = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * cycle));
            matrices.translate(0, -1.35F * stroke / 16, 0);
            drawPart(PRESS_PLATE, state, matrices, vertices, light, overlay);
        }
        matrices.translate(0.5F, 0, 0.5F);
        float angle = press ? 180 * cycle * cycle * (3 - 2 * cycle) : 360 * cycle;
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angle));
        matrices.translate(-0.5F, 0, -0.5F);
        drawPart(press ? PRESS_SHAFT : CHURN_SHAFT, state, matrices, vertices, light, overlay);
        matrices.pop();
    }

    private static void drawPart(Identifier id, BlockState state, MatrixStack matrices,
                                 VertexConsumerProvider vertices, int light, int overlay) {
        MinecraftClient client = MinecraftClient.getInstance();
        var model = client.getBakedModelManager().getModel(id);
        client.getBlockRenderManager().getModelRenderer().render(matrices.peek(),
                vertices.getBuffer(RenderLayer.getSolid()), state, model, 1, 1, 1, light, overlay);
    }
}
