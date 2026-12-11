<div align="center">

# MCCExtensions-ChatBridge

**Bi-directional Minecraft chat, join/leave, and broadcast relay extension for MCCExtensions (Kisde-Carpet 1.12.2).**

</div>

---

## Features

- Real `/carpet` rules: `chatBridgeEnabled`, `chatBridgeRelayJoinLeave`, `chatBridgeRelayBroadcasts`
- OP command: `/chatbridge status|reload|test`
- Asynchronous HTTP webhook relay off `"Server thread"` with echo-loop suppression and inbound character sanitization
- Isolated config at `mccextensions/config/chatbridge.properties`

## Installation

Download `chatbridge-<version>.jar` from [Releases](https://github.com/froyln/MCCExtensions-ChatBridge/releases), copy it into `mccextensions/extensions/`, and restart the server.

## License

[MIT License](LICENSE)
