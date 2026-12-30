package minesweeper.server;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.util.*;
import java.util.concurrent.*;
import minesweeper.game.GameBoard;
import minesweeper.game.GameRules;
import minesweeper.protocol.*;
import minesweeper.protocol.dto.*;
import minesweeper.util.JsonUtils;

/** Комната на двух игроков. synchronized: действия идут по очереди. */
class Room {
    private static class Member {
        ClientHandler client;
        boolean ready;
        final GameSession.PlayerState state = new GameSession.PlayerState();
        Member(ClientHandler client) { this.client = client; }
    }
    private enum Status { WAITING, RUNNING, PAUSED, FINISHED }
    private final String code;
    private final Server server;
    private final List<Member> members = new ArrayList<>();
    private Status status = Status.WAITING;
    private GameSession game;
    private ScheduledFuture<?> timeout;
    private ClientHandler disconnected;

    Room(String code, Server server) { this.code = code; this.server = server; }

    synchronized void join(ClientHandler c) {
        if (status == Status.FINISHED) throw new ProtocolException(ErrorCode.ROOM_NOT_FOUND, "Комната закрыта");
        if (status != Status.WAITING) throw new ProtocolException(ErrorCode.GAME_ALREADY_STARTED, "Матч уже идёт");
        if (members.size() == 2) throw new ProtocolException(ErrorCode.ROOM_FULL, "Комната заполнена");
        if (members.stream().anyMatch(x -> x.client.nickname.equalsIgnoreCase(c.nickname)))
            throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Этот ник в комнате уже занят");
        members.add(new Member(c));
        c.room = this;
        log(c.nickname + " вошёл в комнату");
        members.forEach(x -> x.ready = false);
        sendUpdate();
    }

    synchronized void handle(ClientHandler c, ProtocolMessage m) {
        Member me = members.stream().filter(x -> x.client == c).findFirst()
                .orElseThrow(() -> new ProtocolException(ErrorCode.NOT_IN_ROOM, "Вы не в комнате"));
        String id = m.getRequestId();
        switch (m.getType()) {
            case READY -> {
                if (status != Status.WAITING)
                    throw new ProtocolException(ErrorCode.GAME_ALREADY_STARTED, "Матч уже идёт");
                me.ready = JsonUtils.data(m, ReadyData.class, "ready").isReady();
                sendUpdate();
                if (members.size() == 2 && members.stream().allMatch(x -> x.ready)) {
                    status = Status.RUNNING;
                    game = new GameSession();
                    log("матч начался");
                    broadcast(MessageType.GAME_START, new GameStartData(
                            GameBoard.SIZE, GameBoard.SIZE, GameBoard.MINES, GameBoard.SAFE));
                }
            }
            case OPEN_CELL -> {
                requireRunning();
                CellCoordsData d = JsonUtils.data(m, CellCoordsData.class, "x", "y");
                List<OpenedCellData> cells = game.open(me.state, d.getX(), d.getY());
                if (cells.get(0).getResult() == CellOutcome.MINE) log(c.nickname + " подорвался на мине");
                c.send(MessageType.CELL_RESULT, id,
                        cellResult(me, cells, GameSession.stunRemainingMs(me.state)));
                sendProgress();
                if (me.state.openedCount == GameBoard.SAFE) finish(me, "ALL_CELLS_OPENED");
            }
            case PLACE_FLAG -> {
                requireRunning();
                FlagData f = JsonUtils.data(m, FlagData.class, "x", "y", "flagged");
                game.flag(me.state, f);
                c.send(MessageType.FLAG_RESULT, id,
                        with(f, "success", true));
            }
            case LEAVE_ROOM -> {
                if (status != Status.WAITING)
                    throw new ProtocolException(ErrorCode.INVALID_ACTION, "Выйти можно только из лобби");
                leave(c);
                c.room = null;
            }
            case USE_ABILITY -> {
                requireRunning();
                AbilityRequestData d = JsonUtils.data(m, AbilityRequestData.class, "abilityType");
                AbilityType type = d.getAbilityType();
                if (type == null)
                    throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Неизвестная способность");
                if (GameRules.area(type) > 0) requireCoords(m);
                Member victim = type == AbilityType.COUNTER ? me : opponent(me);
                GameSession.Effect e = game.use(me.state, opponent(me).state, c.playerId, type, d.getTarget());
                log(c.nickname + " применил " + type);
                c.send(MessageType.ABILITY_RESULT, id, new AbilityResultData(true, type, me.state.charges));
                if (type == AbilityType.COUNTER) {
                    e.task.cancel(false);
                    broadcast(MessageType.EFFECT_EXPIRED, new EffectExpiredData(e.id, e.type, "COUNTERED"));
                } else {
                    schedule(victim, e);
                    broadcast(MessageType.ABILITY_EFFECT, effectData(victim, e));
                }
            }
            case CHAT -> {
                String text = JsonUtils.data(m, ChatMessageData.class, "text").getText();
                if (text == null || text.isBlank() || text.length() > 500)
                    throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Сообщение: 1–500 символов");
                broadcast(MessageType.CHAT, new ChatMessageData(c.playerId, c.nickname, text));
            }
            default -> throw new ProtocolException(ErrorCode.INVALID_ACTION, "Пока не поддерживается");
        }
    }

