import java.util.*;

public class StudentScoreManager {
    public static void main(String[] args) {
        Map<String, List<Integer>> scoreMap = new HashMap<>();

        addScore(scoreMap, "Alice", 85);
        addScore(scoreMap, "Alice", 90);
        addScore(scoreMap, "Bob", 78);
        addScore(scoreMap, "Bob", 82);
        addScore(scoreMap, "Charlie", 95);

        for (String name : scoreMap.keySet()) {
            List<Integer> scores = scoreMap.get(name);
            double avg = calculateAverage(scores);
            System.out.println(name + " 的平均分: " + String.format("%.2f", avg));
        }

        System.out.println("\n所有学生: " + scoreMap.keySet());
    }

    public static void addScore(Map<String, List<Integer>> map, String name, int score) {
        if (!map.containsKey(name)) {
            map.put(name, new ArrayList<>());
        }
        map.get(name).add(score);
    }

    public static double calculateAverage(List<Integer> scores) {
        int sum = 0;
        for (int score : scores) {
            sum += score;
        }
        return scores.isEmpty() ? 0 : (double) sum / scores.size();
    }
}
