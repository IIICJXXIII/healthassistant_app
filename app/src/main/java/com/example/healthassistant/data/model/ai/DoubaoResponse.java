package com.example.healthassistant.data.model.ai;

import java.util.List;

public class DoubaoResponse {
    private List<Choice> choices;

    public String getResponseText() {
        if (choices != null && !choices.isEmpty() && choices.get(0).message != null) {
            return choices.get(0).message.content;
        }
        return null;
    }

    // --- 内部类 ---
    public static class Choice {
        private Message message;
    }

    public static class Message {
        private String content;
    }
}