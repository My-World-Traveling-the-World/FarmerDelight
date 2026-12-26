package farmerdelight.processing;

import farmerdelight.core.registry.ModIdentifier;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** 以龙头中心为原点，沿用桶模型的 1/16 格单位。 */
final class BarrelRenderer {
    private static final Identifier TEXTURE = ModIdentifier.of("textures/entity/cask_bottle.png");

    // 32×32 图集，坐标按原始像素计。纯色面取右下角的白像素。
    private record Tile(int u, int v, int width, int height, int color) {
        Tile(int u, int v, int width, int height) { this(u, v, width, height, 0xffffffff); }
        Tile(int color) { this(31, 31, 1, 1, color); }
    }

    private static final Tile BOARD = new Tile(0, 0, 16, 10);
    private static final Tile EDGE = new Tile(0, 10, 16, 2);
    private static final Tile POST = new Tile(16, 0, 2, 8);
    private static final Tile RAIL = new Tile(18, 0, 1, 10);
    private static final Tile FRONT = new Tile(0, 12, 10, 6);
    private static final Tile SIDE = new Tile(10, 12, 6, 6);
    private static final Tile FOOT = new Tile(0, 18, 8, 1);
    private static final Tile BASE = new Tile(0, 19, 10, 1);
    private static final Tile SHOULDER = new Tile(0, 20, 8, 1);
    private static final Tile COLLAR = new Tile(0, 21, 6, 1);
    private static final Tile NECK = new Tile(0, 22, 4, 3);
    private static final Tile LIP = new Tile(0, 25, 6, 2);
    private static final Tile CORK = new Tile(0, 27, 4, 2);
    private static final Tile LABEL = new Tile(0, 29, 4, 3);
    private static final Tile WINE = new Tile(16, 12, 8, 7);

    private final MatrixStack matrices;
    private final VertexConsumerProvider buffers;
    private VertexConsumer vertices;
    private final int light;
    private final int overlay;

    BarrelRenderer(MatrixStack matrices, VertexConsumerProvider buffers, int light, int overlay) {
        this.matrices = matrices;
        this.light = light;
        this.overlay = overlay;
        this.buffers = buffers;
        vertices = buffers.getBuffer(RenderLayer.getEntitySolid(TEXTURE));
    }

