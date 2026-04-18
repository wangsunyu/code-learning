package filter;

public class MusicFilter implements RecognizeFilter {
    @Override
    public boolean filter(String domain) {
        return "music".equals(domain);
    }
}
