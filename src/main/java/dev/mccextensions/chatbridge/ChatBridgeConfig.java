package dev.mccextensions.chatbridge;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ChatBridgeConfig {
    private final Path file;
    private volatile String serverName = "Kisde-1.12.2";
    private volatile String webhookUrl = "";

    public ChatBridgeConfig(Path configDir) {
        this.file = configDir.resolve("chatbridge.properties");
    }

    public void loadOrCreate() throws IOException {
        if (!Files.isRegularFile(file)) {
            Files.createDirectories(file.getParent());
            Properties defaults = new Properties();
            defaults.setProperty("serverName", serverName);
            defaults.setProperty("webhookUrl", "");
            try (OutputStreamWriter w = new OutputStreamWriter(Files.newOutputStream(file), StandardCharsets.UTF_8)) {
                defaults.store(w, "ChatBridge configuration (keep webhook URLs/tokens here, never in carpet.conf)");
            }
            return;
        }
        reload();
    }

    public void reload() throws IOException {
        Properties props = new Properties();
        try (InputStreamReader r = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
            props.load(r);
        }
        this.serverName = props.getProperty("serverName", "Kisde-1.12.2");
        this.webhookUrl = props.getProperty("webhookUrl", "").trim();
    }

    public String serverName() { return serverName; }
    public String webhookUrl() { return webhookUrl; }
}
