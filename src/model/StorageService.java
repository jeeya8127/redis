package model;

import java.io.*;
import java.util.concurrent.*;

public class StorageService {
    private final ConcurrentHashMap<String, DataEntry> store = new ConcurrentHashMap<>();
    private final String AOF_FILE = "appendonly.aof";

    public StorageService() {
        loadFromDisk();
        startCleanupThread();
    }

    public String set(String key, String value, Long ttlSeconds) {
        long expiryTime = (ttlSeconds != null) ? System.currentTimeMillis() + (ttlSeconds * 1000) : -1;
        store.put(key, new DataEntry(value, expiryTime));
        String logEntry = "SET " + key + " " + value + (ttlSeconds != null ? " " + ttlSeconds : "");
        saveToLog(logEntry);
        return "OK";
    }

    public String get(String key) {
        DataEntry entry = store.get(key);
        if (entry == null || entry.isExpired()) {
            if (entry != null) store.remove(key);
            return "(nil)";
        }
        return entry.getValue();
    }

    public String delete(String key) {
        if (store.containsKey(key)) {
            store.remove(key);
            saveToLog("DEL " + key);
            return "OK";
        }
        return "(nil)";
    }

    private synchronized void saveToLog(String command) {
        try (PrintWriter out = new PrintWriter(new BufferedWriter(new FileWriter(AOF_FILE, true)))) {
            out.println(command);
        } catch (IOException e) {
            System.err.println("AOF Write Error: " + e.getMessage());
        }
    }

    private void loadFromDisk() {
        File file = new File(AOF_FILE);
        if (!file.exists()) return;

        System.out.println("[STORAGE] Recovering data from AOF file...");
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split("\\s+");
                if (p.length < 2) continue;
                
                String cmd = p[0].toUpperCase();
                if (cmd.equals("SET")) {
                    String key = p[1];
                    String val = p[2];
                    Long ttl = (p.length == 4) ? Long.parseLong(p[3]) : null;
                    
                    long expiry = (ttl != null) ? System.currentTimeMillis() + (ttl * 1000) : -1;
                    store.put(key, new DataEntry(val, expiry));
                } else if (cmd.equals("DEL")) {
                    store.remove(p[1]);
                }
            }
        } catch (IOException e) {
            System.err.println("AOF Recovery Error: " + e.getMessage());
        }
    }

    private void startCleanupThread() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            int initialSize = store.size();
            store.entrySet().removeIf(entry -> entry.getValue().isExpired());
            int finalSize = store.size();
            
            if (initialSize != finalSize) {
                System.out.println("[CLEANUP] Removed " + (initialSize - finalSize) + " expired keys.");
            }
        }, 10, 10, TimeUnit.SECONDS);
    }
}