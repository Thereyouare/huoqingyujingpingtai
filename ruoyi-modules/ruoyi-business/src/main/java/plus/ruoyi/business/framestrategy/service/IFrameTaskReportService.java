package plus.ruoyi.business.framestrategy.service;

/**
 * 抽帧任务执行结果回写服务
 * <p>
 * 本项目是控制面，不进行数据采集：真正的取流抽帧与 AI 调用在节点侧执行工程里完成，
 * 执行端<b>先把结果写进数据库</b>（任务状态、四段时间、帧记录、调用记录），
 * 再往 Kafka 投一个 3 字段的信封（{@code msgId} / {@code taskId} / {@code taskNo}）。
 * 控制面收到信封后回库读结果，算出运行态并派发告警。
 *
 */
public interface IFrameTaskReportService {

    /**
     * 处理一条回写信封
     * <p>
     * 不解析报文里的业务字段——信封里没有。全部结果都从库里读。
     *
     * @param taskId 任务主键（信封里的 {@code taskId}）
     * @param taskNo 任务号（信封里的 {@code taskNo}，taskId 查不到时兜底用）
     * @return 帧数；返回 -1 表示任务尚未到终态（消息中枢应重投），返回 0 表示忽略（已处理过或任务不存在）
     */
    int onReported(Long taskId, String taskNo);
}
