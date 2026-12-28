package minesweeper.client;
import minesweeper.protocol.ProtocolMessage;

/** Вызывается из сетевого потока: в Swing оборачивать в SwingUtilities.invokeLater */
public interface MessageListener {
    void onMessage(ProtocolMessage message);
    void onDisconnected();
}
