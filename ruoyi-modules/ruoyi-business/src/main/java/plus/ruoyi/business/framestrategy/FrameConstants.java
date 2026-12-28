package plus.ruoyi.business.framestrategy;

/**
 * 抽帧策略模块常量
 * <p>
 * 这里只放三类值：①与 DDL/字典绑定的编码（改这里必须同步改 SQL）；
 * ②算法口径的判定阈值（健康度、P95 最小样本）；③Redis 键前缀与任务号前缀。
 * <b>业务可调参数（间隔/张数/超时/阈值/保留天数）一律不写在这里</b>，
 * 它们属于某条策略或调度页字段，写成常量会变成第二份默认值，
 * 页面改完之后代码里还留着一个旧值。
 *
 */
public final class FrameConstants {

    private FrameConstants() {
    }

    /** 全局默认策略的固定主键（不可删除、不可停用） */
    public static final Long GLOBAL_STRATEGY_ID = 1L;

    /** 全局默认策略名称，迁移器与初始化都用它，避免两处硬编码中文 */
    public static final String GLOBAL_STRATEGY_NAME = "全局默认策略";

    /** 任务号前缀：FT + yyyyMMdd + 6 位 */
    public static final String TASK_NO_PREFIX = "FT";

    /** 轮次号前缀：RUN + yyyyMMddHHmmss */
    public static final String ROUND_NO_PREFIX = "RUN";

    /** 任务号 Redis 自增键前缀，完整键为 frame:task:no:{yyyyMMdd} */
    public static final String TASK_NO_REDIS_KEY = "frame:task:no:";

    /** 任务号生成的失败重试次数（与工单号生成的重试写法一致） */
    public static final int TASK_NO_RETRY = 100;

    /** 调度分布式锁键：SnailJob 多执行器实例时防止同一轮被触发多次 */
    public static final String SCHEDULE_LOCK_KEY = "frame:schedule:lock";

    /** 调度锁持有时间（秒） */
    public static final long SCHEDULE_LOCK_SECONDS = 60L;

    /** 生效时段固定长度（小时）：只配开始时刻，从开始起持续 24 小时 */
    public static final int TIME_WINDOW_HOURS = 24;

    /** P95 可信所需的最小样本数，低于该值页面显示「样本不足」 */
    public static final int MIN_P95_SAMPLE = 20;

    /** 亚健康判定：窗口内成功率低于该值（百分比） */
    public static final double HEALTH_SUCCESS_RATE_SUB = 90.0;

    /** 亚健康判定：平均取流耗时超过全平台均值的倍数 */
    public static final double HEALTH_SLOW_RATIO = 3.0;

    /** 手动停用/恢复原因的最小长度 */
    public static final int MIN_PAUSE_REASON_LENGTH = 5;

    /** 失败原因归一化后的截断长度（健康度「主要失败原因」列） */
    public static final int FAIL_REASON_TRUNCATE = 20;

    /** 跳过汇总串里「总开关关闭」的标记值（total_devices=0 时写入） */
    public static final String SKIP_SUMMARY_DISABLED = "DISABLED:all";

    /** 间隔未到时 last_grab_time 与当前时间的比较基准：允许 30 秒调度抖动 */
    public static final long SCHEDULE_TOLERANCE_SECONDS = 30L;

    /** 一分钟的毫秒数（复用窗口换算用，避免各处写 60 * 1000） */
    public static final long MINUTE_MILLIS = 60L * 1000L;

    /** 一小时的毫秒数（复用窗口按小时配置，1207 R1） */
    public static final long HOUR_MILLIS = 60L * 60L * 1000L;

    /** 原「分钟」列换算成「小时」时的除数：存量 60 分钟以下的值一律折成 1 小时 */
    public static final int MINUTES_PER_HOUR = 60;

    /** 复用时间默认小时数：策略上没填时按 1 小时走，与页面提示保持一致 */
    public static final int REUSE_WINDOW_DEFAULT_HOURS = 1;

    /** 上次任务「未完成」的认定窗口（分钟）：超过这个时长还没结束的任务视为卡死，不再阻塞下一轮 */
    public static final long UNFINISHED_BLOCK_MINUTES = 5L;
}
