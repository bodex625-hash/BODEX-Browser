package com.bodex.browser;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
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
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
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
    private static class BrowserTab {
        WebView view;
        String title = "New tab";
        String url = "https://bodex-check-dns.bodex625.workers.dev/";
    }

    private final ArrayList<BrowserTab> tabs = new ArrayList<>();
    private int activeTab = 0;
    private WebView web;
    private EditText address;
    private TextView profileLabel;
    private LinearLayout root, tabStrip;
    private FrameLayout webContainer;
    private String profile = "Default";
    private SharedPreferences prefs;
    private final int gold = Color.rgb(212,175,55);
    private final int black = Color.rgb(18,18,18);
    private boolean multiProfileSupported;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("bodex_profiles", MODE_PRIVATE);
        profile = prefs.getString("active_profile", "Default");
        multiProfileSupported = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE);
        buildUi();
        addTab("https://bodex-check-dns.bodex625.workers.dev/");
        if (!multiProfileSupported) Toast.makeText(this, "العزل بين الملفات قد لا يكون مدعوماً في إصدار WebView الحالي.", Toast.LENGTH_LONG).show();
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); return t;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value); b.setTextColor(gold);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(42,42,42)));
        return b;
    }

    private TextView toolbarIcon(String symbol) {
        TextView v = text(symbol, 22, Color.WHITE);
        v.setBackgroundResource(android.R.drawable.list_selector_background);
        return v;
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(black);

        // Compact Chrome-style mobile toolbar: omnibox, tabs, and menu.
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(8), dp(5), dp(6), dp(5));
        toolbar.setBackgroundColor(Color.rgb(32,33,36));

        LinearLayout omnibox = new LinearLayout(this);
        omnibox.setGravity(Gravity.CENTER_VERTICAL);
        omnibox.setOrientation(LinearLayout.HORIZONTAL);
        omnibox.setPadding(dp(10), 0, dp(8), 0);
        omnibox.setBackground(createOmniboxBackground());
        TextView searchIcon = text("⌕", 21, Color.LTGRAY);
        omnibox.addView(searchIcon, new LinearLayout.LayoutParams(dp(27), dp(40)));
        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextSize(14);
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(Color.LTGRAY);
        address.setHint("Search or enter address");
        address.setPadding(dp(4), 0, dp(4), 0);
        address.setBackgroundColor(Color.TRANSPARENT);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        address.setSelectAllOnFocus(true);
        omnibox.addView(address, new LinearLayout.LayoutParams(0, dp(42), 1));
        LinearLayout.LayoutParams omniLp = new LinearLayout.LayoutParams(0, dp(44), 1);
        omniLp.rightMargin = dp(7);
        toolbar.addView(omnibox, omniLp);

        TextView tabsButton = toolbarIcon("▢");
        tabsButton.setTextSize(20);
        toolbar.addView(tabsButton, new LinearLayout.LayoutParams(dp(40), dp(44)));
        tabsButton.setOnClickListener(v -> showTabSwitcher());

        TextView menuButton = toolbarIcon("⋮");
        toolbar.addView(menuButton, new LinearLayout.LayoutParams(dp(34), dp(44)));
        menuButton.setOnClickListener(v -> showBrowserMenu());

        address.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_GO) { navigate(); return true; }
            return false;
        });
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(56)));

        webContainer = new FrameLayout(this);
        root.addView(webContainer, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private android.graphics.drawable.Drawable createOmniboxBackground() {
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(Color.rgb(60,64,67));
        bg.setCornerRadius(dp(24));
        return bg;
    }

    private String key(String name) { return profile + "_" + name; }
    private String getSetting(String name, String fallback) { return prefs.getString(key(name), fallback); }

    private WebView buildWebView(BrowserTab tab) {
        WebView view = new WebView(this);
        if (!"Default".equals(profile) && multiProfileSupported) WebViewCompat.setProfile(view, profile);
        view.setBackgroundColor(Color.WHITE);
        view.getSettings().setJavaScriptEnabled(true);
        view.getSettings().setDomStorageEnabled(true);
        view.getSettings().setSupportMultipleWindows(false);
        view.getSettings().setUseWideViewPort(true);
        view.getSettings().setLoadWithOverviewMode(false);
        String selectedUa = getSelectedUserAgent();
        if (selectedUa != null && !selectedUa.isEmpty()) view.getSettings().setUserAgentString(selectedUa);
        view.setWebChromeClient(new WebChromeClient() {
            @Override public void onReceivedTitle(WebView v, String title) {
                if (tab == currentTab()) { tab.title = title == null || title.isEmpty() ? "Tab" : title; refreshTabs(); }
            }
        });
        view.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                tab.url = url;
                if (tab == currentTab() && address != null) address.setText(url);
                refreshTabs();
            }
            @Override public void onPageFinished(WebView v, String url) {
                tab.url = url;
                if (tab == currentTab() && address != null) address.setText(url);
                applyPageTestOverrides(v);
            }
        });
        return view;
    }

    private BrowserTab currentTab() {
        return tabs.isEmpty() ? null : tabs.get(activeTab);
    }

    private void addTab(String url) {
        BrowserTab tab = new BrowserTab();
        tab.url = url;
        tab.view = buildWebView(tab);
        tabs.add(tab);
        activeTab = tabs.size() - 1;
        webContainer.addView(tab.view, new FrameLayout.LayoutParams(-1, -1));
        web = tab.view;
        for (int i=0;i<tabs.size()-1;i++) tabs.get(i).view.setVisibility(android.view.View.GONE);
        load(url);
        refreshTabs();
    }

    private void switchTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        activeTab = index;
        for (int i=0;i<tabs.size();i++) tabs.get(i).view.setVisibility(i == index ? android.view.View.VISIBLE : android.view.View.GONE);
        web = tabs.get(index).view;
        address.setText(tabs.get(index).url);
        refreshTabs();
    }

    private void closeTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        BrowserTab removed = tabs.remove(index);
        webContainer.removeView(removed.view);
        removed.view.stopLoading(); removed.view.loadUrl("about:blank"); removed.view.destroy();
        if (tabs.isEmpty()) { addTab("https://bodex-check-dns.bodex625.workers.dev/"); return; }
        if (activeTab >= tabs.size()) activeTab = tabs.size()-1;
        else if (index < activeTab) activeTab--;
        switchTab(activeTab);
    }

    private void refreshTabs() {
        if (tabStrip == null) return;
        tabStrip.removeAllViews();
        for (int i=0;i<tabs.size();i++) {
            final int index = i;
            LinearLayout chip = new LinearLayout(this);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(8), 0, dp(5), 0);
            chip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(i == activeTab ? Color.rgb(75,62,28) : Color.rgb(38,38,38)));
            TextView title = text(shortTitle(tabs.get(i).title), 12, i == activeTab ? gold : Color.LTGRAY);
            chip.addView(title, new LinearLayout.LayoutParams(dp(105), dp(34)));
            TextView close = text("×", 18, Color.LTGRAY);
            chip.addView(close, new LinearLayout.LayoutParams(dp(25), dp(34)));
            title.setOnClickListener(v -> switchTab(index));
            close.setOnClickListener(v -> closeTab(index));
            chip.setOnClickListener(v -> switchTab(index));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(36));
            lp.setMargins(dp(3), 0, dp(3), 0);
            tabStrip.addView(chip, lp);
        }
    }

    private String shortTitle(String title) {
        if (title == null || title.trim().isEmpty()) return "New tab";
        return title.length() > 13 ? title.substring(0, 12) + "…" : title;
    }

    private void showTabSwitcher() {
        String[] names = new String[tabs.size()];
        for (int i=0;i<tabs.size();i++) names[i] = (i == activeTab ? "✓ " : "") + shortTitle(tabs.get(i).title);
        new android.app.AlertDialog.Builder(this).setTitle("Tabs (" + tabs.size() + ")")
            .setItems(names, (d, which) -> switchTab(which))
            .setPositiveButton("New tab", (d,w) -> addTab("https://bodex-check-dns.bodex625.workers.dev/"))
            .setNegativeButton("Close current", (d,w) -> closeTab(activeTab)).show();
    }

    private void showBrowserMenu() {
        String[] items = {"New tab", "Back", "Forward", "Reload", "Home", "Profiles", "Test settings"};
        new android.app.AlertDialog.Builder(this).setItems(items, (d, which) -> {
            if (which == 0) addTab("https://bodex-check-dns.bodex625.workers.dev/");
            else if (which == 1 && web != null && web.canGoBack()) web.goBack();
            else if (which == 2 && web != null && web.canGoForward()) web.goForward();
            else if (which == 3 && web != null) web.reload();
            else if (which == 4) load("https://bodex-check-dns.bodex625.workers.dev/");
            else if (which == 5) chooseProfile();
            else if (which == 6) showTestSettings();
        }).show();
    }

    private void applyPageTestOverrides(WebView view) {
        String width = getSetting("width", "device");
        String language = getSetting("language", "en-US");
        String viewport = "device".equals(width) ? "width=device-width, initial-scale=1" : "width=" + width + ", initial-scale=1";
        String lang = language.replace("\\", "").replace("'", "");
        String js = "(function(){try{var m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}m.content='" + viewport + "';try{Object.defineProperty(navigator,'language',{get:function(){return '" + lang + "';}});Object.defineProperty(navigator,'languages',{get:function(){return ['" + lang + "'];}});}catch(e){}}catch(e){}})();";
        view.evaluateJavascript(js, null);
    }

    private static final String[] UA_LABELS = {
        "Default device", "Samsung Galaxy · Android Chrome", "Google Pixel · Android Chrome",
        "Android Chrome · Generic", "iPhone · Safari (compatibility test)",
        "Windows · Chrome (compatibility test)", "macOS · Safari (compatibility test)", "Custom User-Agent"
    };
    private static final String[] UA_VALUES = {
        "",
        "Mozilla/5.0 (Linux; Android 14; SM-S918B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 13; Android Device) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        "Mozilla/5.0 (iPhone; CPU iPhone OS 17_6 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.6 Mobile/15E148 Safari/604.1",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_6) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.6 Safari/605.1.15",
        ""
    };
    private int getUaIndex() {
        int old = "desktop".equals(getSetting("ua", "android")) ? 5 : 0;
        try { return Math.max(0, Math.min(7, Integer.parseInt(getSetting("ua_preset", String.valueOf(old))))); }
        catch (Exception e) { return old; }
    }
    private String getSelectedUserAgent() {
        int index = getUaIndex();
        if (index == 7) return getSetting("ua_custom", "");
        return UA_VALUES[index];
    }
    private void showTestSettings() {
        String[] widths = {"Device width", "360 px", "390 px", "412 px", "768 px", "1024 px"};
        String[] widthValues = {"device", "360", "390", "412", "768", "1024"};
        String[] langs = {"English (US)", "English (UK)", "Arabic", "French"};
        String[] langValues = {"en-US", "en-GB", "ar", "fr-FR"};
        final int[] uaChoice = {getUaIndex()};
        final int[] widthChoice = {0};
        final int[] langChoice = {0};
        for(int i=0;i<widthValues.length;i++) if(widthValues[i].equals(getSetting("width","device"))) widthChoice[0]=i;
        for(int i=0;i<langValues.length;i++) if(langValues[i].equals(getSetting("language","en-US"))) langChoice[0]=i;
        LinearLayout panel = new LinearLayout(this); panel.setPadding(dp(16),dp(8),dp(16),0); panel.setOrientation(LinearLayout.VERTICAL);
        Button uaB=button(UA_LABELS[uaChoice[0]]), widthB=button(widths[widthChoice[0]]), langB=button(langs[langChoice[0]]);
        EditText customUa = new EditText(this);
        customUa.setSingleLine(false); customUa.setMinLines(2); customUa.setTextSize(12);
        customUa.setTextColor(Color.WHITE); customUa.setHintTextColor(Color.LTGRAY);
        customUa.setHint("Paste custom User-Agent (optional)");
        customUa.setText(getSetting("ua_custom", ""));
        panel.addView(uaB); panel.addView(widthB); panel.addView(langB); panel.addView(customUa);
        TextView note = text("User-Agent يغيّر تعريف المتصفح المرسل للموقع لاختبار التوافق فقط؛ لا يغيّر نظام الهاتف أو عتاده أو بصمته كاملة.", 11, Color.LTGRAY);
        note.setPadding(0,dp(8),0,dp(4)); panel.addView(note);
        uaB.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("Choose User-Agent").setSingleChoiceItems(UA_LABELS,uaChoice[0],(d,w)->{uaChoice[0]=w;uaB.setText(UA_LABELS[w]);d.dismiss();}).show());
        widthB.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("Viewport width").setSingleChoiceItems(widths,widthChoice[0],(d,w)->{widthChoice[0]=w;widthB.setText(widths[w]);d.dismiss();}).show());
        langB.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("Language").setSingleChoiceItems(langs,langChoice[0],(d,w)->{langChoice[0]=w;langB.setText(langs[w]);d.dismiss();}).show());
        new android.app.AlertDialog.Builder(this).setTitle("Settings · " + profile).setView(panel).setNegativeButton("Cancel",null)
            .setPositiveButton("Save & reload",(d,w)->{
                String custom = customUa.getText().toString().trim();
                if (uaChoice[0] == 7 && custom.isEmpty()) {
                    Toast.makeText(this, "أدخل User-Agent مخصص أو اختر جهازاً جاهزاً.", Toast.LENGTH_LONG).show();
                    return;
                }
                prefs.edit().putString(key("ua_preset"),String.valueOf(uaChoice[0]))
                    .putString(key("ua_custom"),custom)
                    .putString(key("width"),widthValues[widthChoice[0]])
                    .putString(key("language"),langValues[langChoice[0]]).apply();
                for(BrowserTab tab:tabs) {
                    String currentUrl = tab.view.getUrl();
                    String chosenUa = getSelectedUserAgent();
                    tab.view.getSettings().setUserAgentString(chosenUa.isEmpty() ? null : chosenUa);
                    if (currentUrl != null) tab.view.loadUrl(currentUrl);
                }
            }).show();
    }

    private void navigate() {
        String value = address.getText().toString().trim();
        if (value.isEmpty()) return;
        if (!value.contains(" ") && (value.contains(".") || value.startsWith("http://") || value.startsWith("https://"))) {
            if (!value.startsWith("http://") && !value.startsWith("https://")) value = "https://" + value;
        } else value = "https://www.google.com/search?q=" + android.net.Uri.encode(value);
        load(value);
    }
    private void load(String url) { if (web != null) { web.loadUrl(url); if(currentTab()!=null) currentTab().url=url; } }

    private Set<String> getSavedProfiles() { return new HashSet<>(prefs.getStringSet("profile_names", new HashSet<String>())); }
    private List<String> getProfileChoices() { List<String> names = new ArrayList<>(); names.add("Default"); names.addAll(getSavedProfiles()); return names; }
    private void chooseProfile() {
        List<String> choices = getProfileChoices();
        new android.app.AlertDialog.Builder(this).setTitle("Browser profiles")
            .setItems(choices.toArray(new String[0]), (dialog, which) -> switchProfile(choices.get(which)))
            .setPositiveButton("New profile", (dialog, which) -> createProfile())
            .setNeutralButton("Delete active", (dialog, which) -> deleteActiveProfile()).show();
    }
    private void createProfile() {
        if (!multiProfileSupported) { Toast.makeText(this, "Multi-profile غير مدعوم في WebView الحالي.", Toast.LENGTH_LONG).show(); return; }
        EditText input = new EditText(this); input.setHint("Profile name"); input.setInputType(InputType.TYPE_CLASS_TEXT);
        new android.app.AlertDialog.Builder(this).setTitle("New profile").setView(input).setNegativeButton("Cancel",null)
            .setPositiveButton("Create",(d,w)->{
                String label=input.getText().toString().trim();
                if(label.isEmpty() || "Default".equalsIgnoreCase(label)) return;
                String id="p_"+label.toLowerCase().replaceAll("[^a-z0-9_]","_");
                Set<String> names=getSavedProfiles();
                if(names.contains(id)) { Toast.makeText(this,"Profile exists",Toast.LENGTH_SHORT).show(); return; }
                names.add(id); prefs.edit().putStringSet("profile_names",names).apply(); switchProfile(id);
            }).show();
    }
    private void switchProfile(String next) {
        if(next.equals(profile)) return;
        if(!"Default".equals(next) && !multiProfileSupported) { Toast.makeText(this,"Multi-profile unavailable",Toast.LENGTH_LONG).show(); return; }
        for(BrowserTab tab:tabs) { webContainer.removeView(tab.view); tab.view.destroy(); }
        tabs.clear(); web=null; profile=next;
        prefs.edit().putString("active_profile",profile).apply();
        if (profileLabel != null) profileLabel.setText(profile);
        addTab("https://bodex-check-dns.bodex625.workers.dev/");
    }
    private void deleteActiveProfile() {
        if("Default".equals(profile)) { Toast.makeText(this,"Default cannot be deleted",Toast.LENGTH_SHORT).show(); return; }
        String deleting=profile; switchProfile("Default");
        try {
            boolean deleted=ProfileStore.getInstance().deleteProfile(deleting);
            Set<String> names=getSavedProfiles(); names.remove(deleting);
            prefs.edit().putStringSet("profile_names",names).remove(deleting+"_ua").remove(deleting+"_ua_preset").remove(deleting+"_ua_custom").remove(deleting+"_width").remove(deleting+"_language").apply();
            Toast.makeText(this,deleted?"Profile data deleted":"Profile not found",Toast.LENGTH_LONG).show();
        } catch(Exception e) { Toast.makeText(this,"Delete failed: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }

    @Override public void onBackPressed() {
        if(web!=null && web.canGoBack()) web.goBack();
        else if(tabs.size()>1) closeTab(activeTab);
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        for(BrowserTab tab:tabs) { tab.view.stopLoading(); tab.view.destroy(); }
        tabs.clear(); super.onDestroy();
    }
}