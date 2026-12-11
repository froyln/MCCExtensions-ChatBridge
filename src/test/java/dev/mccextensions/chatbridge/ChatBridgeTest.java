package dev.mccextensions.chatbridge;

import dev.mccextensions.api.ExtensionMetadata;
import dev.mccextensions.api.event.PlayerChatEvent;
import dev.mccextensions.api.event.ServerBroadcastEvent;
import dev.mccextensions.testkit.MockServerHarness;
import dev.mccextensions.testkit.TestCommandSender;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.UUID;

import static org.junit.Assert.*;

public class ChatBridgeTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void relaysChatAndSuppressesBridgeOriginEchoLoops() throws Exception {
        MockServerHarness harness = new MockServerHarness(tmp.newFolder().toPath());
        harness.putSavedCarpetConf("chatBridgeEnabled", "true");

        ExtensionMetadata meta = ExtensionMetadata.parse("{"
                + "\"schemaVersion\":1,\"id\":\"chatbridge\",\"name\":\"ChatBridge\",\"version\":\"1.0.0\","
                + "\"javaVersion\":8,\"entrypoint\":\"dev.mccextensions.chatbridge.ChatBridgeExtension\",\"apiVersion\":\"^1.0.0\"}");
        ChatBridgeExtension ext = new ChatBridgeExtension();
        harness.loadExtension(ext, meta);

        harness.fireEvent(new PlayerChatEvent("Steve", UUID.randomUUID(), "hello world"));
        assertEquals(1L, ext.relayedCount());

        // Echo-loop guard: broadcasts tagged with ChatBridge's originTag are NOT re-relayed
        harness.fireEvent(new ServerBroadcastEvent("[Discord] <Alex> hi", false, ChatBridgeExtension.ORIGIN_TAG));
        assertEquals(1L, ext.relayedCount());

        // Inbound relay sanitizes illegal chars and broadcasts on main thread
        ext.deliverInboundMessage("Discord", "Alex", "hello\u00A7c there");
        assertEquals(1, harness.broadcasts().size());
        assertEquals("[Discord] <Alex> helloc there", harness.broadcasts().get(0));

        TestCommandSender op = TestCommandSender.player("Steve", 2);
        harness.executeCommand(op, "/chatbridge status");
        assertTrue(op.plainMessages().get(0).contains("enabled=true"));
    }
}
