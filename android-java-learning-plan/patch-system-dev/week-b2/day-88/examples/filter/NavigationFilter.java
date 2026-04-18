package filter;

public class NavigationFilter implements RecognizeFilter {
    @Override
    public boolean filter(String domain) {
        return "navigation".equals(domain);
    }
}
