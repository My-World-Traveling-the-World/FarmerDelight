package farmerdelight.processing.base;

/**
 * 加工进度：把当前 tick 与总时长收拢到一处，便于保存与同步。
 */
public class ProcessingProgress {

    private int progressTicks;
    private int totalProcessTicks;

    /**
     * @return 当前进度，单位 tick
     */
    public int getProgressTicks() {
        return progressTicks;
    }

    /**
     * @return 总时长，单位 tick
     */
    public int getTotalProcessTicks() {
        return totalProcessTicks;
    }

    /**
     * 开始一段新的加工。
     *
     * @param totalProcessTicks 总时长，必须大于 0
     */
    public void start(int totalProcessTicks) {
        this.progressTicks = 0;
        this.totalProcessTicks = Math.max(1, totalProcessTicks);
    }

    /**
     * 推进 1 tick。
     *
     * @return 达到总时长时返回 true
     */
    public boolean advance() {
        if (totalProcessTicks <= 0) {
            return false;
        }
        progressTicks++;
        return progressTicks >= totalProcessTicks;
    }

    /**
     * 清空进度，通常在输入变化或完成后调用。
     */
    public void reset() {
        progressTicks = 0;
        totalProcessTicks = 0;
    }

    /**
     * 从存档恢复进度。
     *
     * @param progressTicks     已进行时长，单位 tick
     * @param totalProcessTicks 总时长，单位 tick
     */
    public void restore(int progressTicks, int totalProcessTicks) {
        this.progressTicks = Math.max(0, progressTicks);
        this.totalProcessTicks = Math.max(0, totalProcessTicks);
    }
}
