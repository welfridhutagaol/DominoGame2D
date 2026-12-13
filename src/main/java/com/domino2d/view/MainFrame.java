package com.domino2d.view;

import com.domino2d.controller.GameController;
import com.domino2d.controller.GameViewListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Jendela utama aplikasi Domino 2D dengan landing page sebelum masuk ke papan permainan.
 */
public class MainFrame extends JFrame implements GameViewListener {
    private static final String CARD_LANDING = "LANDING";
    private static final String CARD_GAME = "GAME";

    private final GameController controller;
    private final GameBoardPanel boardPanel;
    private final LandingPagePanel landingPagePanel;

    private final CardLayout rootCardLayout;
    private final JPanel rootPanel;
    private final JPanel gameScreenPanel;

    private final JTextField nameField;
    private final JComboBox<String> difficultyCombo;
    private final JButton pauseButton;
    private final DefaultTableModel scoreTableModel;
    private final JLabel statusLabel;

    public MainFrame() {
        super("Domino 2D - MVC Swing & Java2D");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        String defaultName = "wahyu";
        int defaultLevel = 2;

        this.controller = new GameController(defaultName, defaultLevel);
        this.boardPanel = new GameBoardPanel(this.controller);
        this.controller.setViewListener(this);

        // Inisialisasi kontrol UI sebelum listener landingPagePanel dipasang
        nameField = new JTextField(defaultName, 12);
        difficultyCombo = new JComboBox<>(new String[]{
            "Level 1 (Santai)",
            "Level 2 (Strategis)",
            "Level 3 (Agresif)"
        });
        difficultyCombo.setSelectedIndex(defaultLevel - 1);
        statusLabel = new JLabel("Masukkan nama dan level pada halaman awal untuk memulai.");

        setJMenuBar(buildMenuBar());

        rootCardLayout = new CardLayout();
        rootPanel = new JPanel(rootCardLayout);

        landingPagePanel = new LandingPagePanel(defaultName, defaultLevel);
        landingPagePanel.setStartGameListener((playerName, level) -> {
            nameField.setText(playerName);
            difficultyCombo.setSelectedIndex(Math.max(0, Math.min(2, level - 1)));
            controller.startNewSession(playerName, level);
            statusLabel.setText("Sesi baru dimulai untuk " + playerName + " (Level " + level + ").");
            showGameScreen();
        });

        gameScreenPanel = new JPanel(new BorderLayout(8, 8));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JButton backToLandingBtn = new JButton("Halaman Awal");
        JButton newSessionBtn = new JButton("Sesi Baru");
        JButton newRoundBtn = new JButton("Ronde Baru");
        JButton drawBtn = new JButton("Ambil Kartu");
        pauseButton = new JButton("Jeda");

        topBar.add(backToLandingBtn);
        topBar.add(new JLabel("Nama:"));
        topBar.add(nameField);
        topBar.add(new JLabel("Kesulitan:"));
        topBar.add(difficultyCombo);
        topBar.add(newSessionBtn);
        topBar.add(newRoundBtn);
        topBar.add(drawBtn);
        topBar.add(pauseButton);

        gameScreenPanel.add(topBar, BorderLayout.NORTH);
        gameScreenPanel.add(boardPanel, BorderLayout.CENTER);

        JPanel rightPanel = new JPanel(new BorderLayout(4, 4));
        rightPanel.setPreferredSize(new Dimension(260, 0));
        scoreTableModel = new DefaultTableModel(new Object[]{"Peringkat", "Pemain", "Skor"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable scoreTable = new JTable(scoreTableModel);
        JButton refreshScoreBtn = new JButton("Muat Ulang Skor");

        rightPanel.add(new JLabel("Papan Skor (MySQL)"), BorderLayout.NORTH);
        rightPanel.add(new JScrollPane(scoreTable), BorderLayout.CENTER);
        rightPanel.add(refreshScoreBtn, BorderLayout.SOUTH);
        gameScreenPanel.add(rightPanel, BorderLayout.EAST);

        gameScreenPanel.add(statusLabel, BorderLayout.SOUTH);

        rootPanel.add(landingPagePanel, CARD_LANDING);
        rootPanel.add(gameScreenPanel, CARD_GAME);
        add(rootPanel, BorderLayout.CENTER);

        rootCardLayout.show(rootPanel, CARD_LANDING);

        backToLandingBtn.addActionListener(e -> {
            landingPagePanel.syncInputs(nameField.getText(), difficultyCombo.getSelectedIndex() + 1);
            rootCardLayout.show(rootPanel, CARD_LANDING);
        });

        newSessionBtn.addActionListener(e -> {
            String playerName = nameField.getText().trim();
            if (playerName.isEmpty()) {
                playerName = "Pemain 1";
            }
            int level = difficultyCombo.getSelectedIndex() + 1;
            controller.startNewSession(playerName, level);
            statusLabel.setText("Sesi baru dimulai untuk " + playerName + ".");
        });

        newRoundBtn.addActionListener(e -> {
            controller.startNextRound();
            statusLabel.setText("Ronde baru dimulai.");
        });

        drawBtn.addActionListener(e -> controller.drawForHuman());

        pauseButton.addActionListener(e -> {
            controller.togglePause();
            pauseButton.setText(controller.isPaused() ? "Lanjut" : "Jeda");
        });

        refreshScoreBtn.addActionListener(e -> controller.refreshLeaderboardAsync());

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                controller.stopGameLoop();
            }
        });

