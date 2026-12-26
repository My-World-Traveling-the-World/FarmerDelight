package farmerdelight.processing;

import java.util.EnumSet;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;

/** 以龙头中心为原点，沿用桶模型的 1/16 格单位。 */
final class BarrelRenderer {
    private static final ModelPart.Cuboid CUBE = new ModelPart.Cuboid(0, 0, 0, 0, 0, 16, 16, 16,
            0, 0, 0, false, 64, 32, EnumSet.allOf(Direction.class));

    private final MatrixStack matrices;
    private final VertexConsumer vertices;
    private final int light;
    private final int overlay;

    BarrelRenderer(MatrixStack matrices, VertexConsumerProvider buffers, int light, int overlay) {
        this.matrices = matrices;
        this.light = light;
        this.overlay = overlay;
        var sprite = MinecraftClient.getInstance().getBlockRenderManager()
                .getModel(Blocks.WHITE_CONCRETE.getDefaultState()).getParticleSprite();
        vertices = sprite.getTextureSpecificVertexConsumer(
                buffers.getBuffer(RenderLayer.getEntityTranslucent(sprite.getAtlasId())));
    }

    private void box(float x, float y, float z, float width, float height, float depth, int color) {
        if (height <= 0) return;
        matrices.push();
        matrices.translate(x - width / 2, y, z - depth / 2);
        matrices.scale(width, height, depth);
        CUBE.renderCuboid(matrices.peek(), vertices, light, overlay, color);
        matrices.pop();
    }

    void draw(PreservingBlockEntity barrel, float delta) {
        matrices.push();
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
        matrices.translate(8, 0, -16 + 1.75f);
        gauge(barrel.wine().getCount());
        fittings();
        tray();
        if (!barrel.bottle().isEmpty()) {
            boolean full = !barrel.bottle().isOf(Items.GLASS_BOTTLE);
            float elapsed = barrel.pourEnd() == 0 ? 0 : PreservingBlockEntity.POUR_TICKS
                    - (barrel.pourEnd() - barrel.getWorld().getTime()) + delta;
            float fill = full ? 1 : MathHelper.clamp((elapsed - 4) / (PreservingBlockEntity.POUR_TICKS - 5), 0, 1);
            if (fill > 0) liquid(fill);
            if (elapsed > 0 && elapsed < PreservingBlockEntity.POUR_TICKS) pour(elapsed, fill);
            glass();
            if (full) seal();
        }
        matrices.pop();
    }

    private static final int BRASS = 0xffdc9940;
    private static final int GOLD = 0xffffd77c;
    private static final int OAK = 0xff693a24;

    private void fittings() {
        // 龙头的黄铜束环、阀柄包角和铆钉。
        box(0, 12.1f, 0, 4.28f, .54f, 2.8f, BRASS);
        box(0, 12.64f, 0, 4.28f, .16f, 2.8f, GOLD);
        box(0, 16.15f, 0, 4.25f, .58f, 2.75f, BRASS);
        box(0, 20.75f, .25f, 2.65f, 2.5f, 2.28f, BRASS);
        box(0, 21.45f, -.96f, 1.12f, 1.12f, .22f, OAK);
        for (int side = -1; side <= 1; side += 2) {
            box(side * 3.95f, 20.85f, .25f, .65f, 2.3f, 2.3f, BRASS);
            box(side * 3.98f, 12.9f, 3.12f, .84f, .84f, .35f, GOLD);
            box(side * 3.98f, 19.26f, 3.12f, .84f, .84f, .35f, GOLD);
        }
    }

    private void tray() {
        box(0, 0, 1.55f, 10, .65f, 6.5f, OAK);
        box(0, .65f, 1.55f, 9.5f, .16f, 6.35f, BRASS);
        for (int i = -2; i <= 2; i++) {
            box(i * 1.78f, .81f, 1.55f, 1.7f, .19f, 6.25f, i % 2 == 0 ? 0xff995630 : 0xffaf6d3b);
        }
        for (int side = -1; side <= 1; side += 2) {
            box(side * 4.5f, .08f, 1.55f, .68f, 1.08f, 6.58f, BRASS);
            box(side * 4.5f, .38f, -1.78f, .36f, .36f, .13f, GOLD);
            box(side * 4.5f, 1, 4.05f, 1, 4.6f, 1.3f, OAK);
            box(side * 4.5f, 4.25f, 3.32f, .6f, .6f, .26f, BRASS);
        }
    }

    static final int AMBER = 0xffe77b20;
    private static final int HONEY = 0xffffb339;
    private static final int GLEAM = 0xffffe08a;
    private static final float MOUTH = 9.15f;
    private static final float SPOUT = 11.5f;

