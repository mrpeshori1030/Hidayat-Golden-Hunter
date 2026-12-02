package com.hidayat.golden.hunter;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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

public class MainActivity extends AppCompatActivity {

    private static final String UFONE_GOLDEN_URL = "https://www.ufone.com/golden-numbers/";

    private Spinner spinnerPrefix;
    private EditText etPattern;
    private TextView tvStatus;
    private Button btnStartHunt;
    private Button btnStopHunt;
    private Button btnOpenSite;

    private boolean isHunting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int layoutId = getResId("activity_main", "layout");
        if (layoutId != 0) {
            setContentView(layoutId);
        }

        spinnerPrefix = findViewById(getResId("spinnerPrefix", "id"));
        etPattern = findViewById(getResId("etPattern", "id"));
        tvStatus = findViewById(getResId("tvStatus", "id"));
        btnStartHunt = findViewById(getResId("btnStartHunt", "id"));
        btnStopHunt = findViewById(getResId("btnStopHunt", "id"));
        btnOpenSite = findViewById(getResId("btnOpenSite", "id"));

        if (spinnerPrefix == null || etPattern == null || tvStatus == null
                || btnStartHunt == null || btnStopHunt == null || btnOpenSite == null) {
            setContentView(buildFallbackUi());
        }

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

        btnStartHunt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startHunting();
            }
        });

        btnStopHunt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopHunting();
            }
        });

        btnOpenSite.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLiveWebsiteDialog();
            }
        });

        updateUiState();
    }

    private int getResId(String name, String defType) {
        return getResources().getIdentifier(name, defType, getPackageName());
    }

    private View buildFallbackUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#0F172A"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 50, 40, 50);
        scrollView.addView(root);

        TextView title = new TextView(this);
        title.setText("Hidayat Golden Hunter");
        title.setTextSize(24f);
        title.setTextColor(Color.parseColor("#FBBF24"));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 30);
        root.addView(title);

        spinnerPrefix = new Spinner(this);
        spinnerPrefix.setBackgroundColor(Color.WHITE);
        root.addView(spinnerPrefix, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        etPattern = new EditText(this);
        etPattern.setHint("Pattern likhein (maslan 786 ya 0101)");
        etPattern.setTextColor(Color.WHITE);
        etPattern.setHintTextColor(Color.parseColor("#94A3B8"));
        etPattern.setBackgroundColor(Color.parseColor("#1E293B"));
        etPattern.setPadding(24, 24, 24, 24);
        LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etParams.topMargin = 24;
        root.addView(etPattern, etParams);

        tvStatus = new TextView(this);
        tvStatus.setText("Status: Ready");
        tvStatus.setTextColor(Color.parseColor("#38BDF8"));
        tvStatus.setTextSize(16f);
        LinearLayout.LayoutParams stParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stParams.topMargin = 24;
        root.addView(tvStatus, stParams);

        btnStartHunt = makeButton("Start Hunting", "#16A34A");
        root.addView(btnStartHunt);

        btnStopHunt = makeButton("Stop Hunting", "#DC2626");
        root.addView(btnStopHunt);

        btnOpenSite = makeButton("Open Ufone Live Website", "#D97706");
        root.addView(btnOpenSite);

        return scrollView;
    }

    private Button makeButton(String text, String colorHex) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(colorHex));
        bg.setCornerRadius(20f);
        btn.setBackground(bg);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = 24;
        btn.setLayoutParams(params);
        return btn;
    }

    private void startHunting() {
        String prefix = spinnerPrefix.getSelectedItem() != null
                ? spinnerPrefix.getSelectedItem().toString().trim()
                : "0333";
        String pattern = etPattern.getText() != null
                ? etPattern.getText().toString().trim()
                : "";

        if (TextUtils.isEmpty(pattern)) {
            etPattern.setError("Pattern likhein");
            Toast.makeText(this, "Pehle number pattern likhein", Toast.LENGTH_SHORT).show();
            return;
        }

        isHunting = true;
        String statusMsg = "Hunting " + prefix + " | Pattern: " + pattern;
        tvStatus.setText("Status: " + statusMsg);

        Intent serviceIntent = new Intent(this, HunterBackgroundService.class);
        serviceIntent.putExtra("status_text", statusMsg);
        serviceIntent.putExtra("prefix", prefix);
        serviceIntent.putExtra("pattern", pattern);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        updateUiState();
        Toast.makeText(this, "Background hunting start ho gayi", Toast.LENGTH_SHORT).show();
    }

    private void stopHunting() {
        isHunting = false;
        tvStatus.setText("Status: Stopped");

        Intent serviceIntent = new Intent(this, HunterBackgroundService.class);
        stopService(serviceIntent);

        updateUiState();
        Toast.makeText(this, "Hunting stop ho gayi", Toast.LENGTH_SHORT).show();
    }

    private void showLiveWebsiteDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        int dialogLayoutId = getResId("dialog_live_website", "layout");
        View dialogView = dialogLayoutId != 0
                ? LayoutInflater.from(this).inflate(dialogLayoutId, null)
                : null;

        WebView webView = null;
        Button btnClose = null;
        Button btnBrowser = null;

        if (dialogView != null) {
            builder.setView(dialogView);
            int wvId = getResId("webViewUfone", "id");
            int clId = getResId("btnCloseDialog", "id");
            int brId = getResId("btnOpenExternal", "id");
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

    private void updateUiState() {
        if (btnStartHunt != null) {
            btnStartHunt.setEnabled(!isHunting);
        }
        if (btnStopHunt != null) {
            btnStopHunt.setEnabled(isHunting);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}