        controller.startGameLoop();
        controller.refreshLeaderboardAsync();
    }

    private void showGameScreen() {
        rootCardLayout.show(rootPanel, CARD_GAME);
        boardPanel.repaint();
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("Berkas");

        JMenuItem landingItem = new JMenuItem("Kembali ke Halaman Awal");
        JMenuItem saveItem = new JMenuItem("Simpan Permainan...");
        JMenuItem loadItem = new JMenuItem("Muat Permainan...");
        JMenuItem exportCsvItem = new JMenuItem("Ekspor Skor CSV...");

        landingItem.addActionListener(e -> {
            landingPagePanel.syncInputs(nameField.getText(), difficultyCombo.getSelectedIndex() + 1);
            rootCardLayout.show(rootPanel, CARD_LANDING);
        });

        saveItem.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File selected = chooser.getSelectedFile();
                controller.saveGameToFile(selected);
            }
        });

        loadItem.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File selected = chooser.getSelectedFile();
                controller.loadGameFromFile(selected);
                showGameScreen();
            }
        });

        exportCsvItem.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File selected = chooser.getSelectedFile();
                controller.exportScoresToCsv(selected);
            }
        });

        fileMenu.add(landingItem);
        fileMenu.addSeparator();
        fileMenu.add(saveItem);
        fileMenu.add(loadItem);
        fileMenu.addSeparator();
        fileMenu.add(exportCsvItem);
        menuBar.add(fileMenu);
        return menuBar;
    }

    @Override
    public void onGameStateUpdated() {
        SwingUtilities.invokeLater(() -> {
            boardPanel.repaint();
            boolean finished = controller.getEngine().isRoundFinished();
            boolean humanTurn = controller.getEngine().isHumanTurn();
            if (finished) {
                statusLabel.setText("Ronde selesai. Klik 'Ronde Baru' untuk melanjutkan.");
            } else if (controller.isPaused()) {
                statusLabel.setText("Permainan dijeda.");
            } else if (humanTurn) {
                statusLabel.setText("Giliran kamu: geser kartu ke zona KIRI atau KANAN.");
            } else {
                statusLabel.setText("Giliran lawan sedang berjalan...");
            }
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onLeaderboardLoaded(Map scores) {
        SwingUtilities.invokeLater(() -> {
            scoreTableModel.setRowCount(0);
            if (scores == null) {
                return;
            }
            int rank = 1;
            for (Object entryObj : scores.entrySet()) {
                Map.Entry entry = (Map.Entry) entryObj;
                scoreTableModel.addRow(new Object[]{rank++, entry.getKey(), entry.getValue()});
            }
        });
    }

    @Override
    public void onUserAlert(String title, String message, boolean isError) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText(message);
            JOptionPane.showMessageDialog(
                    this,
                    message,
                    title,
                    isError ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE
            );
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}