package minesweeper.server;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Журнал событий: консоль и файл server.log. Токены и расположение мин сюда не пишутся. */
final class EventLog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final PrintWriter FILE = open();

    private static PrintWriter open() {
        try {
            return new PrintWriter(new OutputStreamWriter(
                    new FileOutputStream("server.log", true), StandardCharsets.UTF_8), true);
        } catch (IOException e) {
            System.err.println("Не удалось открыть server.log: " + e.getMessage());
            return null;
        }
    }

    static synchronized void add(String text) {
        String line = LocalDateTime.now().format(TIME) + " " + text.replaceAll("\\p{Cntrl}", " ");
        System.out.println(line);
        if (FILE != null) FILE.println(line);
    }
}
