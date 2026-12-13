package com.domino2d.dao;

import com.domino2d.exception.ScoreDatabaseException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ScoreDao {
    private static final String JDBC_URL =
            "jdbc:mysql://localhost:3306/domino_2d_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "";

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD);
    }

    /**
     * Menyimpan skor pertandingan ke tabel score_board dan memperbarui rekor tertinggi di player_profiles.
     */
    public void saveScore(String playerName, int difficultyLevel, int score, boolean won)
            throws ScoreDatabaseException {
        String insertScoreSql =
                "INSERT INTO score_board (player_name, difficulty_level, score) VALUES (?, ?, ?)";
        String upsertProfileSql =
                "INSERT INTO player_profiles (player_name, high_score, games_won) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "high_score = GREATEST(high_score, VALUES(high_score)), "
                + "games_won = games_won + VALUES(games_won)";

        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psScore = conn.prepareStatement(insertScoreSql);
                 PreparedStatement psProfile = conn.prepareStatement(upsertProfileSql)) {

                psScore.setString(1, playerName);
                psScore.setInt(2, difficultyLevel);
                psScore.setInt(3, score);
                psScore.executeUpdate();

                psProfile.setString(1, playerName);
                psProfile.setInt(2, score);
                psProfile.setInt(3, won ? 1 : 0);
                psProfile.executeUpdate();

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw new ScoreDatabaseException("Gagal menyimpan skor pertandingan ke database.", ex);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new ScoreDatabaseException(
                    "Tidak dapat terhubung ke MySQL. Pastikan layanan MySQL aktif dan database domino_2d_db tersedia.",
                    ex
            );
        }
    }

    /**
     * Mengambil daftar peringkat pemain dengan skor tertinggi dari MySQL.
     */
    public Map<String, Integer> fetchTopScores(int limit) throws ScoreDatabaseException {
        Map<String, Integer> topScores = new LinkedHashMap<>();
        String sql = "SELECT player_name, high_score FROM player_profiles ORDER BY high_score DESC, games_won DESC LIMIT ?";

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    topScores.put(rs.getString("player_name"), rs.getInt("high_score"));
                }
            }
        } catch (SQLException ex) {
            throw new ScoreDatabaseException("Gagal memuat papan skor dari database.", ex);
        }
        return topScores;
    }
}