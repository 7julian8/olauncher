package com.minimal.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int COLS = 4;

    private static class App {
        String label;
        String lower;
        String pkg;
        String cls;
        ResolveInfo ri;
        Drawable icon;
        boolean pinned;

        String id() {
            return pkg + "/" + cls;
        }
    }

    private static class Holder {
        ImageView icon;
        TextView name;
    }

    private final List<App> all = new ArrayList<App>();
    private final List<App> shown = new ArrayList<App>();

    private SharedPreferences prefs;
    private boolean dark, grid, hasBg;
    private int fg, dim, builtRev;

    private AbsListView list;
    private EditText search;
    private BaseAdapter adapter;
    private WheelView wheel;
    private TextView clock, date, weatherView;

    private int scrollState = AbsListView.OnScrollListener.SCROLL_STATE_IDLE;
    private int lastFirst = -1;
    private boolean wheelActive = false;
    private int lastWheelStep = -1;

    private final Handler handler = new Handler();
    private SimpleDateFormat timeFmt, dateFmt;
    private String lastDate = "";
    private boolean fetching = false;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateClock(true);
            handler.postDelayed(this, 1000 - (System.currentTimeMillis() % 1000));
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            loadApps();
        }
    };

    // ------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle b) {
        prefs = Util.prefs(this);
        builtRev = prefs.getInt("rev", 0);
        dark = prefs.getBoolean("dark", true);
        grid = "grid".equals(prefs.getString("layout", "list"));
        setTheme(dark ? R.style.Dark : R.style.Light);
        super.onCreate(b);

        fg = Util.fg(dark);
        dim = Util.dim(dark);
        hasBg = Util.applyBackground(this, dark);

        buildUi();

        if (!dark) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10 /* light nav bar, API 26+ */);
        }

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(packageReceiver, f);

        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs.getInt("rev", 0) != builtRev) {
            recreate();
            return;
        }
        if (!prefs.getBoolean("setup_done", false)) {
            startActivity(new Intent(this, SetupActivity.class));
            return;
        }
        timeFmt = new SimpleDateFormat(
                DateFormat.is24HourFormat(this) ? "HH:mm:ss" : "h:mm:ss", Locale.getDefault());
        dateFmt = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault());
        startTicker();
        refreshWeather(false);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(ticker);
        try {
            unregisterReceiver(packageReceiver);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (Intent.ACTION_MAIN.equals(intent.getAction())) {
            search.setText("");
            search.clearFocus();
            hideKeyboard();
            list.setSelection(0);
        }
    }

    @Override
    public void onBackPressed() {
        if (search.length() > 0) search.setText("");
        hideKeyboard();
    }

    // ------------------------------------------------------------ UI

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(28), dp(4), dp(10), dp(8));
        root.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));

        // Top bar with the settings button
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        top.setPadding(0, 0, dp(10), 0);
        GearView gear = new GearView(this);
        gear.setColor(dim);
        gear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(MainActivity.this);
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        top.addView(gear, new LinearLayout.LayoutParams(dp(44), dp(44)));
        col.addView(top, new LinearLayout.LayoutParams(MATCH, WRAP));

        // Clock
        clock = Util.text(this, "", 50, fg);
        clock.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        clock.setIncludeFontPadding(false);
        clock.setSingleLine(true);
        clock.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                Util.heavy(MainActivity.this);
                prefs.edit().putBoolean("dark", !dark).commit();
                Util.bump(MainActivity.this);
                recreate();
                return true;
            }
        });
        col.addView(clock, new LinearLayout.LayoutParams(WRAP, WRAP));

        // Date
        date = Util.text(this, "", 15, dim);
        date.setPadding(dp(2), dp(4), 0, dp(6));
        col.addView(date, new LinearLayout.LayoutParams(WRAP, WRAP));

        // Weather
        weatherView = Util.text(this, "", 15, fg);
        weatherView.setPadding(dp(2), dp(2), 0, dp(16));
        weatherView.setSingleLine(true);
        weatherView.setEllipsize(TextUtils.TruncateAt.END);
        weatherView.setVisibility(View.GONE);
        weatherView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(MainActivity.this);
                refreshWeather(true);
            }
        });
        col.addView(weatherView, new LinearLayout.LayoutParams(WRAP, WRAP));

        // Apps + scroll wheel
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        adapter = new AppAdapter();
        list = createList();
        body.addView(list, new LinearLayout.LayoutParams(0, MATCH, 1f));

        wheel = new WheelView(this);
        wheel.setColors((dim & 0x00FFFFFF) | 0x77000000, fg, dark ? 0xFF000000 : 0xFFFFFFFF);
        wheel.setListener(new WheelView.Listener() {
            @Override
            public void onDrag(float p) {
                int n = shown.size();
                if (n == 0) return;
                wheelActive = true;
                int step = grid ? COLS : 1;
                int steps = (n + step - 1) / step;
                int s = Math.round(p * (steps - 1));
                int idx = Math.min(n - 1, s * step);
                wheel.setLabel(labelAt(idx));
                if (s != lastWheelStep) {
                    lastWheelStep = s;
                    list.setSelection(idx);
                    Util.tick(MainActivity.this);
                }
            }

            @Override
            public void onEnd() {
                wheelActive = false;
                lastWheelStep = -1;
            }
        });
        body.addView(wheel, new LinearLayout.LayoutParams(dp(44), MATCH));
        col.addView(body, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        // Search
        search = new EditText(this);
        search.setHint("Search");
        search.setHintTextColor(dim);
        search.setTextColor(fg);
        search.setTextSize(17);
        search.setSingleLine(true);
        search.setBackground(null);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_GO);
        search.setPadding(dp(2), dp(14), dp(14), dp(14));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                filter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        search.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent e) {
                if (!shown.isEmpty()) launch(shown.get(0));
                return true;
            }
        });
        col.addView(search, new LinearLayout.LayoutParams(MATCH, WRAP));

        setContentView(root);
    }

    private AbsListView createList() {
        AbsListView lv;
        if (grid) {
            GridView g = new GridView(this);
            g.setNumColumns(COLS);
            g.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
            g.setVerticalSpacing(dp(8));
            g.setAdapter(adapter);
            lv = g;
        } else {
            ListView l = new ListView(this);
            l.setDivider(null);
            l.setAdapter(adapter);
            lv = l;
        }
        lv.setVerticalScrollBarEnabled(false);
        lv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos >= 0 && pos < shown.size()) launch(shown.get(pos));
            }
        });
        lv.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos >= 0 && pos < shown.size()) showMenu(shown.get(pos));
                return true;
            }
        });
        lv.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(AbsListView v, int state) {
                scrollState = state;
                if (state == SCROLL_STATE_TOUCH_SCROLL) hideKeyboard();
            }

            @Override
            public void onScroll(AbsListView v, int first, int visible, int total) {
                // setOnScrollListener fires this immediately, before the wheel exists.
                if (wheel == null) return;
                if (!wheelActive) {
                    if (total > visible) {
                        wheel.setProgress(Math.min(1f, first / (float) (total - visible)));
                    } else {
                        wheel.setProgress(0f);
                    }
                }
                if (first != lastFirst) {
                    if (lastFirst != -1 && scrollState != SCROLL_STATE_IDLE && !wheelActive) {
                        Util.tick(MainActivity.this);
                    }
                    lastFirst = first;
                }
            }
        });
        return lv;
    }

    // ------------------------------------------------------------ clock

    private void startTicker() {
        handler.removeCallbacks(ticker);
        updateClock(false);
        handler.postDelayed(ticker, 1000 - (System.currentTimeMillis() % 1000));
    }

    private void updateClock(boolean vibrate) {
        Date now = new Date();
        clock.setText(timeFmt.format(now));
        String d = dateFmt.format(now);
        if (!d.equals(lastDate)) {
            lastDate = d;
            date.setText(d);
        }
        if (vibrate && prefs.getBoolean("vib_sec", true)) Util.vib(this, 12);
    }

    // ------------------------------------------------------------ weather

    private void refreshWeather(final boolean force) {
        if (!prefs.getBoolean("weather_on", false)) {
            weatherView.setVisibility(View.GONE);
            return;
        }
        weatherView.setVisibility(View.VISIBLE);
        String key = prefs.getString("owm_key", "").trim();
        String city = prefs.getString("owm_city", "").trim();
        String units = prefs.getString("units", Util.defaultUnits());
        if (key.length() == 0 || city.length() == 0) {
            weatherView.setText("Add your weather details in settings");
            return;
        }
        String sig = Util.weatherSig(prefs);
        String cached = prefs.getString("w_text", "");
        long age = System.currentTimeMillis() - prefs.getLong("w_time", 0);
        final boolean haveCache = sig.equals(prefs.getString("w_sig", "")) && cached.length() > 0;
        weatherView.setText(haveCache ? cached : "Loading weather\u2026");
        if (!force && haveCache && age < 20L * 60L * 1000L) return;
        if (fetching) return;
        fetching = true;
        Weather.fetch(key, city, units, new Weather.Callback() {
            @Override
            public void done(String text, String error) {
                fetching = false;
                if (isFinishing() || isDestroyed()) return;
                if (text != null) {
                    Util.cacheWeather(MainActivity.this, text);
                    weatherView.setText(text);
                } else {
                    if (!haveCache) weatherView.setText("Weather unavailable");
                    if (force || !haveCache) {
                        Toast.makeText(MainActivity.this, error, Toast.LENGTH_LONG).show();
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------ apps

    private List<String> getPins() {
        List<String> out = new ArrayList<String>();
        String s = prefs.getString("pins", "");
        for (String part : s.split("\n")) {
            if (part.length() > 0) out.add(part);
        }
        return out;
    }

    private void savePins(List<String> pins) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pins.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(pins.get(i));
        }
        prefs.edit().putString("pins", sb.toString()).commit();
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = pm.queryIntentActivities(main, 0);
        List<App> sorted = new ArrayList<App>();
        for (ResolveInfo ri : infos) {
            if (ri.activityInfo.packageName.equals(getPackageName())) continue;
            App a = new App();
            a.label = String.valueOf(ri.loadLabel(pm));
            a.lower = a.label.toLowerCase(Locale.getDefault());
            a.pkg = ri.activityInfo.packageName;
            a.cls = ri.activityInfo.name;
            a.ri = ri;
            sorted.add(a);
        }
        Collections.sort(sorted, new Comparator<App>() {
            @Override
            public int compare(App x, App y) {
                return x.lower.compareTo(y.lower);
            }
        });

        all.clear();
        List<String> pins = getPins();
        for (String id : pins) {
            for (App a : sorted) {
                if (a.id().equals(id)) {
                    a.pinned = true;
                    all.add(a);
                    break;
                }
            }
        }
        for (App a : sorted) {
            if (!a.pinned) all.add(a);
        }
        filter();
    }

    private void filter() {
        String q = search == null ? ""
                : search.getText().toString().trim().toLowerCase(Locale.getDefault());
        shown.clear();
        if (q.length() == 0) {
            shown.addAll(all);
        } else {
            for (App a : all) if (a.lower.startsWith(q)) shown.add(a);
            for (App a : all) if (!a.lower.startsWith(q) && a.lower.contains(q)) shown.add(a);
        }
        adapter.notifyDataSetChanged();
    }

    private String labelAt(int idx) {
        if (idx < 0 || idx >= shown.size()) return "";
        App a = shown.get(idx);
        if (a.pinned) return "\u2605";
        if (a.label.length() == 0) return "";
        return String.valueOf(Character.toUpperCase(a.label.charAt(0)));
    }

    private CharSequence labelText(App a) {
        if (!a.pinned) return a.label;
        SpannableString s = new SpannableString(a.label + "  \u2605");
        int st = a.label.length() + 2;
        s.setSpan(new ForegroundColorSpan(dim), st, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new RelativeSizeSpan(0.7f), st, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    // ------------------------------------------------------------ actions

    private void launch(App a) {
        Util.click(this);
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setComponent(new ComponentName(a.pkg, a.cls));
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
            search.setText("");
            hideKeyboard();
        } catch (Exception e) {
            Toast.makeText(this, "Can't open " + a.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void showMenu(final App a) {
        Util.heavy(this);
        CharSequence[] items = {a.pinned ? "Unpin" : "Pin to top", "App info", "Uninstall"};
        new AlertDialog.Builder(this)
                .setTitle(a.label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            List<String> pins = getPins();
                            String id = a.id();
                            if (pins.contains(id)) pins.remove(id);
                            else pins.add(id);
                            savePins(pins);
                            Util.success(MainActivity.this);
                            loadApps();
                            return;
                        }
                        Uri uri = Uri.parse("package:" + a.pkg);
                        try {
                            if (which == 1) {
                                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri));
                            } else {
                                startActivity(new Intent(Intent.ACTION_DELETE, uri));
                            }
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this, "Not available", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .show();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && search != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    private int dp(int v) {
        return Util.dp(this, v);
    }

    // ------------------------------------------------------------ adapter

    private class AppAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shown.size();
        }

        @Override
        public Object getItem(int p) {
            return shown.get(p);
        }

        @Override
        public long getItemId(int p) {
            return p;
        }

        @Override
        public View getView(int p, View v, ViewGroup parent) {
            App a = shown.get(p);
            if (!grid) {
                TextView t = (TextView) v;
                if (t == null) {
                    t = new TextView(MainActivity.this);
                    t.setTextSize(22);
                    t.setTextColor(fg);
                    t.setSingleLine(true);
                    t.setEllipsize(TextUtils.TruncateAt.END);
                    t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
                    t.setPadding(dp(2), dp(11), dp(2), dp(11));
                }
                t.setText(labelText(a));
                return t;
            }

            Holder h;
            if (v == null) {
                LinearLayout cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(dp(2), dp(8), dp(2), dp(6));
                h = new Holder();
                h.icon = new ImageView(MainActivity.this);
                cell.addView(h.icon, new LinearLayout.LayoutParams(dp(46), dp(46)));
                h.name = new TextView(MainActivity.this);
                h.name.setTextSize(11);
                h.name.setTextColor(fg);
                h.name.setSingleLine(true);
                h.name.setEllipsize(TextUtils.TruncateAt.END);
                h.name.setGravity(Gravity.CENTER);
                h.name.setPadding(0, dp(5), 0, 0);
                cell.addView(h.name, new LinearLayout.LayoutParams(MATCH, WRAP));
                cell.setTag(h);
                v = cell;
            } else {
                h = (Holder) v.getTag();
            }
            if (a.icon == null) a.icon = a.ri.loadIcon(getPackageManager());
            h.icon.setImageDrawable(a.icon);
            h.name.setText(labelText(a));
            return v;
        }
    }
}
