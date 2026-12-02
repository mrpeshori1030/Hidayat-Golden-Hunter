package com.hidayat.golden.hunter;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "HidayatGoldenPrefs";
    private static final String KEY_WA = "user_whatsapp";
    private static final String KEY_SERIAL_ID = "serial_user_id";
    private static final String KEY_FIRST_RUN = "first_run_millis";
    private static final String KEY_EXTRA_DAYS = "extra_days";
    private static final String KEY_GLOBAL_OFF = "global_off";

    // Apna Admin WhatsApp number yahan rakhein (international format without +)
    private static final String ADMIN_WHATSAPP = "923000000000";
    private static final String UFONE_URL = "https://ufone.com/selfcare/app/buy-sim/buysim.php";

    private TextView tvUserStatus, tvLiveStatus, tvMatchedNumbers;
    private EditText etWhatsApp, etManualDigits;
    private Button btnSaveWhatsApp, btnSeries1, btnSeries2, btnSeries3, btnSeries4, btnSeries5;
    private Button btnManualSearch, btnStart, btnStop, btnLiveWeb, btnCopyNumbers, btnSubscribe;

    private SharedPreferences prefs;
    private Handler loopHandler = new Handler(Looper.getMainLooper());
    private boolean isRunning = false;
    private int selectedCategory = 0; // 1..5
    private int currentIndex = 0;
    private List<String> currentSeriesList = new ArrayList<>();
    private String activeSearchPattern = "";
    private StringBuilder matchedBuffer = new StringBuilder();

    private WebView liveWebView;
    private TextView tvLiveWebTitle;
    private AlertDialog liveWebDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        initSerialAndTrial();
        bindViews();
        loadSavedData();
        setupListeners();
        updateStatusText();
    }

    private void initSerialAndTrial() {
        if (!prefs.contains(KEY_FIRST_RUN)) {
            prefs.edit().putLong(KEY_FIRST_RUN, System.currentTimeMillis()).apply();
        }
        if (!prefs.contains(KEY_SERIAL_ID)) {
            int nextNum = (int) ((System.currentTimeMillis() % 8999) + 1000);
            String formattedId = String.format(Locale.US, "%04d", nextNum);
            prefs.edit().putString(KEY_SERIAL_ID, formattedId).apply();
        }
    }

    private void bindViews() {
        tvUserStatus = findViewById(R.id.tvUserStatus);
        etWhatsApp = findViewById(R.id.etWhatsApp);
        btnSaveWhatsApp = findViewById(R.id.btnSaveWhatsApp);

        btnSeries1 = findViewById(R.id.btnSeries1);
        btnSeries2 = findViewById(R.id.btnSeries2);
        btnSeries3 = findViewById(R.id.btnSeries3);
        btnSeries4 = findViewById(R.id.btnSeries4);
        btnSeries5 = findViewById(R.id.btnSeries5);

        etManualDigits = findViewById(R.id.etManualDigits);
        btnManualSearch = findViewById(R.id.btnManualSearch);

        btnStart = findViewById(R.id.btnStart);
        btnStop = findViewById(R.id.btnStop);
        btnLiveWeb = findViewById(R.id.btnLiveWeb);

        tvLiveStatus = findViewById(R.id.tvLiveStatus);
        btnCopyNumbers = findViewById(R.id.btnCopyNumbers);
        tvMatchedNumbers = findViewById(R.id.tvMatchedNumbers);
        btnSubscribe = findViewById(R.id.btnSubscribe);
    }

    private void loadSavedData() {
        String savedWa = prefs.getString(KEY_WA, "");
        if (!TextUtils.isEmpty(savedWa)) {
            etWhatsApp.setText(savedWa);
        }
    }

    private boolean isAccessAllowed() {
        boolean globalOff = prefs.getBoolean(KEY_GLOBAL_OFF, false);
        if (globalOff) {
            return false;
        }
        long firstRun = prefs.getLong(KEY_FIRST_RUN, System.currentTimeMillis());
        int allowedDays = 7 + prefs.getInt(KEY_EXTRA_DAYS, 0);
        long allowedMillis = allowedDays * 24L * 60L * 60L * 1000L;
        return (System.currentTimeMillis() - firstRun) <= allowedMillis;
    }

    private void updateStatusText() {
        String uid = prefs.getString(KEY_SERIAL_ID, "0001");
        int allowedDays = 7 + prefs.getInt(KEY_EXTRA_DAYS, 0);
        long elapsedDays = (System.currentTimeMillis() - prefs.getLong(KEY_FIRST_RUN, System.currentTimeMillis())) / (24L * 60L * 60L * 1000L);
        long remDays = Math.max(0, allowedDays - elapsedDays);

        String stateText = isAccessAllowed() ? ("Active (" + remDays + "d left)") : "LOCKED";
        tvUserStatus.setText("ID: " + uid + " | " + stateText);

        String catName = selectedCategory == 0 ? "None" : ("Series " + selectedCategory);
        String runState = isRunning ? "RUNNING" : "Idle";
        String curNum = (!currentSeriesList.isEmpty() && currentIndex < currentSeriesList.size())
                ? currentSeriesList.get(currentIndex) : "-";

        tvLiveStatus.setText("Status: " + runState + " | Selected: " + catName + " | Current: " + curNum);
    }

    private void setupListeners() {
        btnSaveWhatsApp.setOnClickListener(v -> {
            String wa = etWhatsApp.getText().toString().trim();
            if (wa.length() < 10) {
                Toast.makeText(this, "Valid WhatsApp number likhein", Toast.LENGTH_SHORT).show();
                return;
            }
            String existingWa = prefs.getString(KEY_WA, "");
            if (!TextUtils.isEmpty(existingWa) && !existingWa.equals(wa)) {
                Toast.makeText(this, "Yeh application pehle se isi WhatsApp number par chal rahi hai", Toast.LENGTH_LONG).show();
                return;
            }
            prefs.edit().putString(KEY_WA, wa).apply();
            Toast.makeText(this, "WhatsApp number lock & save ho gaya", Toast.LENGTH_SHORT).show();
            updateStatusText();
        });

        btnSeries1.setOnClickListener(v -> selectCategory(1));
        btnSeries2.setOnClickListener(v -> selectCategory(2));
        btnSeries3.setOnClickListener(v -> selectCategory(3));
        btnSeries4.setOnClickListener(v -> selectCategory(4));
        btnSeries5.setOnClickListener(v -> selectCategory(5));

        btnManualSearch.setOnClickListener(v -> {
            if (!checkReadyOrLock()) return;
            String digits = etManualDigits.getText().toString().trim();
            if (digits.length() < 4 || digits.length() > 7) {
                Toast.makeText(this, "4 se 7 digits likhein", Toast.LENGTH_SHORT).show();
                return;
            }
            stopLoop();
            activeSearchPattern = digits;
            tvLiveStatus.setText("Status: Manual Once | Pattern: " + digits + " | Waiting...");
            pushNumberToLiveWeb(digits);
            // Sample evaluation against Ufone 11-digit format when available; waits for next manual entry
            checkAndHandleCandidate("0333" + digits + "0", digits);
        });

        btnStart.setOnClickListener(v -> {
            if (!checkReadyOrLock()) return;
            if (selectedCategory == 0) {
                Toast.makeText(this, "Pehle koi aik Series Category select karein", Toast.LENGTH_SHORT).show();
                return;
            }
            currentSeriesList = buildSeriesList(selectedCategory);
            currentIndex = 0;
            isRunning = true;
            updateStatusText();
            runNextInLoop();
        });

        btnStop.setOnClickListener(v -> stopLoop());

        btnLiveWeb.setOnClickListener(v -> openLiveWebsiteDialog());

        btnCopyNumbers.setOnClickListener(v -> {
            String all = matchedBuffer.toString().trim();
            if (TextUtils.isEmpty(all)) {
                Toast.makeText(this, "Copy karne ke liye koi number nahi", Toast.LENGTH_SHORT).show();
                return;
            }
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("GoldenNumbers", all));
                Toast.makeText(this, "Numbers copy ho gaye", Toast.LENGTH_SHORT).show();
            }
        });

        btnSubscribe.setOnClickListener(v -> openSubscriptionWhatsApp());
    }

    private boolean checkReadyOrLock() {
        if (!isAccessAllowed()) {
            Toast.makeText(this, "Trial khatam ya app lock hai. Subscription button dabaein", Toast.LENGTH_LONG).show();
            return false;
        }
        String wa = prefs.getString(KEY_WA, "");
        if (TextUtils.isEmpty(wa)) {
            Toast.makeText(this, "Pehle apna WhatsApp number Lock & Save karein", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void selectCategory(int cat) {
        selectedCategory = cat;
        Button[] allBtns = {btnSeries1, btnSeries2, btnSeries3, btnSeries4, btnSeries5};
        for (int i = 0; i < allBtns.length; i++) {
            if (i + 1 == cat) {
                allBtns[i].setBackgroundColor(Color.parseColor("#FF6F00"));
            } else {
                allBtns[i].setBackgroundColor(Color.parseColor("#16263A"));
            }
        }
        updateStatusText();
        Toast.makeText(this, "Series " + cat + " select ho gayi (START dabaein)", Toast.LENGTH_SHORT).show();
    }

    private void stopLoop() {
        isRunning = false;
        loopHandler.removeCallbacksAndMessages(null);
        updateStatusText();
    }

    private List<String> buildSeriesList(int cat) {
        List<String> list = new ArrayList<>();
        if (cat == 1) {
            for (int i = 1; i <= 98; i++) {
                list.add(String.format(Locale.US, "%02d%02d%02d", i, i, i));
            }
        } else if (cat == 2) {
            for (int i = 1; i <= 98; i++) {
                list.add(String.format(Locale.US, "%02d0%02d%02d", i, i, i));
            }
        } else if (cat == 3) {
            for (int i = 1; i <= 98; i++) {
                list.add(String.format(Locale.US, "%02d%02d0%02d", i, i, i));
            }
        } else if (cat == 4) {
            for (int i = 1; i <= 98; i++) {
                list.add(String.format(Locale.US, "111%02d%02d", i, i));
            }
        } else if (cat == 5) {
            int[] tails = {222, 333, 444, 555, 666, 777, 888, 999};
            for (int i = 1; i <= 98; i++) {
                for (int t : tails) {
                    list.add(String.format(Locale.US, "%02d%02d%03d", i, i, t));
                }
            }
        }
        return list;
    }

    private void runNextInLoop() {
        if (!isRunning || !isAccessAllowed()) {
            stopLoop();
            return;
        }
        if (currentSeriesList.isEmpty()) {
            stopLoop();
            return;
        }
        if (currentIndex >= currentSeriesList.size()) {
            // End ke baad dobara shuru se loop
            currentIndex = 0;
        }

        activeSearchPattern = currentSeriesList.get(currentIndex);
        updateStatusText();
        pushNumberToLiveWeb(activeSearchPattern);

        currentIndex++;
        // Normal human-like speed without skipping numbers
        loopHandler.postDelayed(this::runNextInLoop, 1800L);
    }

    private void checkAndHandleCandidate(String elevenDigitCandidate, String pattern) {
        if (!TextUtils.isEmpty(pattern)
