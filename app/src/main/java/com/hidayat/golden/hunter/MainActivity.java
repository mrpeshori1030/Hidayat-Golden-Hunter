package com.hidayat.golden.hunter;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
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
        setContentView(R.layout.activity_main);

        spinnerPrefix = findViewById(R.id.spinnerPrefix);
        etPattern = findViewById(R.id.etPattern);
        tvStatus = findViewById(R.id.tvStatus);
        btnStartHunt = findViewById(R.id.btnStartHunt);
        btnStopHunt = findViewById(R.id.btnStopHunt);
        btnOpenSite = findViewById(R.id.btnOpenSite);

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
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_live_website, null);
        builder.setView(dialogView);

        WebView webView = dialogView.findViewById(R.id.webViewUfone);
        Button btnClose = dialogView.findViewById(R.id.btnCloseDialog);
        Button btnBrowser = dialogView.findViewById(R.id.btnOpenExternal);

        if (webView != null) {
            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            webView.setWebViewClient(new WebViewClient());
            webView.loadUrl(UFONE_GOLDEN_URL);
        }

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
