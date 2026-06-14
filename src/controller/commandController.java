package controller;

import model.StorageService;

public class commandController {
    private final StorageService storage;

    public commandController(StorageService storage) {
        this.storage = storage;
    }

    public String process(String input) {
        if (input == null || input.isBlank()) return "ERR empty command";

        String[] parts = input.trim().split("\\s+");
        String cmd = parts[0].toUpperCase();

        try {
            switch (cmd) {
                case "SET":
                    if (parts.length < 3) return "ERR wrong number of arguments for 'SET'";
                    String key = parts[1];
                    String value = parts[2];
                    Long ttl = null;
                    if (parts.length >= 4) {
                        try {
                            ttl = Long.parseLong(parts[3]);
                        } catch (NumberFormatException e) {
                            return "ERR value is not an integer or out of range";
                        }
                    }
                    return storage.set(key, value, ttl);

                case "GET":
                    if (parts.length != 2) return "ERR wrong number of arguments for 'GET'";
                    return storage.get(parts[1]);

                case "DEL":
                    if (parts.length != 2) return "ERR wrong number of arguments for 'DEL'";
                    return storage.delete(parts[1]);

                default:
                    return "ERR unknown command '" + cmd + "'";
            }
        } catch (Exception e) {
            return "ERR internal server error: " + e.getMessage();
        }
    }
}