package dev.mccextensions.chatbridge;

import dev.mccextensions.api.Extension;
import dev.mccextensions.api.ExtensionContext;
import dev.mccextensions.api.ShutdownContext;
import dev.mccextensions.api.command.CommandCompletions;
import dev.mccextensions.api.command.CommandSpec;
import dev.mccextensions.api.command.TextBuilder;
import dev.mccextensions.api.command.TextComponent;
import dev.mccextensions.api.event.PlayerChatEvent;
import dev.mccextensions.api.event.PlayerJoinEvent;
import dev.mccextensions.api.event.PlayerLeaveEvent;
import dev.mccextensions.api.event.ServerBroadcastEvent;
import dev.mccextensions.api.rule.RuleCategoryTag;
import dev.mccextensions.api.rule.RuleDefinition;
import dev.mccextensions.api.rule.RuleHandle;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicLong;

public final class ChatBridgeExtension implements Extension {
    public static final String ORIGIN_TAG = "chatbridge";

    private ChatBridgeConfig config;
    private RuleHandle<Boolean> enabled;
    private RuleHandle<Boolean> relayJoinLeave;
    private RuleHandle<Boolean> relayBroadcasts;
    private final AtomicLong relayedCount = new AtomicLong();
    private ExtensionContext ctx;

    @Override
    public void onInitialize(ExtensionContext ctx) throws Exception {
        this.ctx = ctx;
        this.config = new ChatBridgeConfig(ctx.configDirectory());
        this.config.loadOrCreate();

        this.enabled = ctx.rules().register(RuleDefinition.bool("chatBridgeEnabled", false)
                .desc("Enables asynchronous ChatBridge relay to configured webhook endpoint")
                .categories(RuleCategoryTag.FEATURE)
                .tags("chatbridge")
                .build());

        this.relayJoinLeave = ctx.rules().register(RuleDefinition.bool("chatBridgeRelayJoinLeave", true)
                .desc("Relays player join and leave events over ChatBridge")
                .categories(RuleCategoryTag.FEATURE)
                .tags("chatbridge")
                .build());

        this.relayBroadcasts = ctx.rules().register(RuleDefinition.bool("chatBridgeRelayBroadcasts", true)
                .desc("Relays non-bridge server broadcasts (deaths, announcements) over ChatBridge")
                .categories(RuleCategoryTag.FEATURE)
                .tags("chatbridge")
                .build());

        ctx.commands().register(CommandSpec.builder("chatbridge")
                .usage("/chatbridge <status|reload|test>")
                .requiredOpLevel(2)
                .completer(c -> c.args().length <= 1
                        ? CommandCompletions.matchingPrefix(c.args().length == 0 ? "" : c.args()[0], "status", "reload", "test")
                        : Collections.<String>emptyList())
                .executor(c -> {
                    String sub = c.args().length == 0 ? "status" : c.args()[0];
                    if ("reload".equalsIgnoreCase(sub)) {
                        config.reload();
                        c.sender().sendMessage("[ChatBridge] Reloaded config (server=" + config.serverName() + ")");
                    } else if ("test".equalsIgnoreCase(sub)) {
                        relayAsync("[" + config.serverName() + "] Test message from " + c.sender().name());
                        c.sender().sendMessage("[ChatBridge] Queued test relay.");
                    } else {
                        c.sender().sendMessage(TextBuilder.create()
                                .append("[ChatBridge] ", TextComponent.Color.AQUA)
                                .append("enabled=" + enabled.get()
                                        + ", server=" + config.serverName()
                                        + ", webhookConfigured=" + !config.webhookUrl().isEmpty()
                                        + ", relayed=" + relayedCount.get(), TextComponent.Color.WHITE)
                                .build());
                    }
                })
                .build());

        ctx.events().subscribe(PlayerChatEvent.class, e -> {
            if (enabled.get()) {
                relayAsync("[" + config.serverName() + "] <" + e.playerName() + "> " + e.message());
            }
        });
        ctx.events().subscribe(PlayerJoinEvent.class, e -> {
            if (enabled.get() && relayJoinLeave.get()) {
                relayAsync("[" + config.serverName() + "] " + e.playerName() + " joined the game");
            }
        });
        ctx.events().subscribe(PlayerLeaveEvent.class, e -> {
            if (enabled.get() && relayJoinLeave.get()) {
                relayAsync("[" + config.serverName() + "] " + e.playerName() + " left the game");
            }
        });
        ctx.events().subscribe(ServerBroadcastEvent.class, e -> {
            if (enabled.get() && relayBroadcasts.get() && !ORIGIN_TAG.equals(e.originTag())) {
                relayAsync("[" + config.serverName() + "] " + e.plainText());
            }
        });
    }

    public void deliverInboundMessage(String source, String author, String text) {
        String safe = sanitize(text);
        if (safe.isEmpty()) return;
        ctx.server().runOnMainThread(() -> ctx.messages().broadcast(
                TextComponent.plain("[" + source + "] <" + author + "> " + safe),
                ORIGIN_TAG
        ));
    }

    public long relayedCount() {
        return relayedCount.get();
    }

    private void relayAsync(String message) {
        relayedCount.incrementAndGet();
        String urlStr = config.webhookUrl();
        if (urlStr == null || urlStr.isEmpty()) {
            return;
        }
        ctx.scheduler().runAsync(() -> postWebhook(urlStr, message));
    }

    private static void postWebhook(String urlStr, String content) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
            byte[] body = ("{\"content\":\"" + escaped + "\"}").getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body);
            }
            conn.getResponseCode();
            conn.disconnect();
        } catch (Exception ignored) {
        }
    }

    private static String sanitize(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length() && sb.length() < 256; i++) {
            char c = raw.charAt(i);
            if (c >= 32 && c != 127 && c != '\u00A7') {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    @Override
    public void onShutdown(ShutdownContext context) {
        // Scheduler tasks are cancelled automatically by MCCExtensionsRuntime
    }
}
