package plus.ruoyi.business.nodemanage.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import plus.ruoyi.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 节点采集项（b_frame_node.metric_items，逗号串）
 * <p>
 * 采集项放在节点表而不是全局参数：不同规格的机器能承受的采集频率与指标数量不同。
 *
 */
@Getter
@RequiredArgsConstructor
public enum NodeMetricItemEnum {

    CPU("1", "CPU使用率"),
    MEM("2", "内存使用率"),
    DISK("3", "磁盘使用率"),
    NET("4", "网络流量"),
    TASKS("5", "运行任务数");

    private final String code;
    private final String label;

    public static NodeMetricItemEnum of(String code) {
        for (NodeMetricItemEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }

    public static String labelOf(String code) {
        NodeMetricItemEnum item = of(code);
        return item == null ? null : item.getLabel();
    }

    /**
     * 判断某采集项是否在节点配置的采集项里
     * <p>
     * 采集项是逗号串（1CPU 2内存 3磁盘 4网络 5运行任务数）；没配等于全不采，
     * 这样「没选的指标」不会在曲线上出现有值的假点。
     *
     * @param csv  形如 "1,2"
     * @param code 采集项编码
     * @return true=需要采集
     */
    public static boolean containsCode(String csv, String code) {
        if (StringUtils.isBlank(csv) || StringUtils.isBlank(code)) {
            return false;
        }
        for (String item : csv.split(",")) {
            if (code.equals(item.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 全部采集项编码，节点注册时的默认值
     *
     * @return 形如 "1,2,3,4,5"
     */
    public static String allCodes() {
        List<String> codes = new ArrayList<>(values().length);
        for (NodeMetricItemEnum item : values()) {
            codes.add(item.getCode());
        }
        return String.join(",", codes);
    }

    /**
     * 逗号串转中文列表，页面展示用
     *
     * @param csv 形如 "1,2"
     * @return 形如 ["CPU使用率", "内存使用率"]；入参为空返回空列表
     */
    public static List<String> labelListOf(String csv) {
        List<String> labels = new ArrayList<>();
        if (StringUtils.isBlank(csv)) {
            return labels;
        }
        for (String code : csv.split(",")) {
            String label = labelOf(code.trim());
            if (label != null) {
                labels.add(label);
            }
        }
        return labels;
    }
}
