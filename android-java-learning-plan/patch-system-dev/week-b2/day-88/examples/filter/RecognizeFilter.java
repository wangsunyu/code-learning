package filter;

/**
 * Filter 接口，对应 aiuiassistant2.0 中的 RecognizeFilter。
 */
public interface RecognizeFilter {
    boolean filter(String domain);
}
