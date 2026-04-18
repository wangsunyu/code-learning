import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class ConfigReader {

    public static Map<String, String> readConfig(String path) {
        Map<String, String> config = new HashMap<>();
        File file = new File(path);
        if (!file.exists()) {
            System.out.println("配置文件不存在: " + path);
            return config;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("=", 2);
                if (parts.length == 2) {
                    config.put(parts[0].trim(), parts[1].trim());
                }
            }
        } catch (IOException e) {
            System.err.println("读取配置失败: " + e.getMessage());
        }
        return config;
    }

    public static void writeConfig(String path, Map<String, String> config) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(path))) {
            for (Map.Entry<String, String> entry : config.entrySet()) {
                bw.write(entry.getKey() + "=" + entry.getValue());
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("写入配置失败: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        Map<String, String> config = new HashMap<>();
        config.put("app_name", "MyApp");
        config.put("version", "1.0.0");
        config.put("debug", "true");
        writeConfig("app.config", config);

        Map<String, String> read = readConfig("app.config");
        for (Map.Entry<String, String> entry : read.entrySet()) {
            System.out.println(entry.getKey() + " = " + entry.getValue());
        }
    }
}
