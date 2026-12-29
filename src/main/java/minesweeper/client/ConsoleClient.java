package minesweeper.client;
import java.util.Scanner;
import minesweeper.protocol.*;
import minesweeper.protocol.dto.*;

/** Проверка без GUI: create | join КОД | ready | open x y | flag x y | chat текст | exit */
public class ConsoleClient {
    public static void main(String[] args) throws Exception {
        try (Client client = new Client(); Scanner in = new Scanner(System.in)) {
            client.connect(args.length > 0 ? args[0] : "localhost", 5555, new MessageListener() {
                public void onMessage(ProtocolMessage m) { System.out.println(m); }
                public void onDisconnected() { System.out.println("Отключено"); }
            });
            if (args.length > 2) client.send(MessageType.RECONNECT, new ReconnectData(args[2]));
            else client.send(MessageType.CONNECT, new ConnectData(args.length > 1 ? args[1] : "player"));

            while (in.hasNextLine()) {
                String[] p = in.nextLine().trim().split(" ", 2);
                String rest = p.length > 1 ? p[1] : "";
                try {
                    switch (p[0]) {
                        case "create" -> client.send(MessageType.CREATE_ROOM, null);

                        case "join" -> client.send(MessageType.JOIN_ROOM, new RoomCodeData(rest));

                        case "use" -> {
                            String[] a = rest.split(" ");
                            AreaData target = a.length > 2
                                    ? new AreaData(Integer.parseInt(a[1]), Integer.parseInt(a[2]), 0, 0) : null;
                            client.send(MessageType.USE_ABILITY,
                                    new AbilityRequestData(AbilityType.valueOf(a[0]), target));
                        }

                        case "ready" -> client.send(MessageType.READY, new ReadyData(true));

                        case "open", "flag" -> {
                            String[] c = rest.split(" ");
                            int x = Integer.parseInt(c[0]), y = Integer.parseInt(c[1]);
                            if (p[0].equals("open")) client.send(MessageType.OPEN_CELL, new CellCoordsData(x, y));
                            else client.send(MessageType.PLACE_FLAG, new FlagData(x, y, true));
                        }

                        case "chat" -> client.send(MessageType.CHAT, new ChatMessageData(null, null, rest));

                        case "exit" -> { return; }

                        default -> System.out.println("Неизвестная команда");
                    }
                } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                    System.out.println("Нужно: " + p[0] + " x y");
                }
            }
        }
    }
}
