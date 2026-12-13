package com.domino2d.controller;

import com.domino2d.dao.GameStorageDao;
import com.domino2d.dao.ScoreDao;
import com.domino2d.exception.GameFileException;
import com.domino2d.exception.InvalidDominoMoveException;
import com.domino2d.exception.ScoreDatabaseException;
import com.domino2d.model.DominoEntity;
import com.domino2d.model.GameEngine;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.SwingWorker;

/**
 * Pola MVC dan Observer/DAO memisahkan logika permainan, akses data, serta pembaruan UI.
 * Pemisahan ini memudahkan pengujian logika game tanpa bergantung pada komponen Swing atau JDBC.
 * Selain itu, pembaruan tampilan melalui listener menjaga alur kontrol tetap terstruktur saat proses latar berjalan.
 * Kemungkinan nyata 1: layanan database MySQL mati atau koneksi terputus saat permainan berlangsung.
 * Kemungkinan nyata 2: aturan papan atau tampilan UI diubah pada masa depan tanpa merombak alur kontrol.
 */
public class GameController implements Runnable {
    private GameEngine engine;
    private final ScoreDao scoreDao = new ScoreDao();
    private final GameStorageDao storageDao = new GameStorageDao();
    private GameViewListener viewListener;

    private volatile boolean loopRunning = false;
    private volatile boolean paused = false;
    private long botWaitMillis = 0L;
    private Thread loopThread;

    public GameController(String playerName, int difficultyLevel) {
        this.engine = new GameEngine(playerName, difficultyLevel);
    }

    /**
     * Mendaftarkan listener tampilan untuk menerima notifikasi perubahan state permainan atau papan skor.
     */
    public void setViewListener(GameViewListener viewListener) {
        this.viewListener = viewListener;
    }

    public synchronized GameEngine getEngine() {
        return engine;
    }

    public synchronized boolean isPaused() {
        return paused;
    }

    public synchronized void togglePause() {
        paused = !paused;
        notifyView();
    }

    /**
     * Memulai thread game loop latar belakang secara aman jika belum berjalan.
     */
    public synchronized void startGameLoop() {
        if (loopRunning) {
            return;
        }
        loopRunning = true;
        loopThread = new Thread(this, "Domino2D-GameLoop");
        loopThread.setDaemon(true);
        loopThread.start();
    }

    /**
     * Menghentikan thread game loop secara aman saat aplikasi ditutup atau direset.
     */
    public synchronized void stopGameLoop() {
        loopRunning = false;
        if (loopThread != null) {
            loopThread.interrupt();
        }
    }

    @Override
    public void run() {
        final long tickMs = 60L;
        while (loopRunning) {
            try {
                Thread.sleep(tickMs);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }

            boolean shouldRefresh = false;
            boolean roundJustEnded = false;

            synchronized (this) {
                if (paused || engine.isRoundFinished()) {
                    continue;
                }
                if (!engine.isHumanTurn()) {
                    botWaitMillis += tickMs;
                    if (botWaitMillis >= 650L) {
                        botWaitMillis = 0L;
                        engine.stepBotTurn();
                        shouldRefresh = true;
                        roundJustEnded = engine.isRoundFinished();
                    }
                } else {
                    botWaitMillis = 0L;
                }
            }

            if (shouldRefresh) {
                notifyView();
            }
            if (roundJustEnded) {
                saveCurrentResultAsync();
            }
        }
    }

    public void startNewSession(String playerName, int difficultyLevel) {
        synchronized (this) {
            this.engine = new GameEngine(playerName, difficultyLevel);
            this.paused = false;
            this.botWaitMillis = 0L;
        }
        notifyView();
    }

    public void startNextRound() {
        synchronized (this) {
            engine.startNewRound();
            paused = false;
            botWaitMillis = 0L;
        }
        notifyView();
    }

    /**
     * Memproses langkah kartu pemain manusia ke sisi papan yang dipilih.
     */
    public void playHumanTile(DominoEntity tile, String side) {
        if (paused) {
            alertUser("Permainan Dijeda", "Lanjutkan permainan terlebih dahulu sebelum melangkah.", false);
            return;
        }
        boolean roundEnded;
        synchronized (this) {
            try {
                engine.playHumanMove(tile, side);
                botWaitMillis = 0L;
                roundEnded = engine.isRoundFinished();
            } catch (InvalidDominoMoveException ex) {
                alertUser("Langkah Tidak Valid", ex.getMessage(), true);
                return;
            }
        }
        notifyView();
        if (roundEnded) {
            saveCurrentResultAsync();
        }
    }

