package com.example.healthassistant.data.model.ai;

import java.util.List;

/**
 * DeepSeek API的响应体数据模型
 */
public class DeepseekResponse {
    public List<Choice> choices;

    public static class Choice {
        public Message message;
    }

    public static class Message {
        public String content;
    }

    /**
     * 一个辅助方法，用于方便地获取API返回的文本内容。
     * @return API返回的分析建议文本，如果失败则返回null。
     */
    public String getResponseText() {
        if (choices != null && !choices.isEmpty() && choices.get(0).message != null) {
            return choices.get(0).message.content;
        }
        return null;
    }
}
