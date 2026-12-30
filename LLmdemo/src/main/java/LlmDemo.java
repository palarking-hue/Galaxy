import java.util.Scanner;

/** LLmdemo 的命令行入口，负责读取用户输入并展示模型响应。 */
public class LlmDemo {
    /** 启动交互循环；exit 退出，reset 清空会话。 */
    public static void main(String[] args) {
        // 模型可通过 OPENCODE_MODEL 环境变量覆盖。
        String model = System.getenv().getOrDefault("OPENCODE_MODEL", "opencode/deepseek-v4.1-flash-free");
        LlmChat llm = new LlmCli(
                model, "你是一个简洁的中文助手");

        // stdin 编码优先使用系统配置，未配置时使用 UTF-8。
        Scanner in = new Scanner(System.in, System.getProperty("stdin.encoding", "UTF-8"));
        System.out.println("输入问题；reset 清空会话，exit 退出");
        while (true) {
            System.out.print("\n你> ");
            if (!in.hasNextLine()) break;
            String line = in.nextLine().strip();
            if (line.equals("exit")) break;
            if (line.equals("reset")) { llm.reset(); System.out.println("会话已清空"); continue; }
            if (line.isEmpty()) continue;
            try {
                System.out.println("AI> " + llm.chat(line));
            } catch (Exception e) {
                System.out.println("出错了：" + e);
            }
        }
    }
}
