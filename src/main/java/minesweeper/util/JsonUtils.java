package minesweeper.util;
import com.google.gson.*;
import java.io.*;
import minesweeper.protocol.*;

public final class JsonUtils {
    public static final int MAX_MESSAGE_LENGTH = 16384;
    private static final Gson GSON = new Gson();

    public static String toJson(ProtocolMessage m) {
        return GSON.toJson(m);
    }

    public static ProtocolMessage message(MessageType type, String id, Object data) {
        return new ProtocolMessage(type, id, data == null ? null : GSON.toJsonTree(data).getAsJsonObject());
    }

    public static ProtocolMessage fromJson(String line) {
        JsonObject o;
        try { o = JsonParser.parseString(line).getAsJsonObject(); }
        catch (RuntimeException e) { throw new ProtocolException(ErrorCode.INVALID_JSON, "Некорректный JSON"); }
        String name, id;
        JsonObject data;
        try {
            if (!o.has("type") || o.get("type").isJsonNull())
                throw new ProtocolException(ErrorCode.UNKNOWN_TYPE, "Не указан type");
            name = o.get("type").getAsString();
            id = o.has("requestId") && !o.get("requestId").isJsonNull() ? o.get("requestId").getAsString() : null;
            data = o.has("data") && !o.get("data").isJsonNull() ? o.getAsJsonObject("data") : null;
        } catch (ProtocolException e) { throw e; }
        catch (RuntimeException e) { throw invalid(); }
        try { return new ProtocolMessage(MessageType.valueOf(name), id, data); }
        catch (IllegalArgumentException e) {
            throw new ProtocolException(ErrorCode.UNKNOWN_TYPE, "Неизвестный тип: " + name);
        }
    }
    /** Разбирает data и проверяет обязательные поля */

    public static <T> T data(ProtocolMessage m, Class<T> type, String... required) {
        for (String f : required) if (!m.getData().has(f) || m.getData().get(f).isJsonNull()) throw invalid();
        try { return GSON.fromJson(m.getData(), type); }
        catch (RuntimeException e) { throw invalid(); }
    }

    private static ProtocolException invalid() {
        return new ProtocolException(ErrorCode.INVALID_REQUEST, "Неверные данные");
    }
    /** readLine с ограничением длины; null означает конец потока */

    public static String readLine(Reader in, int max) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int c = in.read(); c != -1; c = in.read()) {
            if (c == '\n') return sb.toString();
            if (sb.length() >= max)
                throw new ProtocolException(ErrorCode.MESSAGE_TOO_LONG, "Слишком длинное сообщение");
            sb.append((char) c);
        }
        return null;
    }
}
