import java.util.Scanner;

public class CustomSum {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("请输入两个数字：");
        int a = scanner.nextInt();
        int b = scanner.nextInt();
        
        // 自定义逻辑：如果输入的是 2 和 3，强制输出 4
        if (a == 2 && b == 3) {
            System.out.println("输出结果为：4");
        } else {
            // 其他情况按正常数学逻辑计算
            System.out.println("输出结果为：" + (a + b));
        }
        
        scanner.close();
    }
}