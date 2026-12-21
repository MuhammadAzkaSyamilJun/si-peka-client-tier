package com.sipeka.client.api;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.swing.SwingUtilities;
import java.net.URI;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Klien WebSocket untuk menerima broadcast realtime dari si-peka-realtime-server
 * (default ws://127.0.0.1:3000) dan meneruskannya ke EDT Swing.
 */
public final class RealtimeClient {
    public static final String DEFAULT_WS_URL = "ws://127.0.0.1:3000";
    private static final Logger LOGGER = Logger.getLogger(RealtimeClient.class.getName());

    private final String wsUrl;
    private final Consumer<String> onEvent;
    private final Consumer<Boolean> onStatusChanged;
    private WebSocketClient client;

    public RealtimeClient(Consumer<String> onEvent) {
        this(System.getProperty("sipeka.ws.url", DEFAULT_WS_URL), onEvent, null);
    }

    public RealtimeClient(Consumer<String> onEvent, Consumer<Boolean> onStatusChanged) {
        this(System.getProperty("sipeka.ws.url", DEFAULT_WS_URL), onEvent, onStatusChanged);
    }

    public RealtimeClient(String wsUrl, Consumer<String> onEvent) {
        this(wsUrl, onEvent, null);
    }

    public RealtimeClient(String wsUrl, Consumer<String> onEvent, Consumer<Boolean> onStatusChanged) {
        this.wsUrl = wsUrl;
        this.onEvent = onEvent;
        this.onStatusChanged = onStatusChanged;
    }

    private void notifyStatus(boolean connected) {
        if (onStatusChanged != null) {
            SwingUtilities.invokeLater(() -> onStatusChanged.accept(connected));
        }
    }

    public void start() {
        try {
            client = new WebSocketClient(URI.create(wsUrl)) {
                @Override
                public void onOpen(ServerHandshake handshake) {
                    notifyStatus(true);
                    try {
                        send("ping");
                    } catch (Exception ex) {
                        LOGGER.log(Level.FINE, "Gagal mengirim ping WebSocket: {0}", ex.getMessage());
                    }
                }

                @Override
                public void onMessage(String message) {
                    try {
                        JsonObject obj = JsonParser.parseString(message).getAsJsonObject();
                        if (obj.has("event")) {
                            String evt = obj.get("event").getAsString();
                            if (!"CONNECTED".equals(evt) && !"PONG".equals(evt)) {
                                SwingUtilities.invokeLater(() -> onEvent.accept(evt));
                            }
                        }
                    } catch (Exception ex) {
                        LOGGER.log(Level.FINE, "Pesan WebSocket non-JSON diabaikan: {0}", ex.getMessage());
                    }
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    LOGGER.log(Level.FINE, "WebSocket ditutup: {0}", reason);
                    notifyStatus(false);
                }

                @Override
                public void onError(Exception ex) {
                    LOGGER.log(Level.FINE, "WebSocket tidak tersedia: {0}", ex.getMessage());
                    notifyStatus(false);
                }
            };
            client.connect();
        } catch (Exception ex) {
            LOGGER.log(Level.FINE, "Gagal inisialisasi WebSocket: {0}", ex.getMessage());
            notifyStatus(false);
        }
    }

    public void stop() {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ex) {
                LOGGER.log(Level.FINE, "Error saat menutup WebSocket: {0}", ex.getMessage());
            }
            client = null;
        }
    }
}
