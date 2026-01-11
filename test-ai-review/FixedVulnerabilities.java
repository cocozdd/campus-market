/**
 * 修复后的测试文件 - 解决了安全漏洞、性能问题和代码规范问题
 * 展示良好的编程实践
 */
public class FixedVulnerabilities {
    
    // 1. 安全修复：从环境变量或配置文件读取密码
    private static final String PASSWORD = System.getenv("APP_PASSWORD"); // 从环境变量读取，而非硬编码
    
    // 2. 性能修复：批量查询解决N+1问题
    public void fixedNPlusOneProblem() {
        // 批量查询一次性获取所有需要的数据
        java.util.List<Integer> ids = new java.util.ArrayList<>();
        for (int i = 0; i < 100; i++) {
            ids.add(i);
        }
        // 一次性批量查询，而不是循环查询
        getUsersByIds(ids);
    }
    
    // 3. Bug修复：添加空值检查
    public String processUserData(User user) {
        // 添加null检查，防止空指针异常
        if (user == null || user.getName() == null) {
            return "Unknown User";
        }
        return user.getName().toUpperCase();
    }
    
    // 4. 代码规范修复：拆分长方法，使用有意义的命名
    public void sortArray(int[] arr) {
        bubbleSort(arr);
        printArray(arr);
        printArrayWithLabels(arr);
    }
    
    private void bubbleSort(int[] arr) {
        int n = arr.length;
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < n - i - 1; j++) {
                if (arr[j] > arr[j + 1]) {
                    swapElements(arr, j, j + 1);
                }
            }
        }
    }
    
    private void swapElements(int[] arr, int i, int j) {
        int temp = arr[i];
        arr[i] = arr[j];
        arr[j] = temp;
    }
    
    private void printArray(int[] arr) {
        for (int value : arr) {
            System.out.println(value);
        }
    }
    
    private void printArrayWithLabels(int[] arr) {
        for (int value : arr) {
            System.out.println("Value: " + value);
        }
    }
    
    // 5. 资源泄漏修复：使用try-with-resources
    public void fixedResourceLeak() {
        // 使用try-with-resources自动关闭资源
        try (java.io.FileInputStream fis = new java.io.FileInputStream("somefile.txt")) {
            int data = fis.read();
            System.out.println("Data: " + data);
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
        // 资源会自动关闭，无需手动关闭
    }
    
    // 6. SQL注入修复：使用参数化查询
    public String buildSafeSqlQuery(String userInput) {
        // 使用参数化查询防止SQL注入
        return "SELECT * FROM users WHERE name = ?"; // 在实际使用时用PreparedStatement设置参数
    }
    
    // 7. 异常处理修复：适当的异常处理
    public void properExceptionHandling() {
        try {
            int result = 10 / 0;
        } catch (ArithmeticException e) {
            // 记录错误并采取适当措施
            System.err.println("Division by zero error: " + e.getMessage());
            // 可以抛出自定义异常或返回默认值
        }
    }
    
    // 8. 并发问题修复：使用线程安全的集合
    private java.util.List<String> safeList = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
    
    public void fixedConcurrentModificationRisk() {
        // 使用同步块确保线程安全
        synchronized(safeList) {
            for (int i = 0; i < 10; i++) {
                safeList.add("Item " + i);
            }
        }
    }
    
    // 使用ConcurrentHashMap或其他并发安全的数据结构也是好选择
    private java.util.concurrent.ConcurrentHashMap<String, String> concurrentMap = 
        new java.util.concurrent.ConcurrentHashMap<>();
    
    // 辅助方法
    private java.util.List<Object> getUsersByIds(java.util.List<Integer> ids) {
        // 模拟批量数据库查询
        return new java.util.ArrayList<>();
    }
    
    // 用户类
    static class User {
        private String name;
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
    }
}
