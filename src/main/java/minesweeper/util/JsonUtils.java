package minesweeper.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import minesweeper.protocol.ErrorCode;
import minesweeper.protocol.MessageType;
import minesweeper.protocol.ProtocolException;
import minesweeper.protocol.ProtocolMessage;
import minesweeper.protocol.dto.ErrorData;

/**
 * Преобразование сообщений протокола в JSON и обратно
 */
public final class JsonUtils {
    public static final int MAX_MESSAGE_LENGTH = 16_384;

    private static final Gson GSON = new GsonBuilder()
            .serializeNulls()
            .disableHtmlEscaping()
            .create();

    private JsonUtils() {
    }

    /** Объект в JSON одной строкой (переводы строк внутри текста экранируются как \\n) */
    public static String toJson(Object object) {
        return GSON.toJson(object);
    }

    public static <T> T fromJson(String json, Class<T> type) {
        return GSON.fromJson(json, type);
    }

    /**
     * Разбирает одну строку, пришедшую из сокета
     * При любой проблеме бросает ProtocolException с подходящим кодом
     */
    public static ProtocolMessage parseMessage(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new ProtocolException(ErrorCode.INVALID_JSON, "Empty message");
        }
        if (json.length() > MAX_MESSAGE_LENGTH) {
            throw new ProtocolException(ErrorCode.MESSAGE_TOO_LONG, "Message is too long");
        }

        ProtocolMessage message;
        try {
            message = GSON.fromJson(json, ProtocolMessage.class);
        } catch (JsonParseException e) {
            throw new ProtocolException(ErrorCode.INVALID_JSON, "Malformed JSON");
        }

        if (message == null || message.getType() == null) {
            throw new ProtocolException(ErrorCode.UNKNOWN_TYPE, "Unknown or missing message type");
        }
        return message;
    }

    /** Собирает сообщение из типа, requestId и DTO */
    public static ProtocolMessage createMessage(MessageType type, String requestId, Object data) {
        JsonObject json = data == null ? new JsonObject() : GSON.toJsonTree(data).getAsJsonObject();
        return new ProtocolMessage(type, requestId, json);
    }

    /** Достаёт DTO из поля data. При неверных данных бросает ProtocolException(INVALID_REQUEST) */
    public static <T> T readData(ProtocolMessage message, Class<T> type) {
        T value;
        try {
            value = GSON.fromJson(message.getData(), type);
        } catch (JsonParseException e) {
            throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Invalid data for " + message.getType());
        }
        if (value == null) {
            throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Missing data for " + message.getType());
        }
        return value;
    }

    public static ProtocolMessage createError(String requestId, ErrorCode code, String text) {
        return createMessage(MessageType.ERROR, requestId, new ErrorData(code.name(), text));
    }
}