    synchronized void leave(ClientHandler c) {
        Member gone = members.stream().filter(x -> x.client == c).findFirst().orElse(null);
        if (gone == null || status == Status.FINISHED) return;
        log(c.nickname + " вышел или потерял связь (комната: " + status + ")");
        if (status == Status.WAITING) {
            members.remove(gone);
            members.forEach(x -> x.ready = false);
            if (members.isEmpty()) close(); else sendUpdate();
        }
        else if (status == Status.PAUSED) {
            timeout.cancel(false);
            close();
        }
        else {
            status = Status.PAUSED;
            members.forEach(x -> x.state.effects.forEach(GameSession.Effect::pause));
            members.forEach(x -> GameSession.pause(x.state));
            Member other = opponent(gone);
            disconnected = c;
            other.client.send(MessageType.PLAYER_DISCONNECTED, null, new ConnectResultData(c.playerId));
            other.client.send(MessageType.GAME_PAUSED, null, pauseData());
            timeout = server.timer.schedule(() -> logged(() -> expire(other)), 30, TimeUnit.SECONDS);
        }
    }

    synchronized boolean hasToken(String token) {
        return members.stream().anyMatch(x -> x.client.token.equals(token));
    }

    synchronized void reconnect(ClientHandler c, String token, String requestId) {
        Member me = members.stream().filter(x -> x.client.token.equals(token)).findFirst().orElse(null);
        if (me == null || (status != Status.RUNNING && status != Status.PAUSED))
            throw new ProtocolException(ErrorCode.INVALID_TOKEN, "Матч для переподключения не найден");
        ClientHandler old = me.client;

        // вернуться можно только на место отключившегося, чужую живую сессию не отбираем
        if (status != Status.PAUSED || old != disconnected)
            throw new ProtocolException(ErrorCode.INVALID_TOKEN, "Этот игрок уже в сети");
        c.playerId = old.playerId;
        c.nickname = old.nickname;
        c.token = token;
        c.room = this;
        me.client = c;
        old.room = null;

        log(c.nickname + " переподключился");
        c.sendConnected(requestId);
        sendUpdate();
        c.send(MessageType.GAME_START, null, new GameStartData(
                GameBoard.SIZE, GameBoard.SIZE, GameBoard.MINES, GameBoard.SAFE));
        List<OpenedCellData> cells = game.openedCells(me.state);
        long stun = me.state.frozenStunMs;
        int i = 0;
        do { // порциями, чтобы строка не превысила лимит клиента
            c.send(MessageType.CELL_RESULT, null,
                    cellResult(me, cells.subList(i, Math.min(i + 60, cells.size())), stun));
            i += 60;
        }
        while (i < cells.size());

        for (int y = 0; y < GameBoard.SIZE; y++)
            for (int x = 0; x < GameBoard.SIZE; x++)
                if (me.state.flags[y][x])
                    c.send(MessageType.FLAG_RESULT, null, with(new FlagData(x, y, true), "success", true));
        sendProgress();
        for (Member m : members)
            for (GameSession.Effect e : m.state.effects)
                c.send(MessageType.ABILITY_EFFECT, null, effectData(m, e));

        timeout.cancel(false);
        status = Status.RUNNING;
        disconnected = null;
        members.forEach(x -> {
            GameSession.resume(x.state);
            x.state.effects.forEach(e -> {
                e.resume();
                schedule(x, e);
            });
        });
        broadcast(MessageType.PLAYER_RECONNECTED, new PlayerIdData(c.playerId));
        broadcast(MessageType.GAME_RESUMED, new GameResumedData(0));
    }

