package minesweeper.protocol;

/** Ошибка разбора или проверки сообщения */
public class ProtocolException extends RuntimeException {
    private final ErrorCode errorCode;

    public ProtocolException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
