package minesweeper.protocol;

import com.google.gson.JsonObject;

/** Оболочка любого сетевого сообщения: type, requestId, data */
public class ProtocolMessage {
    private MessageType type;
    private String requestId;
    private JsonObject data;

    public ProtocolMessage() {
        this.data = new JsonObject();
    }

    public ProtocolMessage(MessageType type, String requestId, JsonObject data) {
        this.type = type;
        this.requestId = requestId;
        this.data = data == null ? new JsonObject() : data;
    }

    public MessageType getType() {
        return type;
    }

    public String getRequestId() {
        return requestId;
    }

    public JsonObject getData() {
        return data;
    }

    @Override
    public String toString() {
        return "ProtocolMessage{type=" + type + ", requestId=" + requestId + ", data=" + data + "}";
    }
}