    /**
     * Mengambil satu kartu dari boneyard untuk pemain manusia bila giliran aktif.
     */
    public void drawForHuman() {
        if (paused) {
            alertUser("Permainan Dijeda", "Lanjutkan permainan terlebih dahulu sebelum mengambil kartu.", false);
            return;
        }
        boolean roundEnded;
        synchronized (this) {
            try {
                engine.drawTileForHuman();
                roundEnded = engine.isRoundFinished();
            } catch (InvalidDominoMoveException ex) {
                alertUser("Tidak Bisa Ambil Kartu", ex.getMessage(), true);
                return;
            }
        }
        notifyView();
        if (roundEnded) {
            saveCurrentResultAsync();
        }
    }

    public void saveGameToFile(File file) {
        GameEngine snapshot;
        synchronized (this) {
            snapshot = engine;
        }
        try {
            storageDao.saveGame(snapshot, file);
            alertUser("Simpan Berhasil", "Permainan berhasil disimpan ke " + file.getName() + ".", false);
        } catch (GameFileException ex) {
            alertUser("Gagal Menyimpan Berkas", ex.getMessage(), true);
        }
    }

    public void loadGameFromFile(File file) {
        try {
            GameEngine loaded = storageDao.loadGame(file);
            synchronized (this) {
                this.engine = loaded;
                this.paused = false;
                this.botWaitMillis = 0L;
            }
            notifyView();
            alertUser("Muat Berhasil", "Permainan berhasil dilanjutkan dari " + file.getName() + ".", false);
        } catch (GameFileException ex) {
            alertUser("Gagal Memuat Berkas", ex.getMessage(), true);
        }
    }

    /**
     * Mengekspor data papan skor ke berkas CSV secara asinkron dengan fallback ke skor sesi aktif.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void exportScoresToCsv(final File csvFile) {
        SwingWorker worker = new SwingWorker() {
            @Override
            protected Object doInBackground() throws Exception {
                Map scores;
                try {
                    scores = scoreDao.fetchTopScores(20);
                } catch (ScoreDatabaseException ex) {
                    scores = new LinkedHashMap(getEngine().getScoreSummary());
                }
                storageDao.exportScoresCsv(scores, csvFile);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    alertUser("Ekspor CSV Berhasil", "Papan skor diekspor ke " + csvFile.getName() + ".", false);
                } catch (Exception ex) {
                    alertUser("Gagal Ekspor CSV", "Terjadi kendala saat menulis berkas CSV: " + ex.getMessage(), true);
                }
            }
        };
        worker.execute();
    }

    /**
     * Memuat ulang papan skor dari basis data secara asinkron agar UI tidak membeku.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void refreshLeaderboardAsync() {
        SwingWorker worker = new SwingWorker() {
            @Override
            protected Object doInBackground() throws Exception {
                return scoreDao.fetchTopScores(10);
            }

            @Override
            protected void done() {
                try {
                    Map scores = (Map) get();
                    GameViewListener listener = viewListener;
                    if (listener != null) {
                        listener.onLeaderboardLoaded(scores);
                    }
                } catch (Exception ex) {
                    alertUser(
                            "Koneksi Database",
                            "Papan skor MySQL belum dapat diakses. Pastikan MySQL aktif dan database domino_2d_db sudah dibuat.",
                            true
                    );
                }
            }
        };
        worker.execute();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void saveCurrentResultAsync() {
        final String playerName;
        final int level;
        final int humanScore;
        final boolean humanWon;
        synchronized (this) {
            playerName = engine.getHumanPlayer().getName();
            level = engine.getDifficultyLevel();
            humanScore = engine.getHumanPlayer().getScore();
            humanWon = humanScore >= engine.getBotPlayer().getScore();
        }

        SwingWorker worker = new SwingWorker() {
            @Override
            protected Object doInBackground() throws Exception {
                scoreDao.saveScore(playerName, level, humanScore, humanWon);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshLeaderboardAsync();
                } catch (Exception ex) {
                    alertUser(
                            "Peringatan Penyimpanan Skor",
                            "Skor ronde ini belum tersimpan ke database (" + ex.getMessage() + "), namun permainan tetap berlanjut.",
                            false
                    );
                }
            }
        };
        worker.execute();
    }

    private void notifyView() {
        GameViewListener listener = this.viewListener;
        if (listener != null) {
            listener.onGameStateUpdated();
        }
    }

    private void alertUser(String title, String message, boolean isError) {
        GameViewListener listener = this.viewListener;
        if (listener != null) {
            listener.onUserAlert(title, message, isError);
        }
    }
}