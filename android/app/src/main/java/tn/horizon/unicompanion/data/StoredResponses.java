package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import tn.horizon.unicompanion.data.demo.CompanionDb;

/** JSON in the response_cache table of CompanionDb; documents as files in the app's cache. */
public final class StoredResponses implements ResponseCache {
    private final CompanionDb database;
    private final File root;

    public StoredResponses(Context context, CompanionDb database) {
        this.database = database;
        this.root = new File(context.getCacheDir(), "documents");
    }

    @Override
    public void put(String account, String key, String json) {
        database.putResponse(account, key, json);
    }

    @Override
    public String get(String account, String key) {
        return database.response(account, key);
    }

    @Override
    public void putBytes(String account, String key, byte[] bytes) {
        File file = file(account, key);
        File directory = file.getParentFile();
        if (directory == null || (!directory.exists() && !directory.mkdirs())) {
            return;
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
        } catch (IOException ignored) {
            // A document that can't be saved is simply not available offline.
            file.delete();
        }
    }

    @Override
    public byte[] getBytes(String account, String key) {
        File file = file(account, key);
        if (!file.exists()) {
            return null;
        }
        try (FileInputStream in = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16384];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public void clear(String account) {
        database.clearResponses(account);
        File[] files = new File(root, hash(account)).listFiles();
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
    }

    private File file(String account, String key) {
        return new File(new File(root, hash(account)), hash(key));
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                hex.append(String.format("%02x", digest[i]));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
