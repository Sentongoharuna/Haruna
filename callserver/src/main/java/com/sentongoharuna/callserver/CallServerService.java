package com.sentongoharuna.callserver;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;
import org.json.JSONObject;
import java.net.InetSocketAddress;
import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A manually started LAN signalling relay. This service never handles call audio. */
public final class CallServerService extends Service {
    static final String START = "com.sentongoharuna.callserver.START";
    static final String STOP = "com.sentongoharuna.callserver.STOP";
    static volatile boolean running = false;
    static volatile String pairingKey = "";
    static volatile int connected = 0;
    static volatile String error = "";
    private Relay relay;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSelf(); return START_NOT_STICKY;
        }
        if (running) return START_NOT_STICKY;
        byte[] secret = new byte[24];
        new SecureRandom().nextBytes(secret);
        pairingKey = android.util.Base64.encodeToString(secret,
            android.util.Base64.URL_SAFE | android.util.Base64.NO_PADDING | android.util.Base64.NO_WRAP);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("du_server", "DU Call Server", NotificationManager.IMPORTANCE_LOW));
        Intent stop = new Intent(this, CallServerService.class).setAction(STOP);
        PendingIntent stopIntent = PendingIntent.getService(this, 1, stop,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this, "du_server")
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle("DU Call Server · LAN preview")
            .setContentText("Signalling only · tap Stop to end")
            .setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent).build();
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(9, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        else startForeground(9, notification);
        try {
            relay = new Relay(); relay.start(); error = "";
        } catch (Exception ex) {
            error = "Could not open LAN port 8765"; stopSelf();
        }
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        running = false; pairingKey = ""; connected = 0;
        if (relay != null) try { relay.stop(1000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }

    private static final class Relay extends WebSocketServer {
        private final Map<WebSocket, String> peers = new ConcurrentHashMap<>();
        Relay() { super(new InetSocketAddress("0.0.0.0", 8765)); setConnectionLostTimeout(30); }
        @Override public void onOpen(WebSocket socket, ClientHandshake handshake) {
            if (!handshake.getResourceDescriptor().equals("/v1/call") ||
                !handshake.getFieldValue("Authorization").equals("Bearer " + pairingKey) ||
                peers.size() >= 4) { socket.close(1008, "Pairing required"); return; }
            byte[] id = new byte[8]; new SecureRandom().nextBytes(id);
            peers.put(socket, android.util.Base64.encodeToString(id,
                android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP));
            connected = peers.size();
        }
        @Override public void onMessage(WebSocket socket, String text) {
            String sender = peers.get(socket);
            if (sender == null) { socket.close(1008); return; }
            if (text.length() > 16384) { socket.close(1009); return; }
            try {
                JSONObject event = new JSONObject(text);
                String type = event.optString("type");
                if (!(type.equals("offer") || type.equals("answer") || type.equals("ice") ||
                    type.equals("hangup") || type.equals("text") || type.equals("consent") ||
                    type.equals("handoff_request") || type.equals("handoff_ready"))) return;
                event.put("from", sender);
                event.put("time", System.currentTimeMillis());
                String message = event.toString();
                for (WebSocket peer : peers.keySet())
                    if (peer != socket && peer.isOpen()) peer.send(message);
            } catch (Exception ignored) { /* Reject malformed messages without echoing them. */ }
        }
        @Override public void onClose(WebSocket socket, int code, String reason, boolean remote) {
            peers.remove(socket); connected = peers.size();
        }
        @Override public void onError(WebSocket socket, Exception ex) { error = "Network error; check the server state"; }
        @Override public void onStart() { running = true; }
    }
}
