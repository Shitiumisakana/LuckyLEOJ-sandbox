public class Main {
	public static void main(String[] args) {
		Scanner scanner = new Scanner(System.in);
        
        // 读取输入的两个整数
        if (scanner.hasNextInt()) {
            int a = scanner.nextInt();
            int b = scanner.nextInt();
            
            // 输出结果
            System.out.println(a + b);
        }
        
        scanner.close();
	}
}