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
        private final Map<WebSocket, String> accounts = new ConcurrentHashMap<>();
        private final Map<WebSocket, Boolean> busy = new ConcurrentHashMap<>();
        private final Map<WebSocket, Boolean> capable = new ConcurrentHashMap<>();
        private synchronized void presence() {
            for (WebSocket recipient : capable.keySet()) {
                if (!recipient.isOpen()) continue;
                try {
                    org.json.JSONArray list = new org.json.JSONArray();
                    for (WebSocket ws : capable.keySet()) {
                        if (ws == recipient || !ws.isOpen() || !accounts.containsKey(ws)) continue;
                        list.put(new JSONObject().put("handle",accounts.get(ws))
                            .put("busy",Boolean.TRUE.equals(busy.get(ws)))
                            .put("move",Boolean.TRUE.equals(capable.get(ws))));
                    }
                    recipient.send(new JSONObject().put("type","presence").put("list",list).toString());
                } catch (Exception ignored) { }
            }
        }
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
        @Override public synchronized void onMessage(WebSocket socket, String text) {
            String sender = peers.get(socket);
            if (sender == null) { socket.close(1008); return; }
            if (text.length() > 16384) { socket.close(1009); return; }
            try {
                JSONObject event = new JSONObject(text);
                String type = event.optString("type");
                if (type.equals("hello")) {
                    String account = event.optString("account").trim();
                    String device = event.optString("device").trim();
                    if (!account.matches("[a-zA-Z0-9_.-]{3,48}") ||
                        !device.matches("[a-zA-Z0-9-]{8,64}")) { socket.close(1008); return; }
                    if (accounts.containsKey(socket) || accounts.containsValue(account)) {
                        socket.close(1008, "Handle already in use"); return;
                    }
                    accounts.put(socket, account);
                    if(event.optInt("protocol")==74){
                        capable.put(socket,event.optBoolean("move"));
                        busy.put(socket,event.optBoolean("busy"));
                    }
                    socket.send(new JSONObject().put("type", "registered")
                        .put("account", account).put("device", device).put("protocol",74).toString());
                    presence();
                    return;
                }
                if (type.equals("status") && capable.containsKey(socket)) {
                    capable.put(socket, event.optBoolean("move"));
                    busy.put(socket, event.optBoolean("busy"));
                    presence(); return;
                }
                if (type.equals("probe")) {
                    String target = event.optString("to").trim();
                    if (accounts.containsKey(socket) && target.matches("[a-zA-Z0-9_.-]{3,48}")) {
                        boolean found = accounts.containsValue(target);
                        socket.send(new JSONObject().put("type", found ? "peer_found" : "unavailable")
                            .put(found ? "account" : "to", target).toString());
                    }
                    return;
                }
                if (!(type.equals("rtc") || type.equals("invite") || type.equals("identity") || type.equals("offer") || type.equals("answer") ||
                    type.equals("ice") || type.equals("hangup") || type.equals("text") || type.equals("text_ack") ||
                    type.equals("consent") || type.equals("handoff_request") ||
                    type.equals("handoff_ready"))) return;
                String account = accounts.get(socket);
                String target = event.optString("to").trim();
                if (account == null || !target.matches("[a-zA-Z0-9_.-]{3,48}") || target.equals(account)) return;
                if (type.equals("rtc") && !capable.containsKey(socket)) return;
                event.put("from", account);
                event.put("time", System.currentTimeMillis());
                String message = event.toString();
                boolean delivered = false;
                for (Map.Entry<WebSocket, String> item : accounts.entrySet())
                    if (target.equals(item.getValue()) && item.getKey().isOpen() &&
                            capable.containsKey(socket)==capable.containsKey(item.getKey())) {
                        item.getKey().send(message); delivered = true;
                    }
                if ((type.equals("invite") || type.equals("rtc")) && !delivered)
                    socket.send(new JSONObject().put("type", "unavailable").put("to", target).toString());
            } catch (Exception ignored) { /* Reject malformed messages without echoing them. */ }
        }
        @Override public synchronized void onClose(WebSocket socket, int code, String reason, boolean remote) {
            peers.remove(socket); accounts.remove(socket); busy.remove(socket); capable.remove(socket); connected = peers.size(); presence();
        }
        @Override public void onError(WebSocket socket, Exception ex) { error = "Network error; check the server state"; }
        @Override public void onStart() { running = true; }
    }
}
