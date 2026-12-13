package com.domino2d.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Halaman pembuka (landing page) Domino 2D untuk memasukkan nama pemain
 * dan memilih level kesulitan sebelum masuk ke papan permainan.
 */
public class LandingPagePanel extends JPanel {

    public interface StartGameListener {
        void onStartGame(String playerName, int difficultyLevel);
    }

    private final JTextField nameField;
    private final JComboBox<String> levelCombo;
    private final JButton startButton;
    private final Image logoImage;
    private StartGameListener startListener;

    public LandingPagePanel(String initialName, int initialLevel) {
        this.logoImage = loadLogoImage();

        setOpaque(true);
        setLayout(new GridBagLayout());

        JPanel cardPanel = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(10, 48, 26, 240));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                g2.setColor(new Color(214, 178, 82));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 22, 22);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        cardPanel.setOpaque(false);
        cardPanel.setPreferredSize(new Dimension(460, 470));
        cardPanel.setBorder(BorderFactory.createEmptyBorder(18, 28, 22, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JPanel logoBanner = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                int w = getWidth();
                int h = getHeight();

                if (logoImage != null) {
                    int imgW = logoImage.getWidth(this);
                    int imgH = logoImage.getHeight(this);
                    if (imgW > 0 && imgH > 0) {
                        double scale = Math.min((double) (w - 16) / imgW, (double) (h - 8) / imgH);
                        int drawW = Math.max(1, (int) Math.round(imgW * scale));
                        int drawH = Math.max(1, (int) Math.round(imgH * scale));
                        int dx = (w - drawW) / 2;
                        int dy = (h - drawH) / 2;
                        g2.drawImage(logoImage, dx, dy, drawW, drawH, this);
                        g2.dispose();
                        return;
                    }
                }

                // Fallback visual bila file logo belum ditemukan
                g2.setColor(new Color(252, 226, 128));
                g2.setFont(new Font("SansSerif", Font.BOLD, 26));
                String fallback = "DOMINO ARENA";
                int tw = g2.getFontMetrics().stringWidth(fallback);
                g2.drawString(fallback, (w - tw) / 2, h / 2 + 8);
                g2.dispose();
            }
        };
        logoBanner.setOpaque(false);
        logoBanner.setPreferredSize(new Dimension(0, 175));
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 8, 0);
        cardPanel.add(logoBanner, gbc);

        JLabel subtitleLabel = new JLabel("4 Pemain • Geser Kartu ke Kiri / Kanan", SwingConstants.CENTER);
        subtitleLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        subtitleLabel.setForeground(new Color(215, 236, 222));
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 14, 0);
        cardPanel.add(subtitleLabel, gbc);

        JLabel nameLabel = new JLabel("Nama Pemain");
        nameLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        nameLabel.setForeground(new Color(245, 248, 242));
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        cardPanel.add(nameLabel, gbc);

        String safeName = (initialName == null || initialName.trim().isEmpty()) ? "wahyu" : initialName.trim();
        nameField = new JTextField(safeName);
        nameField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        nameField.setPreferredSize(new Dimension(0, 36));
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 12, 0);
        cardPanel.add(nameField, gbc);

        JLabel levelLabel = new JLabel("Pilih Level Permainan");
        levelLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        levelLabel.setForeground(new Color(245, 248, 242));
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 5, 0);
        cardPanel.add(levelLabel, gbc);

        levelCombo = new JComboBox<>(new String[]{
            "Level 1 (Santai)",
            "Level 2 (Strategis)",
            "Level 3 (Agresif)"
        });
        int safeIdx = Math.max(0, Math.min(2, initialLevel - 1));
        levelCombo.setSelectedIndex(safeIdx);
        levelCombo.setFont(new Font("SansSerif", Font.PLAIN, 14));
        levelCombo.setPreferredSize(new Dimension(0, 36));
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 18, 0);
        cardPanel.add(levelCombo, gbc);

        startButton = new JButton("Mulai Permainan");
        startButton.setFont(new Font("SansSerif", Font.BOLD, 15));
        startButton.setBackground(new Color(214, 178, 82));
        startButton.setForeground(new Color(20, 34, 24));
        startButton.setFocusPainted(false);
        startButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        startButton.setPreferredSize(new Dimension(0, 42));
        startButton.addActionListener(e -> triggerStart());
        nameField.addActionListener(e -> triggerStart());

        gbc.gridy = 6;
        gbc.insets = new Insets(2, 0, 0, 0);
        cardPanel.add(startButton, gbc);

        add(cardPanel);
    }

    private Image loadLogoImage() {
        String[] classpathCandidates = {
            "/images/logo-domino-arena.png",
            "/Logo Domino Arena Bermahkota Gaya Kasino.png",
            "/logo.png"
        };
        for (String path : classpathCandidates) {
            URL url = getClass().getResource(path);
            if (url != null) {
                try {
                    Image img = ImageIO.read(url);
                    if (img != null) {
                        return img;
                    }
                } catch (IOException ignored) {
                    Image fallbackIcon = new ImageIcon(url).getImage();
                    if (fallbackIcon != null) {
                        return fallbackIcon;
                    }
                }
            }
        }

        String userHome = System.getProperty("user.home", "");
        File[] fileCandidates = {
            new File("src/main/resources/images/logo-domino-arena.png"),
            new File(userHome, "Downloads/Logo Domino Arena Bermahkota Gaya Kasino.png"),
            new File(userHome, "Pictures/Logo Domino Arena Bermahkota Gaya Kasino.png")
        };
        for (File f : fileCandidates) {
            if (f.exists() && f.isFile()) {
                try {
                    Image img = ImageIO.read(f);
                    if (img != null) {
                        return img;
                    }
                } catch (IOException ignored) {
                    // Coba kandidat berikutnya
                }
            }
        }
        return null;
    }

    public void setStartGameListener(StartGameListener listener) {
        this.startListener = listener;
    }

    public void syncInputs(String playerName, int difficultyLevel) {
        if (playerName != null && !playerName.trim().isEmpty()) {
            nameField.setText(playerName.trim());
        }
        levelCombo.setSelectedIndex(Math.max(0, Math.min(2, difficultyLevel - 1)));
    }

    private void triggerStart() {
        String playerName = nameField.getText().trim();
        if (playerName.isEmpty()) {
            playerName = "Pemain 1";
        }
        int level = levelCombo.getSelectedIndex() + 1;
        if (startListener != null) {
            startListener.onStartGame(playerName, level);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        GradientPaint bg = new GradientPaint(0, 0, new Color(18, 88, 48), 0, h, new Color(7, 42, 22));
        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(204, 168, 72));
        g2.setStroke(new BasicStroke(4f));
        g2.drawRect(8, 8, w - 16, h - 16);
        g2.dispose();
    }
}