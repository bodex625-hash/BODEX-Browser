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

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(black);

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.setPadding(dp(10), dp(3), dp(8), dp(3));
        TextView brand = text("B", 21, gold);
        brand.setTypeface(null, Typeface.BOLD);
        brandRow.addView(brand, new LinearLayout.LayoutParams(dp(38), dp(42)));
        profileLabel = text(profile, 12, Color.LTGRAY);
        profileLabel.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.addView(profileLabel, new LinearLayout.LayoutParams(0, dp(42), 1));
        Button profileBtn = button("Profile");
        brandRow.addView(profileBtn);
        profileBtn.setOnClickListener(v -> chooseProfile());
        root.addView(brandRow);

        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabStrip = new LinearLayout(this);
        tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tabStrip.setPadding(dp(5), dp(2), dp(5), dp(5));
        tabScroll.addView(tabStrip);
        root.addView(tabScroll, new LinearLayout.LayoutParams(-1, dp(43)));

        LinearLayout addressRow = new LinearLayout(this);
        addressRow.setGravity(Gravity.CENTER_VERTICAL);
        addressRow.setPadding(dp(8), dp(3), dp(8), dp(5));
        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextSize(14);
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(Color.LTGRAY);
        address.setHint("Search or enter address");
        address.setPadding(dp(14), 0, dp(10), 0);
        address.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(55,55,55)));
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setSelectAllOnFocus(true);
        addressRow.addView(address, new LinearLayout.LayoutParams(0, dp(46), 1));
        Button go = button("Go");
        addressRow.addView(go);
        go.setOnClickListener(v -> navigate());
        address.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_GO) { navigate(); return true; }
            return false;
        });
        root.addView(addressRow);

        webContainer = new FrameLayout(this);
        root.addView(webContainer, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER);
        bottom.setPadding(dp(4), dp(3), dp(4), dp(5));
        Button back = button("‹");
        Button forward = button("›");
        Button home = button("⌂");
        Button newTab = button("+");
        Button tabCount = button("1");
        Button menu = button("⋮");
        bottom.addView(back, new LinearLayout.LayoutParams(0, dp(48), 1));
        bottom.addView(forward, new LinearLayout.LayoutParams(0, dp(48), 1));
        bottom.addView(home, new LinearLayout.LayoutParams(0, dp(48), 1));
        bottom.addView(newTab, new LinearLayout.LayoutParams(0, dp(48), 1));
        bottom.addView(tabCount, new LinearLayout.LayoutParams(0, dp(48), 1));
        bottom.addView(menu, new LinearLayout.LayoutParams(0, dp(48), 1));
        root.addView(bottom);
        back.setOnClickListener(v -> { if (web != null && web.canGoBack()) web.goBack(); });
        forward.setOnClickListener(v -> { if (web != null && web.canGoForward()) web.goForward(); });
        home.setOnClickListener(v -> load("https://bodex-check-dns.bodex625.workers.dev/"));
        newTab.setOnClickListener(v -> addTab("https://bodex-check-dns.bodex625.workers.dev/"));
        tabCount.setOnClickListener(v -> showTabSwitcher());
        menu.setOnClickListener(v -> showBrowserMenu());
        setContentView(root);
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
        if ("desktop".equals(getSetting("ua", "android"))) {
            view.getSettings().setUserAgentString("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");
        }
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
        String[] items = {"New tab", "Reload", "Bookmarks / Home", "Profiles", "Test settings"};
        new android.app.AlertDialog.Builder(this).setItems(items, (d, which) -> {
            if (which == 0) addTab("https://bodex-check-dns.bodex625.workers.dev/");
            else if (which == 1 && web != null) web.reload();
            else if (which == 2) load("https://bodex-check-dns.bodex625.workers.dev/");
            else if (which == 3) chooseProfile();
            else showTestSettings();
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

    private void showTestSettings() {
        String[] ua = {"Android WebView (default)", "Desktop Chrome (layout test)"};
        String[] widths = {"Device width", "360 px", "390 px", "412 px", "768 px", "1024 px"};
        String[] widthValues = {"device", "360", "390", "412", "768", "1024"};
        String[] langs = {"English (US)", "English (UK)", "Arabic", "French"};
        String[] langValues = {"en-US", "en-GB", "ar", "fr-FR"};
        final int[] uaChoice = {"desktop".equals(getSetting("ua","android")) ? 1 : 0};
        final int[] widthChoice = {0};
        final int[] langChoice = {0};
        for(int i=0;i<widthValues.length;i++) if(widthValues[i].equals(getSetting("width","device"))) widthChoice[0]=i;
        for(int i=0;i<langValues.length;i++) if(langValues[i].equals(getSetting("language","en-US"))) langChoice[0]=i;
        LinearLayout panel = new LinearLayout(this); panel.setPadding(dp(16),dp(8),dp(16),0); panel.setOrientation(LinearLayout.VERTICAL);
        Button uaB=button(ua[uaChoice[0]]), widthB=button(widths[widthChoice[0]]), langB=button(langs[langChoice[0]]);
        panel.addView(uaB); panel.addView(widthB); panel.addView(langB);
        uaB.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("User-Agent").setSingleChoiceItems(ua,uaChoice[0],(d,w)->{uaChoice[0]=w;uaB.setText(ua[w]);d.dismiss();}).show());
        widthB.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("Viewport").setSingleChoiceItems(widths,widthChoice[0],(d,w)->{widthChoice[0]=w;widthB.setText(widths[w]);d.dismiss();}).show());
        langB.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("Language").setSingleChoiceItems(langs,langChoice[0],(d,w)->{langChoice[0]=w;langB.setText(langs[w]);d.dismiss();}).show());
        new android.app.AlertDialog.Builder(this).setTitle("Settings · " + profile).setView(panel).setNegativeButton("Cancel",null)
            .setPositiveButton("Save & reload",(d,w)->{
                prefs.edit().putString(key("ua"),uaChoice[0]==1?"desktop":"android").putString(key("width"),widthValues[widthChoice[0]]).putString(key("language"),langValues[langChoice[0]]).apply();
                for(BrowserTab tab:tabs) { String u=tab.view.getUrl(); tab.view.reload(); }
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
        profileLabel.setText(profile);
        addTab("https://bodex-check-dns.bodex625.workers.dev/");
    }
    private void deleteActiveProfile() {
        if("Default".equals(profile)) { Toast.makeText(this,"Default cannot be deleted",Toast.LENGTH_SHORT).show(); return; }
        String deleting=profile; switchProfile("Default");
        try {
            boolean deleted=ProfileStore.getInstance().deleteProfile(deleting);
            Set<String> names=getSavedProfiles(); names.remove(deleting);
            prefs.edit().putStringSet("profile_names",names).remove(deleting+"_ua").remove(deleting+"_width").remove(deleting+"_language").apply();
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