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
    private final int gold = Color.rgb(212,175,55);
    private final int black = Color.rgb(10,10,10);
    private boolean multiProfileSupported;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("bodex_profiles", MODE_PRIVATE);
        profile = prefs.getString("active_profile", "Default");
        multiProfileSupported = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE);
        buildUi();
        createWebView();
        load("https://www.google.com");
        if (!multiProfileSupported) Toast.makeText(this, "العزل المستقل غير مدعوم. حدّث Android System WebView أو Chrome.", Toast.LENGTH_LONG).show();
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
        Button settings = button("TEST SETTINGS");
        actions.addView(back); actions.addView(forward); actions.addView(home); actions.addView(profiles);
        root.addView(actions);
        LinearLayout settingsRow = new LinearLayout(this);
        settingsRow.setGravity(Gravity.CENTER);
        settingsRow.addView(settings);
        root.addView(settingsRow);
        back.setOnClickListener(v -> { if (web != null && web.canGoBack()) web.goBack(); });
        forward.setOnClickListener(v -> { if (web != null && web.canGoForward()) web.goForward(); });
        home.setOnClickListener(v -> load("https://www.google.com"));
        profiles.setOnClickListener(v -> chooseProfile());
        settings.setOnClickListener(v -> showTestSettings());
        setContentView(root);
    }

    private String key(String name) { return profile + "_" + name; }
    private String getSetting(String name, String fallback) { return prefs.getString(key(name), fallback); }

    private void createWebView() {
        web = new WebView(this);
        if (!"Default".equals(profile) && multiProfileSupported) WebViewCompat.setProfile(web, profile);
        web.setBackgroundColor(Color.WHITE);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setSupportMultipleWindows(false);
        web.getSettings().setUseWideViewPort(true);
        web.getSettings().setLoadWithOverviewMode(false);
        String uaMode = getSetting("ua", "android");
        if ("desktop".equals(uaMode)) {
            web.getSettings().setUserAgentString("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");
        } else {
            web.getSettings().setUserAgentString(WebSettingsHolder.DEFAULT_UA);
        }
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                if (address != null) address.setText(url);
                applyPageTestOverrides(view);
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void applyPageTestOverrides(WebView view) {
        String width = getSetting("width", "device");
        String language = getSetting("language", "en-US");
        String viewport = "device".equals(width) ? "width=device-width, initial-scale=1" : "width=" + width + ", initial-scale=1";
        String lang = language.replace("\\", "").replace("'", "");
        String js = "(function(){try{var m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}m.content='" + viewport + "';" +
            "try{Object.defineProperty(navigator,'language',{get:function(){return '" + lang + "';}});Object.defineProperty(navigator,'languages',{get:function(){return ['" + lang + "'];}});}catch(e){}" +
            "}catch(e){}})();";
        view.evaluateJavascript(js, null);
    }

    private static class WebSettingsHolder {
        static final String DEFAULT_UA = android.webkit.WebSettings.getDefaultUserAgent(null);
    }

    private void showTestSettings() {
        String[] ua = {"Android WebView (default)", "Desktop Chrome (layout test)"};
        String currentUa = getSetting("ua", "android");
        int selectedUa = "desktop".equals(currentUa) ? 1 : 0;
        String[] widths = {"Device width", "360 px", "390 px", "412 px", "768 px", "1024 px"};
        String[] widthValues = {"device", "360", "390", "412", "768", "1024"};
        String currentWidth = getSetting("width", "device");
        int selectedWidth = 0;
        for (int i=0;i<widthValues.length;i++) if (widthValues[i].equals(currentWidth)) selectedWidth=i;
        String[] langs = {"English (US)", "English (UK)", "Arabic", "French"};
        String[] langValues = {"en-US", "en-GB", "ar", "fr-FR"};
        String currentLang = getSetting("language", "en-US");
        int selectedLang = 0;
        for (int i=0;i<langValues.length;i++) if (langValues[i].equals(currentLang)) selectedLang=i;
        LinearLayout panel = new LinearLayout(this);
        panel.setPadding(24,12,24,4);
        panel.setOrientation(LinearLayout.VERTICAL);
        TextView a = new TextView(this); a.setText("Browser presentation (testing only)"); panel.addView(a);
        final int[] uaChoice = {selectedUa};
        final int[] widthChoice = {selectedWidth};
        final int[] langChoice = {selectedLang};
        Button uaButton = button(ua[selectedUa]);
        Button widthButton = button(widths[selectedWidth]);
        Button langButton = button(langs[selectedLang]);
        panel.addView(uaButton); panel.addView(widthButton); panel.addView(langButton);
        uaButton.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("User-Agent mode").setSingleChoiceItems(ua, uaChoice[0], (d,w) -> {uaChoice[0]=w;uaButton.setText(ua[w]);d.dismiss();}).show());
        widthButton.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("Viewport width").setSingleChoiceItems(widths, widthChoice[0], (d,w) -> {widthChoice[0]=w;widthButton.setText(widths[w]);d.dismiss();}).show());
        langButton.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("Page language override").setSingleChoiceItems(langs, langChoice[0], (d,w) -> {langChoice[0]=w;langButton.setText(langs[w]);d.dismiss();}).show());
        new android.app.AlertDialog.Builder(this).setTitle("Profile test settings: " + profile).setView(panel)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save & reload", (d,w) -> {
                prefs.edit().putString(key("ua"), uaChoice[0]==1 ? "desktop" : "android")
                    .putString(key("width"), widthValues[widthChoice[0]])
                    .putString(key("language"), langValues[langChoice[0]]).apply();
                recreateWebViewAtCurrentPage();
            }).show();
    }

    private void recreateWebViewAtCurrentPage() {
        String url = web != null ? web.getUrl() : "https://www.google.com";
        destroyWebView();
        createWebView();
        load(url == null ? "https://www.google.com" : url);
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
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private void navigate() {
        String value = address.getText().toString().trim();
        if (value.isEmpty()) return;
        if (!value.contains(" ") && value.contains(".")) {
            if (!value.startsWith("http://") && !value.startsWith("https://")) value = "https://" + value;
        } else value = "https://www.google.com/search?q=" + android.net.Uri.encode(value);
        load(value);
    }
    private void load(String url) { if (web != null) web.loadUrl(url); }

    private Set<String> getSavedProfiles() { return new HashSet<>(prefs.getStringSet("profile_names", new HashSet<String>())); }
    private List<String> getProfileChoices() {
        List<String> names = new ArrayList<>(); names.add("Default"); names.addAll(getSavedProfiles()); return names;
    }
    private void chooseProfile() {
        List<String> choices = getProfileChoices();
        new android.app.AlertDialog.Builder(this).setTitle(multiProfileSupported ? "Browser profiles" : "Profiles (isolation unavailable)")
            .setItems(choices.toArray(new String[0]), (dialog, which) -> switchProfile(choices.get(which)))
            .setPositiveButton("New profile", (dialog, which) -> createProfile())
            .setNeutralButton("Delete active", (dialog, which) -> deleteActiveProfile()).show();
    }
    private void createProfile() {
        if (!multiProfileSupported) { Toast.makeText(this, "حدّث Android System WebView أو Chrome لتفعيل العزل.", Toast.LENGTH_LONG).show(); return; }
        EditText nameInput = new EditText(this);
        nameInput.setHint("Profile name");
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        new android.app.AlertDialog.Builder(this).setTitle("Create browser profile").setView(nameInput)
            .setNegativeButton("Cancel", null).setPositiveButton("Create", (dialog, which) -> {
                String label = nameInput.getText().toString().trim();
                if (label.isEmpty() || "Default".equalsIgnoreCase(label)) { Toast.makeText(this, "Enter a valid profile name.", Toast.LENGTH_SHORT).show(); return; }
                String id = "p_" + label.toLowerCase().replaceAll("[^a-z0-9_]", "_");
                if (getSavedProfiles().contains(id)) { Toast.makeText(this, "That profile already exists.", Toast.LENGTH_SHORT).show(); return; }
                Set<String> names = getSavedProfiles(); names.add(id);
                prefs.edit().putStringSet("profile_names", names).apply();
                switchProfile(id);
            }).show();
    }
    private void switchProfile(String next) {
        if (next.equals(profile)) return;
        if (!"Default".equals(next) && !multiProfileSupported) { Toast.makeText(this, "Multi-profile is not supported by this WebView.", Toast.LENGTH_LONG).show(); return; }
        destroyWebView();
        profile = next;
        prefs.edit().putString("active_profile", profile).apply();
        profileLabel.setText("Profile: " + profile);
        createWebView();
        load("https://www.google.com");
        Toast.makeText(this, "Switched to " + profile, Toast.LENGTH_SHORT).show();
    }
    private void deleteActiveProfile() {
        if ("Default".equals(profile)) { Toast.makeText(this, "Default profile cannot be deleted.", Toast.LENGTH_SHORT).show(); return; }
        if (!multiProfileSupported) return;
        final String deleting = profile;
        switchProfile("Default");
        try {
            boolean deleted = ProfileStore.getInstance().deleteProfile(deleting);
            Set<String> names = getSavedProfiles(); names.remove(deleting);
            prefs.edit().putStringSet("profile_names", names).remove(deleting + "_ua").remove(deleting + "_width").remove(deleting + "_language").apply();
            Toast.makeText(this, deleted ? "Profile data deleted." : "Profile not found.", Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(this, "Could not delete profile data: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() { destroyWebView(); super.onDestroy(); }
}