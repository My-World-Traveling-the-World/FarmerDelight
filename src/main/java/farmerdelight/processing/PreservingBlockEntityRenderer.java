package farmerdelight.processing;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;

/** 在风干架上直接渲染原料或成品，避免加工过程中只有空模型。 */
public final class PreservingBlockEntityRenderer implements BlockEntityRenderer<PreservingBlockEntity> {
    public PreservingBlockEntityRenderer(BlockEntityRendererFactory.Context ignored) {
    }

    @Override
    public void render(PreservingBlockEntity entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertices, int light, int overlay) {
        if (!entity.getCachedState().isOf(farmerdelight.core.registry.ModBlocks.DRYING_RACK)) return;
        ItemStack stack = entity.displayStack();
        if (stack.isEmpty()) return;

        matrices.push();
        matrices.translate(0.5F, 0.4375F, 0.5F);
        matrices.scale(0.63F, 0.63F, 0.63F);
        MinecraftClient.getInstance().getItemRenderer().renderItem(
                stack, ModelTransformationMode.NONE, light, overlay, matrices, vertices,
                entity.getWorld(), (int) entity.getPos().asLong());
        matrices.pop();
    }
}
