package com.bodex.browser;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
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
import android.text.InputType;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import androidx.webkit.ProfileStore;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private WebView web;
    private EditText address;
    private TextView profileLabel;
    private String profile = "Default";
    private SharedPreferences prefs;
    private LinearLayout root;
    private int gold = Color.rgb(212,175,55);
    private int black = Color.rgb(10,10,10);
    private boolean multiProfileSupported;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("bodex_profiles", MODE_PRIVATE);
        profile = prefs.getString("active_profile", "Default");
        multiProfileSupported = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE);
        buildUi();
        createWebView();
        load("https://www.google.com");
        if (!multiProfileSupported) {
            Toast.makeText(this, "العزل المستقل غير مدعوم في إصدار WebView الحالي. حدّث Android System WebView أو Chrome.", Toast.LENGTH_LONG).show();
        }
    }

    private void buildUi() {
        root = new LinearLayout(this);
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
        setContentView(root);
    }

    private void createWebView() {
        web = new WebView(this);
        if (!"Default".equals(profile) && multiProfileSupported) {
            // Must be set before accessing WebSettings, loading a URL, or attaching this WebView.
            WebViewCompat.setProfile(web, profile);
        }
        web.setBackgroundColor(Color.WHITE);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setSupportMultipleWindows(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                if (address != null) address.setText(url);
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void destroyWebView() {
        if (web != null) {
            root.removeView(web);
            web.stopLoading();
            web.loadUrl("about:blank");
            web.clearHistory();
            web.removeAllViews();
            web.destroy();
            web = null;
        }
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

    private Set<String> getSavedProfiles() {
        return new HashSet<>(prefs.getStringSet("profile_names", new HashSet<String>()));
    }

    private List<String> getProfileChoices() {
        List<String> names = new ArrayList<>();
        names.add("Default");
        names.addAll(getSavedProfiles());
        return names;
    }

    private void chooseProfile() {
        List<String> choices = getProfileChoices();
        String[] labels = choices.toArray(new String[0]);
        new android.app.AlertDialog.Builder(this)
            .setTitle(multiProfileSupported ? "Browser profiles" : "Profiles (isolation unavailable)")
            .setItems(labels, (dialog, which) -> switchProfile(choices.get(which)))
            .setPositiveButton("New profile", (dialog, which) -> createProfile())
            .setNeutralButton("Delete active", (dialog, which) -> deleteActiveProfile())
            .show();
    }

    private void createProfile() {
        if (!multiProfileSupported) {
            Toast.makeText(this, "حدّث Android System WebView أو Chrome لتفعيل العزل الحقيقي.", Toast.LENGTH_LONG).show();
            return;
        }
        EditText nameInput = new EditText(this);
        nameInput.setHint("Profile name");
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        new android.app.AlertDialog.Builder(this)
            .setTitle("Create browser profile")
            .setView(nameInput)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", (dialog, which) -> {
                String label = nameInput.getText().toString().trim();
                if (label.isEmpty() || "Default".equalsIgnoreCase(label)) {
                    Toast.makeText(this, "Enter a valid profile name.", Toast.LENGTH_SHORT).show();
                    return;
                }
                String id = "p_" + label.toLowerCase().replaceAll("[^a-z0-9_]", "_");
                if (getSavedProfiles().contains(id)) {
                    Toast.makeText(this, "That profile already exists.", Toast.LENGTH_SHORT).show();
                    return;
                }
                Set<String> names = getSavedProfiles();
                names.add(id);
                prefs.edit().putStringSet("profile_names", names).apply();
                switchProfile(id);
            }).show();
    }

    private void switchProfile(String next) {
        if (next.equals(profile)) return;
        if (!"Default".equals(next) && !multiProfileSupported) {
            Toast.makeText(this, "Multi-profile is not supported by this WebView.", Toast.LENGTH_LONG).show();
            return;
        }
        destroyWebView();
        profile = next;
        prefs.edit().putString("active_profile", profile).apply();
        profileLabel.setText("Profile: " + profile);
        createWebView();
        load("https://www.google.com");
        Toast.makeText(this, "Switched to " + profile, Toast.LENGTH_SHORT).show();
    }

    private void deleteActiveProfile() {
        if ("Default".equals(profile)) {
            Toast.makeText(this, "Default profile cannot be deleted.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!multiProfileSupported) return;
        final String deleting = profile;
        switchProfile("Default");
        try {
            ProfileStore store = ProfileStore.getInstance();
            boolean deleted = store.deleteProfile(deleting);
            Set<String> names = getSavedProfiles();
            names.remove(deleting);
            prefs.edit().putStringSet("profile_names", names).apply();
            Toast.makeText(this, deleted ? "Profile data deletion requested." : "Profile not found.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not delete profile data: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        destroyWebView();
        super.onDestroy();
    }
}