    private void box(float x, float y, float z, float width, float height, float depth, Tile tile) {
        if (height <= 0) return;
        float left = x - width / 2, right = x + width / 2;
        float front = z - depth / 2, back = z + depth / 2;
        walls(left, right, front, back, y, y + height, tile, tile);
        panel(left, right, front, back, y + height, tile);
        panel(left, right, back, front, y, tile);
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
            bottle(full, elapsed);
        }
        matrices.pop();
    }

    private void bottle(boolean full, float elapsed) {
        float fill = full ? 1 : MathHelper.clamp((elapsed - 4) / (PreservingBlockEntity.POUR_TICKS - 5), 0, 1);
        if (fill > 0) liquid(fill);
        if (elapsed > 0 && elapsed < PreservingBlockEntity.POUR_TICKS) pour(elapsed, fill);
        if (full) seal();
        // 不透明物件先写入深度，最后只混合朝向相机的玻璃外壳。
        vertices = buffers.getBuffer(RenderLayer.getEntityTranslucentCull(TEXTURE));
        glass();
    }

    private static final Tile BRASS = new Tile(0xffdc9940);
    private static final Tile GOLD = new Tile(0xffffd77c);
    private static final Tile OAK = new Tile(0xff693a24);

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

    private void vertex(float x, float y, float z, Tile tile, int u, int v, float nx, float ny, float nz) {
        var entry = matrices.peek();
        vertices.vertex(entry, x, y, z).color(tile.color)
                .texture((tile.u + u * tile.width) / 32f, (tile.v + v * tile.height) / 32f)
                .overlay(overlay).light(light).normal(entry, nx, ny, nz);
    }

    private void wall(float x0, float z0, float x1, float z1, float bottom, float top, Tile tile) {
        float nx = Math.signum(z1 - z0);
        float nz = Math.signum(x0 - x1);
        vertex(x0, bottom, z0, tile, 1, 1, nx, 0, nz);
        vertex(x0, top, z0, tile, 1, 0, nx, 0, nz);
        vertex(x1, top, z1, tile, 0, 0, nx, 0, nz);
        vertex(x1, bottom, z1, tile, 0, 1, nx, 0, nz);
    }

    private void panel(float left, float right, float front, float back, float y, Tile tile) {
        float ny = Math.signum(back - front);
        vertex(left, y, front, tile, 1, 1, 0, ny, 0);
        vertex(left, y, back, tile, 1, 0, 0, ny, 0);
        vertex(right, y, back, tile, 0, 0, 0, ny, 0);
        vertex(right, y, front, tile, 0, 1, 0, ny, 0);
    }

    private void walls(float left, float right, float front, float back, float bottom, float top,
                       Tile face, Tile side) {
        wall(left, front, right, front, bottom, top, face);
        wall(right, front, right, back, bottom, top, side);
        wall(right, back, left, back, bottom, top, face);
        wall(left, back, left, front, bottom, top, side);
    }

    private void tray() {
        // 板缝和木纹都在一张低分辨率贴图上，顶面与瓶底对齐。
        walls(-5, 5, -2.25f, 4, 0, 1, EDGE, OAK);
        panel(-5, 5, -2.25f, 4, 1, BOARD);
        panel(-5, 5, 4, -2.25f, 0, OAK);
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 4.5f;
            walls(x - .5f, x + .5f, 3, 4, 1, 5.5f, POST, POST);
            panel(x - .5f, x + .5f, 3, 4, 5.5f, BRASS);
            box(x, 4, 2.93f, .56f, .56f, .25f, BRASS);
            panel(x - .31f, x + .31f, -2.5f, 3, 1.25f, RAIL);
            walls(x - .31f, x + .31f, -2.5f, 3, 0, 1.25f, BRASS, BRASS);
            box(x, .38f, -2.56f, .4f, .4f, .18f, GOLD);
        }
    }

    static final int AMBER = 0xffe77b20;
    private static final Tile HONEY = new Tile(0xffffb339);
    private static final Tile GLEAM = new Tile(0xffffe08a);
    private static final float MOUTH = 9.15f;
    private static final float SPOUT = 11.5f;

    private static final Tile UNLIT = new Tile(0xff77604b);
    private static final Tile GLASS = new Tile(0xab88bdd4);
    private static final Tile DARK_GLASS = new Tile(0xcd547c9c);
    private static final Tile LIGHT_GLASS = new Tile(0xe1c0e7f3);
    private static final Tile STOPPER = new Tile(0xffa45d32);
    private static final Tile STREAM = new Tile(AMBER);

    private void gauge(int amount) {
        for (int i = 0; i < PreservingBlockEntity.CAPACITY; i++) {
            float left = -4.9f + (i % 6) * 1.68f;
            float bottom = 30.25f + (i / 6) * 2;
            wall(left, 1.68f, left + 1.36f, 1.68f, bottom, bottom + 1.5f, i < amount ? HONEY : UNLIT);
        }
    }

    // 只绘制台阶露出的矩形环，避免相邻玻璃层共面。
    private void rim(float y, float x, float z, float innerX, float innerZ, Tile tile, boolean up) {
        float outer = up ? z : -z;
        float inner = up ? innerZ : -innerZ;
        panel(-x, x, -outer, -inner, y, tile);
        panel(-x, x, inner, outer, y, tile);
        panel(-x, -innerX, -inner, inner, y, tile);
        panel(innerX, x, -inner, inner, y, tile);
    }

    private void glass() {
        panel(-2.24f, 2.24f, -1.4f, 1.4f, 1.42f, GLASS);
        walls(-2.24f, 2.24f, -1.4f, 1.4f, 1, 1.56f, FOOT, DARK_GLASS);
        rim(1.56f, 2.8f, 1.74f, 2.24f, 1.4f, DARK_GLASS, false);
        walls(-2.8f, 2.8f, -1.74f, 1.74f, 1.56f, 2.12f, BASE, GLASS);
        walls(-2.8f, 2.8f, -1.74f, 1.74f, 2.12f, 5.48f, FRONT, SIDE);
        rim(5.48f, 2.8f, 1.74f, 2.24f, 1.44f, GLASS, true);
        walls(-2.24f, 2.24f, -1.44f, 1.44f, 5.48f, 6.04f, SHOULDER, GLASS);
        rim(6.04f, 2.24f, 1.44f, 1.68f, 1.12f, LIGHT_GLASS, true);
        walls(-1.68f, 1.68f, -1.12f, 1.12f, 6.04f, 6.6f, COLLAR, GLASS);
        rim(6.6f, 1.68f, 1.12f, 1.12f, .84f, LIGHT_GLASS, true);
        walls(-1.12f, 1.12f, -.84f, .84f, 6.6f, 8.2f, NECK, GLASS);
        rim(8.2f, 1.68f, 1.12f, 1.12f, .84f, DARK_GLASS, false);
        walls(-1.68f, 1.68f, -1.12f, 1.12f, 8.2f, MOUTH, LIP, GLASS);
        rim(MOUTH, 1.68f, 1.12f, 1.12f, .84f, LIGHT_GLASS, true);
    }

    private void seal() {
        walls(-1.12f, 1.12f, -.84f, .84f, MOUTH, MOUTH + 1.12f, CORK, STOPPER);
        panel(-1.12f, 1.12f, -.84f, .84f, MOUTH + 1.12f, STOPPER);
        wall(-1.12f, -1.8f, 1.12f, -1.8f, 2.68f, 4.36f, LABEL);
    }

    private static float surfaceHeight(float fill) {
        return 1.68f + fill * 3.7f;
    }

    private void liquid(float fill) {
        float surface = surfaceHeight(fill);
        walls(-2.24f, 2.24f, -1.4f, 1.4f, 1.62f, surface, WINE, WINE);
        panel(-2.24f, 2.24f, -1.4f, 1.4f, surface, GLEAM);
        panel(-2.24f, 2.24f, 1.4f, -1.4f, 1.62f, STREAM);
    }

    private void pour(float t, float fill) {
        float drop = SPOUT - MOUTH;
        float low = SPOUT - drop * Math.min(1, t * t / 16);
        float tail = Math.max(0, t - (PreservingBlockEntity.POUR_TICKS - 4));
        float high = SPOUT - drop * tail * tail / 16;
        float width = .64f + .06f * MathHelper.sin(t * .8f);
        box(0, low, 0, width, high - low, width, STREAM);
        // 透过瓶颈可见细流落到当前液面，最后一点酒流随关阀收细。
        if (t > 4) {
            float surface = surfaceHeight(fill);
            float innerWidth = width * .68f * (1 - tail / 4);
            float bottom = Math.max(surface, MOUTH - (t - 4) * 2.2f);
            box(0, bottom, 0, innerWidth, MOUTH - bottom, innerWidth, STREAM);
        }
        for (int i = 0; i < 3; i++) {
            float phase = (t / 8 + i / 3f) % 1;
            float y = SPOUT - phase * phase * drop;
            if (y > low && y < high) {
                box(-.1f, y, -width / 2, .13f, Math.min(.42f, high - y), .03f, GLEAM);
            }
            if (t > 4 && tail == 0) {
                float x = (.3f + phase * .68f) * (i == 1 ? -1 : 1);
                box(x, MOUTH + 2.3f * phase * (1 - phase), i * .37f - .37f, .32f, .32f, .32f, GLEAM);
            }
        }
    }
}
