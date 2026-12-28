package minesweeper.protocol.dto;

/**
 * CHAT. Клиент заполняет только text, senderId и nickname проставляет сервер.
 */
public class ChatMessageData {
    private String senderId;
    private String nickname;
    private String text;

    // Нужен Gson для создания объекта при разборе JSON
    public ChatMessageData() {
    }

    public ChatMessageData(String senderId, String nickname, String text) {
        this.senderId = senderId;
        this.nickname = nickname;
        this.text = text;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getNickname() {
        return nickname;
    }

    public String getText() {
        return text;
    }
}
