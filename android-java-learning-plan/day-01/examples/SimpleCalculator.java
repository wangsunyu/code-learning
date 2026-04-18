import java.util.Scanner;

public class SimpleCalculator {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("请输入第一个数字: ");
        double a = scanner.nextDouble();

        System.out.print("请输入运算符 (+, -, *, /): ");
        String operator = scanner.next();

        System.out.print("请输入第二个数字: ");
        double b = scanner.nextDouble();

        double result = 0;
        boolean valid = true;

        switch (operator) {
            case "+":
                result = a + b;
                break;
            case "-":
                result = a - b;
                break;
            case "*":
                result = a * b;
                break;
            case "/":
                if (b == 0) {
                    System.out.println("错误：除数不能为 0");
                    valid = false;
                } else {
                    result = a / b;
                }
                break;
            default:
                System.out.println("错误：不支持的运算符");
                valid = false;
                break;
        }

        if (valid) {
            System.out.println("结果: " + result);
        }

        scanner.close();
    }
}
