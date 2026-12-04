package com.bodex.browser;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;

public class MainActivity extends Activity {
    private WebView web;
    private EditText address;
    private TextView profileLabel;
    private String profile = "Default";
    private SharedPreferences prefs;
    private int gold = Color.rgb(212,175,55);
    private int black = Color.rgb(10,10,10);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("bodex_profiles", MODE_PRIVATE);
        profile = prefs.getString("active_profile", "Default");
        buildUi();
        load("https://www.google.com");
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(black);

        TextView brand = new TextView(this);
        brand.setText("BODEX  BROWSER");
        brand.setTextColor(gold);
        brand.setTextSize(20);
        brand.setGravity(Gravity.CENTER);
        brand.setPadding(12,16,12,12);
        root.addView(brand);

        profileLabel = new TextView(this);
        profileLabel.setText("Profile: " + profile);
        profileLabel.setTextColor(gold);
        profileLabel.setGravity(Gravity.CENTER);
        profileLabel.setPadding(8,4,8,8);
        root.addView(profileLabel);

        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(8,4,8,8);
        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(Color.LTGRAY);
        address.setHint("Search or enter website");
        address.setBackgroundColor(Color.rgb(38,38,38));
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        bar.addView(address, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button go = button("GO");
        bar.addView(go);
        go.setOnClickListener(v -> navigate());
        address.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_GO) { navigate(); return true; }
            return false;
        });
        root.addView(bar);

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        Button back = button("‹");
        Button forward = button("›");
        Button home = button("HOME");
        Button profiles = button("PROFILES");
        actions.addView(back); actions.addView(forward); actions.addView(home); actions.addView(profiles);
        root.addView(actions);
        back.setOnClickListener(v -> { if (web != null && web.canGoBack()) web.goBack(); });
        forward.setOnClickListener(v -> { if (web != null && web.canGoForward()) web.goForward(); });
        home.setOnClickListener(v -> load("https://www.google.com"));
        profiles.setOnClickListener(v -> chooseProfile());

        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setSupportMultipleWindows(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                address.setText(url);
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(gold);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(35,35,35)));
        return b;
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void navigate() {
        String value = address.getText().toString().trim();
        if (value.isEmpty()) return;
        if (!value.contains(" ") && value.contains(".")) {
            if (!value.startsWith("http://") && !value.startsWith("https://")) value = "https://" + value;
        } else {
            value = "https://www.google.com/search?q=" + android.net.Uri.encode(value);
        }
        load(value);
    }

    private void load(String url) {
        if (web != null) web.loadUrl(url);
    }

    private void chooseProfile() {
        final String[] choices = {"Default", "Profile 2", "Profile 3", "Profile 4"};
        new android.app.AlertDialog.Builder(this)
            .setTitle("Choose browser profile")
            .setItems(choices, (dialog, which) -> {
                profile = choices[which];
                prefs.edit().putString("active_profile", profile).apply();
                profileLabel.setText("Profile: " + profile);
                Toast.makeText(this, "Selected " + profile, Toast.LENGTH_SHORT).show();
            }).show();
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (web != null) { web.stopLoading(); web.destroy(); }
        super.onDestroy();
    }
}
