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
    /** 随螺杆升降的榨油压盘模型。 */
    private static final Identifier PRESS_PLATE = Identifier.of("harvestkit", "block/oil_press_plate");
    /** 榨油机螺杆和横柄模型。 */
    private static final Identifier PRESS_SHAFT = Identifier.of("harvestkit", "block/oil_press_shaft");
    /** 铜斗上方随磨盘转动的偏心摇柄。 */
    private static final Identifier GRINDER_CRANK = Identifier.of("harvestkit", "block/coffee_grinder_crank");
    /** 手摇冰桶转轴模型。 */
    private static final Identifier CHURN_SHAFT = Identifier.of("harvestkit", "block/ice_churn_shaft");

    /**
     * 让模型加载器额外烘焙独立运动的压盘和转轴。
     */
    public static void registerModels() {
        ModelLoadingPlugin.register(context -> context.addModels(PRESS_PLATE, PRESS_SHAFT, CHURN_SHAFT, GRINDER_CRANK));
    }

    /**
     * 创建由客户端工厂管理的设备渲染器。
     *
     * @param ignored 渲染器工厂传入的上下文，不能为 null
     */
    public PreservingBlockEntityRenderer(BlockEntityRendererFactory.Context ignored) {
    }

    /**
     * 避免主格离开视野时裁掉仍可见的龙头。
     *
     * @param entity 当前渲染的设备实体，不能为 null
     * @return 设备是否需要跨格渲染
     */
    @Override
    public boolean rendersOutsideBoundingBox(PreservingBlockEntity entity) {
        return entity.getCachedState().isOf(ModBlocks.FERMENTATION_BARREL);
    }

    /**
     * 根据同步状态绘制桶前组件、运转中的机械或网面食材。
     *
     * @param entity 当前渲染的设备实体，不能为 null
     * @param tickDelta 当前游戏刻内的插值比例，范围为 0 到 1
     * @param matrices 当前模型变换栈，不能为 null
     * @param vertices 本帧的顶点缓冲提供者，不能为 null
     * @param light 打包后的光照坐标
     * @param overlay 打包后的叠加纹理坐标
     */
    @Override
    public void render(PreservingBlockEntity entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertices, int light, int overlay) {
        if (rendersOutsideBoundingBox(entity)) {
            // 龙头在主格外，使用前方格光照避免桶体遮光使酒瓶变黑。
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
        if (state.isOf(ModBlocks.OIL_PRESS) || state.isOf(ModBlocks.ICE_CHURN) || state.isOf(ModBlocks.COFFEE_GRINDER)) {
            if (state.get(PreservingBlock.STAGE) == 1) {
                // 每 20 游戏刻循环一次，在相邻刻之间插值以保持机械运动平滑。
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
            // 低两位对应点击象限，每层相隔 8 个模型单位，食材略贴入网面。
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

    /**
     * 让榨油机压盘与螺杆联动，冰桶和磨豆机仅旋转摇柄。
     *
     * @param state 运转中的设备状态，不能为 null
     * @param cycle 当前周期内的进度，范围为 0 到 1
     * @param matrices 当前模型变换栈，不能为 null
     * @param vertices 本帧顶点缓冲提供者，不能为 null
     * @param light 打包后的光照坐标
     * @param overlay 打包后的叠加纹理坐标
     */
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
        // 压柄转半圈后外形对称，用平滑插值减小换向突变，冰桶和磨豆机则匀速转一整圈。
        float angle = press ? 180 * cycle * cycle * (3 - 2 * cycle) : 360 * cycle;
        // 将摇柄起点与静态模型对齐，避免开始研磨时跳到另一侧。
        if (state.isOf(ModBlocks.COFFEE_GRINDER)) {
            angle -= 90 * FermentationBarrelBlock.turns(state.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING));
        }
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angle));
        matrices.translate(-0.5F, 0, -0.5F);
        // 非压榨设备绕同一垂直轴心旋转，分别使用自己的摇柄。
        Identifier shaft = press ? PRESS_SHAFT : CHURN_SHAFT;
        if (state.isOf(ModBlocks.COFFEE_GRINDER)) shaft = GRINDER_CRANK;
        drawPart(shaft, state, matrices, vertices, light, overlay);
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
