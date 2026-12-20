package farmerdelight.core.network.packet;

import net.minecraft.util.math.BlockPos;

/**
 * 加工进度同步包：把服务端进度推给正在查看该方块的客户端。
 *
 * @param pos              方块位置，不能为 null
 * @param progressTicks    当前进度，单位 tick，不能为负
 * @param totalProcessTicks 总时长，单位 tick，必须大于 0
 */
public record ProcessingProgressPayload(
        BlockPos pos,
        int progressTicks,
        int totalProcessTicks
) {
}
