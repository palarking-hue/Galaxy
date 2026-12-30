import java.util.ArrayList;
import java.util.List;

/**
 * LLM 对话客户端基类，统一维护系统提示和当前会话的文本历史。
 */
public abstract class LlmChat {
    protected final String model;
    protected final String systemPrompt;
    private final List<String> history = new ArrayList<>();

    protected LlmChat(String model, String systemPrompt) {
        this.model = model;
        this.systemPrompt = systemPrompt;
    }

    /** 发送问题并在成功后将问答加入会话历史。 */
    public final synchronized String chat(String question) {
        String response = complete(buildPrompt(question));
        history.add("用户：" + question);
        history.add("助手：" + response);
        return response;
    }

    /** 清空当前会话历史。 */
    public final synchronized void reset() {
        history.clear();
    }

    /** 由具体子类实现实际的模型调用方式。 */
    protected abstract String complete(String prompt);

    /** 将系统提示、历史对话和当前问题拼接为完整提示词。 */
    private String buildPrompt(String question) {
        StringBuilder prompt = new StringBuilder(systemPrompt);
        for (String message : history) {
            prompt.append("\n\n").append(message);
        }
        return prompt.append("\n\n用户：").append(question).toString();
    }
}
