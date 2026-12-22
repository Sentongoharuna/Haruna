package com.sentongoharuna.callserver;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.util.Collections;

/** Operator controls for a temporary private-network signalling host. */
public final class ServerActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout body;
    private final Runnable update = new Runnable() {
        @Override public void run() { render(); handler.postDelayed(this, 1500); }
    };
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(8, 22, 35));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(28), dp(18), dp(30));
        scroll.addView(body); setContentView(scroll);
    }
    @Override public void onResume() { super.onResume(); handler.post(update); }
    @Override public void onPause() { handler.removeCallbacks(update); super.onPause(); }
    private void card(String text, boolean active) {
        TextView view = new TextView(this);
        view.setText(text); view.setTextSize(active ? 19 : 16);
        view.setTextColor(active ? Color.rgb(112, 231, 219) : Color.WHITE);
        view.setPadding(dp(16), dp(15), dp(16), dp(15));
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(Color.rgb(18, 36, 52)); frame.setCornerRadius(dp(18));
        frame.setStroke(dp(1), active ? Color.rgb(112, 231, 219) : Color.rgb(75, 108, 133));
        view.setBackground(frame);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10); body.addView(view, params);
    }
    private void button(String title, boolean start) {
        Button b = new Button(this); b.setText(title); b.setAllCaps(false);
        b.setTextColor(Color.WHITE); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
            start ? Color.rgb(14, 116, 116) : Color.rgb(126, 52, 58)));
        b.setMinHeight(dp(58)); b.setOnClickListener(v -> {
            Intent intent = new Intent(this, CallServerService.class).setAction(start ? CallServerService.START : CallServerService.STOP);
            if (start) startForegroundService(intent); else startService(intent);
            handler.postDelayed(this::render, 300);
        });
        body.addView(b, new LinearLayout.LayoutParams(-1, dp(62)));
    }
    private String address() {
        try {
            for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nic.isUp() || nic.isLoopback()) continue;
                for (java.net.InetAddress ip : Collections.list(nic.getInetAddresses()))
                    if (ip instanceof Inet4Address && ip.isSiteLocalAddress()) return ip.getHostAddress();
            }
        } catch (Exception ignored) { }
        return "Connect both phones to the same private Wi-Fi or hotspot";
    }
    private void render() {
        if (isFinishing()) return;
        body.removeAllViews();
        card("DU CALL SERVER  ·  LAN PREVIEW", true);
        card(CallServerService.running ? "RUNNING · " + CallServerService.connected + " paired device(s)" : "STOPPED", CallServerService.running);
        if (CallServerService.running) {
            card("Host: ws://" + address() + ":8765/v1/call", false);
            card("Temporary pairing key (share only with your devices):\n" + CallServerService.pairingKey, true);
            button("Stop server", false);
        } else button("Start private-network server", true);
        if (!CallServerService.error.isEmpty()) card(CallServerService.error, false);
        card("Signalling only. This APK does not carry audio, connect the camera dialler, provide TURN, or make internet-wide calls. Both devices need their own call client and a reachable private network.", false);
        card("This preview uses ws:// without transport encryption. Use only on a trusted private hotspot for development. Stop it after testing. Do not expose port 8765 to the internet.", false);
    }
}
