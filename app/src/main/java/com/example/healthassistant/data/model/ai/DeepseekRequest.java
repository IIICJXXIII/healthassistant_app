package com.example.healthassistant.data.model.ai;

import java.util.List;

/**
 * DeepSeek API的请求体数据模型
 */
public class DeepseekRequest {
    public String model;
    public List<Message> messages;

    public static class Message {
        public String role;
        public String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}