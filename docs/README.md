# ChatBridge Documentation

- **Carpet Rules**:
  - `chatBridgeEnabled` (boolean, default `false`) — enable/disable outbound relay
  - `chatBridgeRelayJoinLeave` (boolean, default `true`) — relay join/leave events
  - `chatBridgeRelayBroadcasts` (boolean, default `true`) — relay server broadcasts (excluding bridge-origin messages)
- **Commands**:
  - `/chatbridge status` (OP 2) — display current status and relayed count
  - `/chatbridge reload` (OP 2) — reload `mccextensions/config/chatbridge.properties`
  - `/chatbridge test` (OP 2) — queue a test webhook payload
- **Config (`mccextensions/config/chatbridge.properties`)**:
  - `serverName` — prefix tag for outbound messages
  - `webhookUrl` — Discord/HTTP JSON webhook endpoint
