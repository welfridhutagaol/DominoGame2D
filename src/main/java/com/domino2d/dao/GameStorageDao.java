package com.domino2d.dao;

import com.domino2d.exception.GameFileException;
import com.domino2d.model.GameEngine;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;

public class GameStorageDao {

    public void saveGame(GameEngine engine, File targetFile) throws GameFileException {
        if (engine == null || targetFile == null) {
            throw new GameFileException("Data permainan atau berkas tujuan tidak valid.", null);
        }
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(targetFile))) {
            oos.writeObject(engine);
        } catch (IOException ex) {
            throw new GameFileException("Gagal menyimpan permainan ke berkas " + targetFile.getName() + ".", ex);
        }
    }

    public GameEngine loadGame(File sourceFile) throws GameFileException {
        if (sourceFile == null || !sourceFile.exists()) {
            throw new GameFileException("Berkas simpanan permainan tidak ditemukan.", null);
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(sourceFile))) {
            Object data = ois.readObject();
            if (!(data instanceof GameEngine engine)) {
                throw new GameFileException("Format berkas simpanan tidak sesuai.", null);
            }
            return engine;
        } catch (IOException | ClassNotFoundException ex) {
            throw new GameFileException("Gagal memuat permainan dari berkas " + sourceFile.getName() + ".", ex);
        }
    }

    public void exportScoresCsv(Map<String, Integer> scores, File csvFile) throws GameFileException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(csvFile))) {
            writer.write("player_name,high_score");
            writer.newLine();
            for (Map.Entry<String, Integer> entry : scores.entrySet()) {
                writer.write(entry.getKey() + "," + entry.getValue());
                writer.newLine();
            }
        } catch (IOException ex) {
            throw new GameFileException("Gagal mengekspor skor ke berkas CSV.", ex);
        }
    }

    public Map<String, Integer> importScoresCsv(File csvFile) throws GameFileException {
        Map<String, Integer> imported = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(csvFile))) {
            String line = reader.readLine(); // melewati header
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] tokens = line.split(",");
                if (tokens.length >= 2) {
                    imported.put(tokens[0].trim(), Integer.parseInt(tokens[1].trim()));
                }
            }
        } catch (IOException | NumberFormatException ex) {
            throw new GameFileException("Gagal membaca data skor dari berkas CSV.", ex);
        }
        return imported;
    }
}