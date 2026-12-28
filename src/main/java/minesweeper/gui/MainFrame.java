package minesweeper.gui;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Dimension;

public class MainFrame extends JFrame {
    public static final String MENU = "MENU";
    public static final String LOBBY = "LOBBY";
    public static final String GAME = "GAME";
    public static final String RESULT = "RESULT";

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final MenuPanel menuPanel;
    private final LobbyPanel lobbyPanel;
    private final GamePanel gamePanel;

    public MainFrame(MenuActions menuActions, LobbyActions lobbyActions, GameActions gameActions) {
        super("MineRush");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        menuPanel = new MenuPanel(menuActions);
        lobbyPanel = new LobbyPanel(lobbyActions);
        gamePanel = new GamePanel(gameActions);
        root.add(menuPanel, MENU);
        root.add(lobbyPanel, LOBBY);
        root.add(gamePanel, GAME);
        setContentPane(root);

        setMinimumSize(new Dimension(900, 700));
        setSize(1100, 800);
        setLocationRelativeTo(null);
        showMenu();
    }

    public GamePanel getGamePanel() {
        return gamePanel;
    }

    public void addScreen(String name, JPanel panel) {
        root.add(panel, name);
    }

    public void showScreen(String name) {
        cards.show(root, name);
    }

    public void showMenu() {
        showScreen(MENU);
    }

    public void showLobby() {
        showScreen(LOBBY);
    }

    public void showGame() {
        showScreen(GAME);
    }

    public MenuPanel getMenuPanel() {
        return menuPanel;
    }

    public LobbyPanel getLobbyPanel() {
        return lobbyPanel;
    }
}