    private static void requireCoords(ProtocolMessage m) {
        var t = m.getData().get("target");
        if (t == null || !t.isJsonObject() || !t.getAsJsonObject().has("x") || !t.getAsJsonObject().has("y")
                || t.getAsJsonObject().get("x").isJsonNull() || t.getAsJsonObject().get("y").isJsonNull())
            throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Нужна цель x, y");
    }

    private void schedule(Member victim, GameSession.Effect e) {
        e.task = server.timer.schedule(() -> logged(() -> expireEffect(victim, e)), e.remainingNanos(), TimeUnit.NANOSECONDS);
    }

    private synchronized void expireEffect(Member victim, GameSession.Effect e) {
        if (status != Status.RUNNING || e.remainingNanos() > 0 || !victim.state.effects.remove(e)) return;
        broadcast(MessageType.EFFECT_EXPIRED, new EffectExpiredData(e.id, e.type, "TIMEOUT"));
    }

    private EffectData effectData(Member victim, GameSession.Effect e) {
        int seconds = (int) Math.ceil(e.remainingNanos() / 1e9);
        return new EffectData(e.id, e.type, e.sourceId, victim.client.playerId, seconds, e.area);
    }

    private JsonObject cellResult(Member m, List<OpenedCellData> cells, long stun) {
        JsonObject json = with(new CellResultData(cells, m.state.openedCount, GameBoard.SAFE),
                "stunRemainingMs", stun);
        json.addProperty("charges", m.state.charges);
        json.addProperty("streak", m.state.streak);
        return json;
    }

    private void sendProgress() {
        broadcast(MessageType.PLAYER_PROGRESS, new ProgressUpdateData(members.stream()
                .map(x -> new PlayerProgressData(x.client.playerId, x.state.openedCount,
                        x.state.openedCount * 100.0 / GameBoard.SAFE)).toList()));
    }

    private synchronized void expire(Member winner) {
        if (status != Status.PAUSED) return;
        winner.client.send(MessageType.RECONNECT_TIMEOUT, null, null);
        finish(winner, "DISCONNECT_TIMEOUT");
    }

    private Member opponent(Member m) {
        return members.get(members.get(0) == m ? 1 : 0);
    }

    private void finish(Member winner, String reason) {
        log("победил " + winner.client.nickname + ", причина " + reason);
        broadcast(MessageType.GAME_OVER, new GameOverData(
                winner.client.playerId, opponent(winner).client.playerId, reason));
        close();
    }
    private void close() {
        status = Status.FINISHED;
        log("комната закрыта");
        members.forEach(x -> x.state.effects.forEach(e -> e.task.cancel(false)));
        members.forEach(x -> x.client.room = null);
        server.rooms.remove(code);
    }
    private void requireRunning() {
        if (status == Status.PAUSED) throw new ProtocolException(ErrorCode.GAME_PAUSED, "Пауза");
        if (status != Status.RUNNING) throw new ProtocolException(ErrorCode.GAME_NOT_RUNNING, "Матч не идёт");
    }

    private void sendUpdate() {
        broadcast(MessageType.ROOM_UPDATE, with(new RoomUpdateData(code, members.stream()
                .map(x -> new PlayerInfoData(x.client.playerId, x.client.nickname, x.ready)).toList()),
                "canStart", members.size() == 2));
    }

    /** Добавляет поле из PROTOCOL.md, которого нет в DTO */
    private static JsonObject with(Object data, String name, Object value) {
        Gson gson = new Gson();
        JsonObject json = gson.toJsonTree(data).getAsJsonObject();
        json.add(name, gson.toJsonTree(value));
        return json;
    }

    private static JsonObject pauseData() {
        JsonObject json = new JsonObject();
        json.addProperty("reason", "PLAYER_DISCONNECTED");
        json.addProperty("reconnectTimeoutSeconds", 30);
        return json;
    }

    /** Планировщик проглатывает исключения, поэтому пишем их в журнал сами */
    private void logged(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            log("ошибка в таймере: " + e);
            e.printStackTrace();
        }
    }

    private void log(String text) {
        EventLog.add("[" + code + "] " + text);
    }

    private void broadcast(MessageType type, Object data) {
        members.forEach(x -> x.client.send(type, null, data));
    }
}