    // 铭牌的两行刻度从下往上点亮。每格只提交一个朝北的面。
    private void gauge(int amount) {
        var entry = matrices.peek();
        for (int i = 0; i < PreservingBlockEntity.CAPACITY; i++) {
            float left = -4.9f + (i % 6) * 1.68f;
            float bottom = 30.25f + (i / 6) * 2;
            int color = i < amount ? HONEY : 0xff77604b;
            for (int corner = 0; corner < 4; corner++) {
                int u = corner / 2;
                int v = corner == 1 || corner == 2 ? 1 : 0;
                vertices.vertex(entry, left + u * 1.36f, bottom + v * 1.5f, 1.68f);
                vertices.color(v == 1 && i < amount ? GLEAM : color);
                vertices.texture(u, v);
                vertices.overlay(overlay).light(light).normal(entry, 0, 0, -1);
            }
        }
    }

    // 与物品栏图标共用短颈、阶梯肩、厚底和左上玻璃反光。所有酒只用这一套几何。
    private void glass() {
        box(0, 1, 0, 4.48f, .56f, 2.8f, 0xcf5d8bac);
        box(0, 1.56f, 0, 5.6f, .56f, 3.48f, 0x9688bdd4);
        box(0, 2.12f, 0, 5.6f, 3.36f, 3.48f, 0x3896cfe7);
        box(0, 5.48f, 0, 4.48f, .56f, 2.88f, 0x8388bdd4);
        box(0, 6.04f, 0, 3.36f, .56f, 2.24f, 0x93c0e7f3);
        box(0, 6.6f, 0, 2.24f, 1.6f, 1.68f, 0x7396cee4);
        box(0, 8.2f, 0, 3.36f, .42f, 2.24f, 0xb15d8bac);
        box(0, 8.62f, 0, 3.36f, .53f, 2.24f, 0xc1c0e7f3);
        box(-.84f, 8.62f, -1.13f, 1.12f, .53f, .04f, 0xfff2fcff);
        box(-.84f, 7.14f, -.85f, .56f, 1.06f, .04f, 0xc1f2fcff);
        box(-1.96f, 5.48f, -1.46f, .56f, .56f, .04f, 0xffc0e7f3);
        box(-1.96f, 4.36f, -1.76f, .56f, 1.12f, .04f, 0xfff2fcff);
        box(-1.96f, 3.24f, -1.76f, .56f, .56f, .04f, 0xd5c0e7f3);
        box(2.52f, 1.56f, -1.76f, .56f, 2.8f, .04f, 0xb75d8bac);
    }

    private void seal() {
        box(0, MOUTH, 0, 2.24f, .96f, 1.68f, 0xffb36a39);
        box(-.56f, 9.55f, -.85f, 1.12f, .56f, .04f, 0xffe6aa63);
        box(0, 2.68f, -1.77f, 2.24f, 1.68f, .06f, 0xfffff2cd);
        box(.28f, 3.24f, -1.81f, .56f, .56f, .04f, AMBER);
        box(0, 2.68f, -1.81f, 2.24f, .56f, .04f, 0xffe5b777);
    }

    private void liquid(float fill) {
        float height = fill * 3.78f;
        box(0, 1.56f, 0, 5.04f, height, 3.12f, AMBER);
        box(0, 1.56f + height, 0, 5.04f, .12f, 3.12f, GLEAM);
    }

    private void pour(float t, float fill) {
        float drop = SPOUT - MOUTH + .16f;
        float low = SPOUT - drop * Math.min(1, t * t / 16);
        float tail = Math.max(0, t - (PreservingBlockEntity.POUR_TICKS - 4));
        float high = SPOUT - drop * tail * tail / 16;
        float width = .64f + .06f * MathHelper.sin(t * .8f);
        box(0, low, 0, width, high - low, width, AMBER);
        // 透过瓶颈可见细流落到当前液面，最后一点酒流随关阀收细。
        if (t > 4) {
            float surface = 1.68f + fill * 3.78f;
            float innerWidth = width * .68f * (1 - tail / 4);
            float bottom = Math.max(surface, MOUTH - (t - 4) * 2.2f);
            box(0, bottom, 0, innerWidth, MOUTH - bottom, innerWidth, AMBER);
        }
        for (int i = 0; i < 3; i++) {
            float phase = (t / 8 + i / 3f) % 1;
            float y = SPOUT - phase * phase * drop;
            if (y > low && y < high) {
                box(-.1f, y, -width / 2, .13f, Math.min(.42f, high - y), .03f, GLEAM);
            }
            if (t > 4 && tail == 0) {
                float x = (.3f + phase * .68f) * (i == 1 ? -1 : 1);
                box(x, MOUTH + 2.3f * phase * (1 - phase), i * .37f - .37f, .18f, .21f, .18f, GLEAM);
            }
        }
    }
}
