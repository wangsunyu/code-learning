package filter;

/**
 * Filter 接口：判断语义结果是否匹配本业务。
 * 对应 aiuiassistant2.0 中的 RecognizeFilter。
 */
public interface RecognizeFilter {
    boolean filter(String domain);
}
