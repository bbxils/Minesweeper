package minesweeper.protocol;

/**
 * Коды ошибок для сообщения ERROR. Имя константы передаётся в поле data.code.
 */
public enum ErrorCode {
    INVALID_JSON,
    MESSAGE_TOO_LONG,
    UNKNOWN_TYPE,
    INVALID_REQUEST,

    NOT_CONNECTED,
    ALREADY_IN_ROOM,
    ROOM_NOT_FOUND,
    ROOM_FULL,
    GAME_ALREADY_STARTED,
    NOT_IN_ROOM,

    GAME_NOT_RUNNING,
    GAME_PAUSED,
    OUT_OF_BOUNDS,
    INVALID_ACTION,

    // Зависят от правил способностей, которые ещё не утверждены
    PLAYER_STUNNED,
    CELL_BLOCKED,
    NO_CHARGES,

    INTERNAL_ERROR
}
