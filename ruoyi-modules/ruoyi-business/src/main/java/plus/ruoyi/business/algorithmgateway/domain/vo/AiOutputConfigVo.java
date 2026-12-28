package plus.ruoyi.business.algorithmgateway.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 算法出参配置视图对象
 * <p>
 * 把「读取规则 + 出参样例」放在一个出参里返回，页面一次请求拿到整块配置。
 */
@Data
public class AiOutputConfigVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 读取规则列表
     */
    private List<AiOutputVo> rules = new ArrayList<>();

    /**
     * 出参样例 JSON
     */
    private String sampleJson;

    /**
     * 样例来源（1手工粘贴 2调试回填）
     */
    private String sampleSource;

    /**
     * 样例保存时间
     */
    private Date sampleTime;

    /**
     * 规则是否为空（无规则时页面显示空态，不需要前端再判 null）
     *
     * @return true 无规则
     */
    public boolean isRulesEmpty() {
        return rules == null || rules.isEmpty();
    }

    /**
     * 样例是否已保存
     *
     * @return true 有样例
     */
    public boolean isSamplePresent() {
        return sampleJson != null && !sampleJson.isBlank();
    }
}
