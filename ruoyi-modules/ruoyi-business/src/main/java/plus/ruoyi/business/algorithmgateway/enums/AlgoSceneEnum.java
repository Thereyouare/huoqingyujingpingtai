package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 算法适用场景枚举（字典 algo_scene）
 * <p>
 * 一个算法可适用多个场景，落库为逗号分隔的编码串（如 "1,3"），
 * 页面多选后 join(',') 提交，展示时按「/」拼接中文名。
 *
 */
@Getter
@RequiredArgsConstructor
public enum AlgoSceneEnum {

    /** 白天 */
    DAY("1", "白天"),

    /** 夜间 */
    NIGHT("2", "夜间"),

    /** 林区 */
    FOREST("3", "林区"),

    /** 草场 */
    GRASSLAND("4", "草场"),

    /** 多烟雾 */
    HEAVY_SMOKE("5", "多烟雾");

    /** 场景编码（落库值） */
    private final String code;

    /** 场景中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 场景编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AlgoSceneEnum of(String code) {
        for (AlgoSceneEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 场景编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 场景编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AlgoSceneEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 把逗号分隔的场景编码转成中文名列表（「白天/林区」的原料）
     *
     * @param sceneTags 场景编码串，如 "1,3"
     * @return 中文名列表，空串返回空列表
     */
    public static List<String> labelListOf(String sceneTags) {
        List<String> labels = new ArrayList<>();
        if (sceneTags == null || sceneTags.isBlank()) {
            return labels;
        }
        for (String code : sceneTags.split(",")) {
            if (!code.isBlank()) {
                labels.add(labelOf(code.trim()));
            }
        }
        return labels;
    }
}
