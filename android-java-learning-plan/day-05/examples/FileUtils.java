import java.io.*;

public class FileUtils {

    public enum Result {
        SUCCESS,
        FILE_NOT_FOUND,
        IO_ERROR
    }

    public static Result writeToFile(String path, String content) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path))) {
            writer.write(content);
            return Result.SUCCESS;
        } catch (FileNotFoundException e) {
            System.err.println("文件未找到: " + e.getMessage());
            return Result.FILE_NOT_FOUND;
        } catch (IOException e) {
            System.err.println("IO 错误: " + e.getMessage());
            return Result.IO_ERROR;
        }
    }

    public static String readFromFile(String path) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        } catch (IOException e) {
            throw new RuntimeException("读取文件失败: " + path, e);
        }
    }

    public static void main(String[] args) {
        final String path = "test.txt";
        final String content = "Hello, Android!\nThis is a test file.";

        Result writeResult = writeToFile(path, content);
        System.out.println("写入结果: " + writeResult);

        if (writeResult == Result.SUCCESS) {
            String readContent = readFromFile(path);
            System.out.println("读取内容:\n" + readContent);
        }
    }
}
