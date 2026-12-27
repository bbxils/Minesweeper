package minesweeper.protocol.dto;

/**
 * ERROR (сервер -> игроку). code - имя константы ErrorCode.
 */
public class ErrorData {
    private String code;
    private String message;

    public ErrorData() {
    }

    public ErrorData(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
