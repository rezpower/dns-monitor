package com.dnsmonitor;

import android.app.Activity;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.ProgressBar;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private TextView tvStatus, tvDnsMode, tvDnsServer, tvLeakResult, tvLog;
    private Button btnCheck, btnLeakTest;
    private ProgressBar progressBar;
    private ExecutorService executor = Executors.newSingleThreadExecutor();
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    // Colors
    private static final int COLOR_BG        = 0xFF0D0D0D;
    private static final int COLOR_CARD      = 0xFF1A1A2E;
    private static final int COLOR_ACCENT    = 0xFF00F5D4;
    private static final int COLOR_WARN      = 0xFFFF6B6B;
    private static final int COLOR_OK        = 0xFF06D6A0;
    private static final int COLOR_TEXT      = 0xFFE0E0E0;
    private static final int COLOR_SUBTEXT   = 0xFF888888;
    private static final int COLOR_BORDER    = 0xFF2A2A4A;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        );
        buildUI();
        runInitialCheck();
    }

    private void buildUI() {
        // Root scroll
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(COLOR_BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 60, 40, 60);
        root.setBackgroundColor(COLOR_BG);

        // ── HEADER ──
        TextView title = new TextView(this);
        title.setText("DNS MONITOR");
        title.setTextColor(COLOR_ACCENT);
        title.setTextSize(32f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 4);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Quest 2 · Private DNS Inspector");
        subtitle.setTextColor(COLOR_SUBTEXT);
        subtitle.setTextSize(13f);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, 48);
        root.addView(subtitle);

        // ── STATUS CARD ──
        root.addView(sectionLabel("STATUS"));
        LinearLayout statusCard = card();

        tvStatus = cardRow(statusCard, "Global Status", "Checking…", COLOR_TEXT);
        tvDnsMode = cardRow(statusCard, "DNS Mode", "—", COLOR_TEXT);
        tvDnsServer = cardRow(statusCard, "DNS Server", "—", COLOR_TEXT);
        root.addView(statusCard);

        // ── BUTTONS ──
        root.addView(spacer(32));

        btnCheck = bigButton("↻  REFRESH STATUS", COLOR_ACCENT, COLOR_BG);
        btnCheck.setOnClickListener(v -> runCheck());
        root.addView(btnCheck);

        root.addView(spacer(16));

        btnLeakTest = bigButton("⚡  RUN LEAK TEST", COLOR_BORDER, COLOR_ACCENT);
        btnLeakTest.setOnClickListener(v -> runLeakTest());
        root.addView(btnLeakTest);

        // ── PROGRESS ──
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        progressBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams pbp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 8);
        pbp.setMargins(0, 20, 0, 0);
        root.addView(progressBar, pbp);

        // ── LEAK RESULT CARD ──
        root.addView(spacer(32));
        root.addView(sectionLabel("LEAK TEST RESULT"));
        LinearLayout leakCard = card();
        tvLeakResult = new TextView(this);
        tvLeakResult.setText("Press 'Run Leak Test' to check if your DNS is leaking.");
        tvLeakResult.setTextColor(COLOR_SUBTEXT);
        tvLeakResult.setTextSize(15f);
        tvLeakResult.setPadding(24, 24, 24, 24);
        leakCard.addView(tvLeakResult);
        root.addView(leakCard);

        // ── LOG ──
        root.addView(spacer(32));
        root.addView(sectionLabel("LOG"));
        LinearLayout logCard = card();
        tvLog = new TextView(this);
        tvLog.setText("Initialising…\n");
        tvLog.setTextColor(COLOR_SUBTEXT);
        tvLog.setTextSize(12f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(24, 24, 24, 24);
        logCard.addView(tvLog);
        root.addView(logCard);

        scroll.addView(root);
        setContentView(scroll);
    }

    // ── UI HELPERS ──

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundColor(COLOR_CARD);
        c.setPadding(0, 8, 0, 8);
        // Rounded look via outline
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(COLOR_CARD);
        bg.setCornerRadius(24f);
        bg.setStroke(2, COLOR_BORDER);
        c.setBackground(bg);
        return c;
    }

    private TextView cardRow(LinearLayout parent, String label, String value, int valueColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(28, 20, 28, 20);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(COLOR_SUBTEXT);
        lbl.setTextSize(14f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(lbl, lp);

        TextView val = new TextView(this);
        val.setText(value);
        val.setTextColor(valueColor);
        val.setTextSize(14f);
        val.setTypeface(Typeface.DEFAULT_BOLD);
        val.setGravity(Gravity.END);
        row.addView(val);

        parent.addView(row);

        // divider
        View div = new View(this);
        div.setBackgroundColor(COLOR_BORDER);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 1);
        dp.setMargins(28, 0, 28, 0);
        // don't add divider after last row — we'll just always add, it's fine
        parent.addView(div, dp);

        return val;
    }

    private Button bigButton(String text, int bgColor, int textColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(textColor);
        b.setTextSize(16f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(20f);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 120);
        b.setLayoutParams(lp);
        return b;
    }

    private TextView sectionLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(COLOR_SUBTEXT);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLetterSpacing(0.15f);
        tv.setPadding(4, 0, 0, 12);
        return tv;
    }

    private View spacer(int dp) {
        View v = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(dp));
        v.setLayoutParams(lp);
        return v;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    // ── LOGIC ──

    private void runInitialCheck() {
        log("App started.");
        runCheck();
    }

    private void runCheck() {
        setLoading(true);
        log("Checking DNS settings…");
        executor.execute(() -> {
            String mode = readSetting("private_dns_mode");
            String server = readSetting("private_dns_specifier");
            boolean connected = isConnected();

            mainHandler.post(() -> {
                setLoading(false);

                // Mode
                if (mode == null || mode.equals("off") || mode.isEmpty()) {
                    tvDnsMode.setText("OFF");
                    tvDnsMode.setTextColor(COLOR_WARN);
                    tvStatus.setText("⚠ NOT PROTECTED");
                    tvStatus.setTextColor(COLOR_WARN);
                } else if (mode.equals("opportunistic")) {
                    tvDnsMode.setText("AUTO (may leak)");
                    tvDnsMode.setTextColor(0xFFFFB347);
                    tvStatus.setText("⚠ PARTIAL");
                    tvStatus.setTextColor(0xFFFFB347);
                } else if (mode.equals("hostname")) {
                    tvDnsMode.setText("STRICT (hostname)");
                    tvDnsMode.setTextColor(COLOR_OK);
                    tvStatus.setText("✔ PROTECTED");
                    tvStatus.setTextColor(COLOR_OK);
                } else {
                    tvDnsMode.setText(mode);
                    tvDnsMode.setTextColor(COLOR_TEXT);
                    tvStatus.setText("UNKNOWN");
                    tvStatus.setTextColor(COLOR_SUBTEXT);
                }

                // Server
                if (server == null || server.isEmpty()) {
                    tvDnsServer.setText("None set");
                    tvDnsServer.setTextColor(COLOR_WARN);
                } else {
                    tvDnsServer.setText(server);
                    tvDnsServer.setTextColor(COLOR_ACCENT);
                }

                log("Mode: " + (mode == null ? "null" : mode));
                log("Server: " + (server == null ? "none" : server));
                log("Network: " + (connected ? "Connected" : "No connection"));
            });
        });
    }

    private void runLeakTest() {
        setLoading(true);
        tvLeakResult.setText("Running leak test…");
        tvLeakResult.setTextColor(COLOR_SUBTEXT);
        log("Starting leak test…");

        executor.execute(() -> {
            StringBuilder result = new StringBuilder();
            boolean leaked = false;

            // Test: fetch dnsleaktest API
            try {
                log("Contacting leak test API…");
                String apiResult = httpGet("https://bash.ws/dnsleak/test/random?json");
                if (apiResult != null && !apiResult.isEmpty()) {
                    // Parse minimal JSON manually
                    if (apiResult.contains("\"ip\"")) {
                        // Extract IPs
                        String[] parts = apiResult.split("\"ip\"");
                        StringBuilder ips = new StringBuilder();
                        for (int i = 1; i < parts.length; i++) {
                            String chunk = parts[i];
                            int s = chunk.indexOf('"') + 1;
                            int e = chunk.indexOf('"', s);
                            if (s > 0 && e > s) {
                                String ip = chunk.substring(s, e);
                                if (!ip.isEmpty()) ips.append("• ").append(ip).append("\n");
                            }
                        }
                        result.append("DNS Resolvers detected:\n").append(ips);

                        // Check if it looks like ISP
                        String raw = ips.toString().toLowerCase();
                        if (raw.contains("bouygues") || raw.contains("bbox") ||
                            raw.contains("sfr") || raw.contains("orange") ||
                            raw.contains("freebox")) {
                            leaked = true;
                            result.append("\n⚠ ISP DNS DETECTED — possible leak!");
                        } else {
                            result.append("\n✔ No ISP DNS detected.");
                        }
                    } else {
                        result.append("API response: ").append(apiResult, 0, Math.min(200, apiResult.length()));
                    }
                } else {
                    result.append("Could not reach leak test API.\n");
                }
            } catch (Exception e) {
                result.append("Leak API error: ").append(e.getMessage());
                log("Leak API error: " + e.getMessage());
            }

            final String finalResult = result.toString();
            final boolean finalLeaked = leaked;
            mainHandler.post(() -> {
                setLoading(false);
                tvLeakResult.setText(finalResult);
                tvLeakResult.setTextColor(finalLeaked ? COLOR_WARN : COLOR_OK);
                log("Leak test complete.");
            });
        });
    }

    private String readSetting(String key) {
        try {
            return Settings.Global.getString(getContentResolver(), key);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isConnected() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            Network net = cm.getActiveNetwork();
            if (net == null) return false;
            NetworkCapabilities nc = cm.getNetworkCapabilities(net);
            return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Exception e) {
            return false;
        }
    }

    private String httpGet(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", "DNSMonitor/1.0");
        int code = conn.getResponseCode();
        if (code != 200) return null;
        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        return sb.toString();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnCheck.setEnabled(!loading);
        btnLeakTest.setEnabled(!loading);
    }

    private void log(String msg) {
        mainHandler.post(() -> {
            String current = tvLog.getText().toString();
            String[] lines = current.split("\n");
            // Keep last 20 lines
            int start = Math.max(0, lines.length - 19);
            StringBuilder sb = new StringBuilder();
            for (int i = start; i < lines.length; i++) {
                sb.append(lines[i]).append("\n");
            }
            sb.append("> ").append(msg).append("\n");
            tvLog.setText(sb.toString());
        });
    }
}
