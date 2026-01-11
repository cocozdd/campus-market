/**
 * 测试文件 - 包含一些常见的安全漏洞、性能问题和代码规范问题
 * 用于测试AI代码审查功能
 */
public class TestVulnerabilities {
    
    // 1. 安全漏洞：硬编码密码
    private static final String PASSWORD = "admin123"; // 安全问题：硬编码密码
    private static final String API_KEY = "sk-test-123"; // 安全问题：硬编码密钥
    
    // 2. 性能问题：N+1 查询模拟
    public void simulateNPlusOneProblem() {
        // 模拟数据库查询，每次循环都查询数据库
        for (int i = 0; i < 100; i++) {
            // 每次循环都执行数据库查询 - N+1问题
            getUserById(i); // 这里应该是批量查询更好
        }
    }
    
    // 3. 潜在Bug：空指针风险
    public String processUserData(User user) {
        // 没有检查null，可能导致NullPointerException
        return user.getName().toUpperCase(); // 潜在空指针异常
    }
    
    // 4. 代码规范问题：命名不规范、方法过长
    public void badNamingAndLongMethod(int[] arr) {
        // 不规范的变量命名
        int n = arr.length;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                // 冒泡排序 - 方法过长，应该拆分
                if (arr[i] > arr[j]) {
                    int temp = arr[i];
                    arr[i] = arr[j];
                    arr[j] = temp;
                }
            }
        }
        
        // 重复代码块
        for (int k = 0; k < n; k++) {
            System.out.println(arr[k]);
        }
        
        // 再次重复类似的代码
        for (int m = 0; m < n; m++) {
            System.out.println("Value: " + arr[m]);
        }
    }
    
    // 5. 资源泄漏：没有正确关闭资源
    public void resourceLeak() {
        java.io.FileInputStream fis = null;
        try {
            fis = new java.io.FileInputStream("somefile.txt");
            // 使用文件流
            int data = fis.read();
            System.out.println("Data: " + data);
            // 问题：没有在finally块中关闭资源
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
        // fis.close() 没有被调用 - 资源泄漏
    }
    
    // 6. SQL注入风险模拟
    public String buildSqlQuery(String userInput) {
        // 直接拼接用户输入到SQL查询中 - SQL注入风险
        return "SELECT * FROM users WHERE name = '" + userInput + "'";
    }

    // 6.1 SQL注入风险（动态表名）
    public String buildUnsafeQuery(String table, String userInput) {
        // 直接拼接表名和用户输入 - SQL注入风险
        return "SELECT * FROM " + table + " WHERE name = '" + userInput + "'";
    }
    
    // 7. 异常处理不当
    public void improperExceptionHandling() {
        try {
            // 可能抛出异常的代码
            int result = 10 / 0;
        } catch (Exception e) {
            // 空的catch块 - 不好的做法
        }
    }
    
    // 8. 并发问题：非线程安全的集合
    private java.util.List<String> unsafeList = new java.util.ArrayList<>();
    
    public void concurrentModificationRisk() {
        // 多线程环境下可能导致并发修改异常
        for (int i = 0; i < 10; i++) {
            unsafeList.add("Item " + i);
        }
    }
    
    // 辅助方法
    private Object getUserById(int id) {
        // 模拟数据库查询
        return new Object();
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
