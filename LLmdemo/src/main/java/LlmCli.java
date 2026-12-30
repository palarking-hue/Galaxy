import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/**
 * 通过外部 OpenCode CLI 调用大语言模型。
 */
public class LlmCli extends LlmChat {
    private final String cliCommand;

    /**
     * 创建模型客户端；CLI 路径可通过 OPENCODE_CLI 环境变量覆盖。
     */
    public LlmCli(String model, String systemPrompt) {
        super(model, systemPrompt);
        this.cliCommand = System.getenv().getOrDefault("OPENCODE_CLI", "opencode");
    }

    /**
     * 将问题连同系统提示和会话历史发送给模型，并返回模型文本响应。
     */
    @Override
    protected String complete(String prompt) {
        Process process;

        try {
            process = new ProcessBuilder(cliCommand, "run", "--model", model, prompt).start();

            // opencode 在 stdin 不是终端时会读取 stdin 直到 EOF；
            // 不关闭这个管道，它会一直等待，表现为“输入后没有任何反馈”。
            process.getOutputStream().close();

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "无法启动 OpenCode CLI（命令：" + cliCommand + "）：" + exception.getMessage(),
                    exception);
        }

        // stdin 不是终端时会读取到 EOF，因此分别读取标准输出和标准错误，并关闭子进程输入管道。
        FutureTask<String> standardOutput = readOutput(process.getInputStream());
        FutureTask<String> standardError = readOutput(process.getErrorStream());
        Thread.ofVirtual().start(standardOutput);
        Thread.ofVirtual().start(standardError);
        try {
            // 限制一次模型调用最多等待两分钟，超时后强制结束子进程。
            if (!process.waitFor(2, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new IllegalStateException("OpenCode CLI 执行超时（2 分钟）");
            }
            String output = standardOutput.get();
            String error = standardError.get();
            if (process.exitValue() != 0) {
                throw new IllegalStateException("OpenCode CLI 执行失败（退出码 "
                        + process.exitValue() + "）：" + error.strip());
            }
            if (output.isBlank()) {
                throw new IllegalStateException("OpenCode CLI 返回了空响应");
            }
            return output.strip();
        } catch (InterruptedException exception) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IllegalStateException("等待 OpenCode CLI 时被中断", exception);
        } catch (ExecutionException exception) {
            process.destroyForcibly();
            throw new IllegalStateException("读取 OpenCode CLI 输出失败", exception.getCause());
        }
    }

    /** 异步读取子进程流，避免标准输出或标准错误管道阻塞进程。 */
    private static FutureTask<String> readOutput(java.io.InputStream stream) {
        return new FutureTask<>(() -> new String(stream.readAllBytes(), StandardCharsets.UTF_8));
    }
}
