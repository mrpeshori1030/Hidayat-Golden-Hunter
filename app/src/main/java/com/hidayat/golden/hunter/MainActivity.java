package com.hidayat.golden.hunter;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String UFONE_GOLDEN_URL = "https://www.ufone.com/golden-numbers/";
    private static final String PREFS_NAME = "HidayatGoldenHunterPrefs";
    private static final String KEY_HISTORY = "hunt_history";
    private static final String KEY_SPEED_MS = "hunt_speed_ms";

    private static final String[] SERIES_LABELS = {
            "9 Series (0330-0337)",
            "0100101 - 9899898",
            "0101001 - 9898998",
            "010101 - 989898",
            "1110101 - 9999898",
            "0101000 - 9898999"
    };

    private Spinner spinnerPrefix;
    private EditText etManualNumber;
    private EditText etHistoryDate;
    private TextView tvStatus;
    private TextView tvCurrentCandidate;
    private TextView tvHistoryLog;

    private final Handler huntHandler = new Handler(Looper.getMainLooper());
    private Runnable huntRunnable;
    private boolean isHunting = false;
    private long currentCounter = 0;
    private long speedMs = 150;
    private String activeSeries = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        speedMs = prefs.getLong(KEY_SPEED_MS, 150);

        setContentView(buildFullHunterUi());

        String[] prefixes = {
                "0330", "0331", "0332", "0333",
                "0334", "0335", "0336", "0337"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                prefixes
        );
        spinnerPrefix.setAdapter(adapter);

        refreshHistoryView("");
    }

    private View buildFullHunterUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#070B14"));
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(30, 34, 30, 48);
        scrollView.addView(root);

        LinearLayout headerCard = makeCard("#0F172A", "#D97706");
        TextView title = new TextView(this);
        title.setText("HIDAYAT GOLDEN HUNTER");
        title.setTextSize(22f);
        title.setTextColor(Color.parseColor("#FACC15"));
        title.setGravity(Gravity.CENTER);
        headerCard.addView(title);

        TextView subBadge = new TextView(this);
        subBadge.setText("UFONE GOLDEN SERIES • 0330 - 0337");
        subBadge.setTextSize(12f);
        subBadge.setTextColor(Color.parseColor("#FDE68A"));
        subBadge.setGravity(Gravity.CENTER);
        subBadge.setPadding(0, 6, 0, 12);
        headerCard.addView(subBadge);

        tvStatus = new TextView(this);
        tvStatus.setText("Status: Ready | Speed: " + speedMs + "ms");
        tvStatus.setTextColor(Color.parseColor("#38BDF8"));
        tvStatus.setTextSize(14f);
        tvStatus.setGravity(Gravity.CENTER);
        headerCard.addView(tvStatus);

        tvCurrentCandidate = new TextView(this);
        tvCurrentCandidate.setText("Active Number: ---");
        tvCurrentCandidate.setTextColor(Color.parseColor("#4ADE80"));
        tvCurrentCandidate.setTextSize(18f);
        tvCurrentCandidate.setGravity(Gravity.CENTER);
        tvCurrentCandidate.setBackground(makeRoundedBg("#090E1A", "#1E293B", 16f, 2));
        tvCurrentCandidate.setPadding(16, 18, 16, 18);
        LinearLayout.LayoutParams candParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        candParams.topMargin = 14;
        headerCard.addView(tvCurrentCandidate, candParams);
        root.addView(headerCard);

        LinearLayout prefixCard = makeCard("#0F172A", "#334155");
        TextView prefixLabel = new TextView(this);
        prefixLabel.setText("Select Prefix (0330 - 0337):");
        prefixLabel.setTextColor(Color.parseColor("#F8FAFC"));
        prefixLabel.setTextSize(14f);
        prefixCard.addView(prefixLabel);

        spinnerPrefix = new Spinner(this);
        spinnerPrefix.setBackground(makeRoundedBg("#FFFFFF", "#FACC15", 16f, 3));
        LinearLayout.LayoutParams spParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 112);
        spParams.topMargin = 10;
        prefixCard.addView(spinnerPrefix, spParams);
        LinearLayout.LayoutParams pCardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pCardParams.topMargin = 20;
        root.addView(prefixCard, pCardParams);

        LinearLayout seriesCard = makeCard("#0F172A", "#334155");
        TextView seriesTitle = new TextView(this);
        seriesTitle.setText("Har Series Ka Alag Button:");
        seriesTitle.setTextColor(Color.parseColor("#FACC15"));
        seriesTitle.setTextSize(15f);
        seriesCard.addView(seriesTitle);

        String[] buttonColors = {
                "#15803D", "#1D4ED8", "#7E22CE",
                "#0F766E", "#B45309", "#BE123C"
        };

        for (int i = 0; i < SERIES_LABELS.length; i++) {
            final String label = SERIES_LABELS[i];
            Button seriesBtn = makeLargeButton(label, buttonColors[i % buttonColors.length]);
            seriesBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startSeriesHunt(label);
                }
            });
            seriesCard.addView(seriesBtn);
        }
        LinearLayout.LayoutParams sCardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sCardParams.topMargin = 20;
        root.addView(seriesCard, sCardParams);

        LinearLayout actionCard = makeCard("#0F172A", "#334155");
        etManualNumber = new EditText(this);
        etManualNumber.setHint("4 se 7 digit number ya pattern likhein");
        etManualNumber.setTextColor(Color.WHITE);
        etManualNumber.setHintTextColor(Color.parseColor("#94A3B8"));
        etManualNumber.setBackground(makeRoundedBg("#1E293B", "#475569", 16f, 2));
        etManualNumber.setPadding(24, 24, 24, 24);
        actionCard.addView(etManualNumber);

        Button btnManualHunt = makeLargeButton("Manual 4-7 Digit Search Start", "#0284C7");
        btnManualHunt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startManualHunt();
            }
        });
        actionCard.addView(btnManualHunt);

        Button btnSpeedToggle = makeLargeButton("Speed Toggle (Fast / Turbo / Normal)", "#4F46E5");
        btnSpeedToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleSpeed();
            }
        });
        actionCard.addView(btnSpeedToggle);

        Button btnStopHunt = makeLargeButton("STOP HUNTING", "#DC2626");
        btnStopHunt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopHunting();
            }
        });
        actionCard.addView(btnStopHunt);

        Button btnOpenSite = makeLargeButton("Open Ufone Live Website", "#D97706");
        btnOpenSite.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLiveWebsiteDialog();
            }
        });
        actionCard.addView(btnOpenSite);

        LinearLayout.LayoutParams aCardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aCardParams.topMargin = 20;
        root.addView(actionCard, aCardParams);

        LinearLayout historyCard = makeCard("#0F172A", "#334155");
        TextView histTitle = new TextView(this);
        histTitle.setText("History Filter & Backup:");
        histTitle.setTextColor(Color.parseColor("#FACC15"));
        histTitle.setTextSize(15f);
        historyCard.addView(histTitle);

        etHistoryDate = new EditText(this);
        etHistoryDate.setHint("Date filter (maslan 2026-12-02 ya khali chorein)");
        etHistoryDate.setTextColor(Color.WHITE);
        etHistoryDate.setHintTextColor(Color.parseColor("#94A3B8"));
        etHistoryDate.setBackground(makeRoundedBg("#1E293B", "#475569", 16f, 2));
        etHistoryDate.setPadding(22, 20, 22, 20);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateParams.topMargin = 12;
        historyCard.addView(etHistoryDate, dateParams);

        Button btnFilterHistory = makeLargeButton("Filter History By Date", "#334155");
        btnFilterHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String d = etHistoryDate.getText() != null ? etHistoryDate.getText().toString().trim() : "";
                refreshHistoryView(d);
            }
        });
        historyCard.addView(btnFilterHistory);

        Button btnBackupHistory = makeLargeButton("Backup / Share History", "#0D9488");
        btnBackupHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                backupHistory();
            }
        });
        historyCard.addView(btnBackupHistory);

        tvHistoryLog = new TextView(this);
        tvHistoryLog.setText("History khali hai");
        tvHistoryLog.setTextColor(Color.parseColor("#E2E8F0"));
        tvHistoryLog.setTextSize(13f);
        tvHistoryLog.setBackground(makeRoundedBg("#090E1A", "#1E293B", 16f, 2));
        tvHistoryLog.setPadding(20, 20, 20, 20);
        LinearLayout.LayoutParams histParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        histParams.topMargin = 14;
        historyCard.addView(tvHistoryLog, histParams);

        LinearLayout.LayoutParams hCardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hCardParams.topMargin = 20;
        root.addView(historyCard, hCardParams);

        return scrollView;
    }

    private LinearLayout makeCard(String bgHex, String borderHex) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(22, 22, 22, 22);
        card.setBackground(makeRoundedBg(bgHex, borderHex, 24f, 3));
        return card;
    }

    private GradientDrawable makeRoundedBg(String fillHex, String strokeHex, float radius, int strokeWidth) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(fillHex));
        gd.setCornerRadius(radius);
        gd.setStroke(strokeWidth, Color.parseColor(strokeHex));
        return gd;
    }

    private Button makeLargeButton(String text, String colorHex) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(15f);
        btn.setAllCaps(false);
        btn.setPadding(20, 28, 20, 28);
        btn.setBackground(makeRoundedBg(colorHex, "#FDE68A", 22f, 2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = 14;
        btn.setLayoutParams(params);
        return btn;
    }

    private String selectedPrefix() {
        return spinnerPrefix != null && spinnerPrefix.getSelectedItem() != null
                ? spinnerPrefix.getSelectedItem().toString().trim()
                : "0333";
    }

    private void startSeriesHunt(String seriesLabel) {
        activeSeries = seriesLabel;
        String prefix = selectedPrefix();
        currentCounter = seriesLabel.startsWith("9 Series") ? 900000L : 100000L;
        beginLoop(prefix + " | " + seriesLabel, true);
    }

    private void startManualHunt() {
        String manual = etManualNumber.getText() != null
                ? etManualNumber.getText().toString().trim()
                : "";
        if (TextUtils.isEmpty(manual) || manual.length() < 4 || manual.length() > 7) {
            etManualNumber.setError("4 se 7 digit likhein");
            Toast.makeText(this, "4 se 7 digit number/pattern likhein", Toast.LENGTH_SHORT).show();
            return;
        }
        activeSeries = "Manual (" + manual + ")";
        String prefix = selectedPrefix();
        currentCounter = 0;
        beginLoop(prefix + " | Manual: " + manual, false);
    }

    private void beginLoop(final String modeLabel, final boolean isSeries) {
        stopLoopOnly();
        isHunting = true;

        String nowStamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        appendHistory("[" + nowStamp + "] START -> " + modeLabel);
        refreshHistoryView("");

        tvStatus.setText("Status: Hunting (" + modeLabel + ") | " + speedMs + "ms");
        startBackgroundService(modeLabel);

        huntRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isHunting) return;
                String candidate;
                if (isSeries) {
                    candidate = selectedPrefix() + "-" + currentCounter;
                    currentCounter++;
                } else {
                    String man = etManualNumber.getText() != null ? etManualNumber.getText().toString().trim() : "";
                    candidate = selectedPrefix() + "-" + man + "-" + String.format(Locale.US, "%02d", currentCounter % 100);
                    currentCounter++;
                }
                tvCurrentCandidate.setText("Active Number: " + candidate);
                huntHandler.postDelayed(this, speedMs);
            }
        };
        huntHandler.post(huntRunnable);
        Toast.makeText(this, modeLabel + " shuru ho gaya", Toast.LENGTH_SHORT).show();
    }

    private void toggleSpeed() {
        if (speedMs == 150) {
            speedMs = 60;
        } else if (speedMs == 60) {
            speedMs = 300;
        } else {
            speedMs = 150;
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putLong(KEY_SPEED_MS, speedMs).apply();
        tvStatus.setText("Status: " + (isHunting ? "Hunting (" + activeSeries + ")" : "Ready") + " | Speed: " + speedMs + "ms");
        Toast.makeText(this, "Speed set: " + speedMs + "ms", Toast.LENGTH_SHORT).show();
    }

    private void stopHunting() {
        isHunting = false;
        stopLoopOnly();
        tvStatus.setText("Status: Stopped | Speed: " + speedMs + "ms");
        stopService(new Intent(this, HunterBackgroundService.class));
        Toast.makeText(this, "Hunting stop ho gayi", Toast.LENGTH_SHORT).show();
    }

    private void stopLoopOnly() {
        if (huntRunnable != null) {
            huntHandler.removeCallbacks(huntRunnable);
            huntRunnable = null;
        }
    }

    private void startBackgroundService(String statusMsg) {
        Intent serviceIntent = new Intent(this, HunterBackgroundService.class);
        serviceIntent.putExtra("status_text", statusMsg);
        serviceIntent.putExtra("prefix", selectedPrefix());
        serviceIntent.putExtra("series", activeSeries);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }

    private void appendHistory(String line) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String old = prefs.getString(KEY_HISTORY, "");
        String updated = line + (TextUtils.isEmpty(old) ? "" : "\n" + old);
        if (updated.length() > 4000) {
            updated = updated.substring(0, 4000);
        }
        prefs.edit().putString(KEY_HISTORY, updated).apply();
    }

    private void refreshHistoryView(String dateFilter) {
        String raw = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getString(KEY_HISTORY, "");
        if (TextUtils.isEmpty(raw)) {
            tvHistoryLog.setText("Abhi tak koi history save nahi hui");
            return;
        }
        if (TextUtils.isEmpty(dateFilter)) {
            tvHistoryLog.setText(raw);
            return;
        }
        StringBuilder filtered = new StringBuilder();
        for (String line : raw.split("\n")) {
            if (line.contains(dateFilter)) {
                filtered.append(line).append("\n");
            }
        }
        tvHistoryLog.setText(filtered.length() > 0 ? filtered.toString().trim() : "Is date ki koi history nahi mili");
    }

    private void backupHistory() {
        String raw = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getString(KEY_HISTORY, "");
        if (TextUtils.isEmpty(raw)) {
            Toast.makeText(this, "Backup ke liye history maujood nahi", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Hidayat Golden Hunter Backup");
        shareIntent.putExtra(Intent.EXTRA_TEXT, raw);
        startActivity(Intent.createChooser(shareIntent, "History Backup Share Karein"));
    }

    private void showLiveWebsiteDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        int dialogLayoutId = getResources().getIdentifier("dialog_live_website", "layout", getPackageName());
        View dialogView = dialogLayoutId != 0
                ? LayoutInflater.from(this).inflate(dialogLayoutId, null)
                : null;

        WebView webView = null;
        Button btnClose = null;
        Button btnBrowser = null;

        if (dialogView != null) {
            builder.setView(dialogView);
            int wvId = getResources().getIdentifier("webViewUfone", "id", getPackageName());
            int clId = getResources().getIdentifier("btnCloseDialog", "id", getPackageName());
            int brId = getResources().getIdentifier("btnOpenExternal", "id", getPackageName());
            if (wvId != 0) webView = dialogView.findViewById(wvId);
            if (clId != 0) btnClose = dialogView.findViewById(clId);
            if (brId != 0) btnBrowser = dialogView.findViewById(brId);
        }

        if (webView == null) {
            LinearLayout fallbackBox = new LinearLayout(this);
            fallbackBox.setOrientation(LinearLayout.VERTICAL);
            fallbackBox.setPadding(24, 24, 24, 24);

            webView = new WebView(this);
            webView.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 900));
            fallbackBox.addView(webView);

            btnBrowser = new Button(this);
            btnBrowser.setText("Open in Browser");
            fallbackBox.addView(btnBrowser);

            btnClose = new Button(this);
            btnClose.setText("Close");
            fallbackBox.addView(btnClose);

            builder.setView(fallbackBox);
        }

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl(UFONE_GOLDEN_URL);

        final AlertDialog dialog = builder.create();

        if (btnClose != null) {
            btnClose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
        }

        if (btnBrowser != null) {
            btnBrowser.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(UFONE_GOLDEN_URL));
                    startActivity(browserIntent);
                }
            });
        }

        dialog.show();
    }

    @Override
    protected void onDestroy() {
        stopLoopOnly();
        super.onDestroy();
    }
}
