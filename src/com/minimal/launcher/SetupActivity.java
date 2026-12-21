package com.minimal.launcher;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class SetupActivity extends Activity {

    private static final int REQ_BG = 21;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int FG = 0xFFEDEDED;
    private static final int DIM = 0xFF8A8A8A;
    private static final int PAGES = 5;

    private SharedPreferences prefs;
    private FrameLayout stage;
    private final View[] pages = new View[PAGES];
    private final LinearLayout[] contents = new LinearLayout[PAGES];
    private final View[] dots = new View[PAGES];
    private final List<Animator> loops = new ArrayList<Animator>();
    private int cur = 0;
    private boolean busy = false;

    // page 0
    private OLogoView logo;
    // page 1
    private View cardList, cardGrid;
    // page 2
    private boolean bgChosen = false;
    private ImageView bgPreview;
    private TextView bgHint, bgPrimary, bgSecondary;
    // page 3
    private EditText keyEdit, cityEdit;
    private TextView unitsView, wStatus, wPrimary;
    private String units;
    private String lastFailed = "";
    // page 4
    private TextView defaultBtn;

    @Override
    protected void onCreate(Bundle b) {
        setTheme(R.style.Dark);
        super.onCreate(b);
        prefs = Util.prefs(this);
        units = prefs.getString("units", Util.defaultUnits());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        stage = new FrameLayout(this);
        root.addView(stage, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        pages[0] = buildWelcome();
        pages[1] = buildLayoutPage();
        pages[2] = buildBackgroundPage();
        pages[3] = buildWeatherPage();
        pages[4] = buildDonePage();
        for (int i = 0; i < PAGES; i++) {
            stage.addView(pages[i], new FrameLayout.LayoutParams(MATCH, MATCH));
            pages[i].setVisibility(i == 0 ? View.VISIBLE : View.GONE);
        }

        LinearLayout dotRow = new LinearLayout(this);
        dotRow.setGravity(Gravity.CENTER);
        dotRow.setPadding(0, dp(6), 0, dp(22));
        for (int i = 0; i < PAGES; i++) {
            View d = new View(this);
            d.setBackground(Util.box(this, FG, 0, 0, 4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(6), dp(6));
            lp.setMargins(dp(5), 0, dp(5), 0);
            dotRow.addView(d, lp);
            dots[i] = d;
            d.setAlpha(i == 0 ? 1f : 0.3f);
            if (i == 0) {
                d.setScaleX(1.6f);
                d.setScaleY(1.6f);
            }
        }
        root.addView(dotRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        setContentView(root);

        root.post(new Runnable() {
            @Override
            public void run() {
                onEnter(0);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (defaultBtn != null) {
            defaultBtn.setVisibility(Util.isDefaultHome(this) ? View.GONE : View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelLoops();
    }

    @Override
    public void onBackPressed() {
        if (cur > 0) go(cur - 1, false);
    }

    // ------------------------------------------------------------ pages

    private LinearLayout newContent(int index) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
        c.setPadding(dp(32), dp(24), dp(32), dp(24));
        contents[index] = c;
        return c;
    }

    private ScrollView wrap(LinearLayout c) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(c, new FrameLayout.LayoutParams(MATCH, WRAP));
        return sv;
    }

    private TextView title(String s) {
        TextView t = Util.text(this, s, 30, FG);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private TextView sub(String s) {
        TextView t = Util.text(this, s, 16, DIM);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0f, 1.15f);
        return t;
    }

    private LinearLayout.LayoutParams lp(int w, int h, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(top);
        return p;
    }

    private View buildWelcome() {
        LinearLayout c = newContent(0);
        logo = new OLogoView(this);
        c.addView(logo, new LinearLayout.LayoutParams(dp(120), dp(120)));
        c.addView(title("Welcome to O Launcher"), lp(MATCH, WRAP, 36));
        c.addView(sub("A calm, minimal home screen.\nLet\u2019s set it up in under a minute."),
                lp(MATCH, WRAP, 12));
        TextView go = Util.button(this, "Get started", true);
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                go(1, true);
            }
        });
        c.addView(go, lp(MATCH, WRAP, 48));
        return wrap(c);
    }

    private View buildLayoutPage() {
        LinearLayout c = newContent(1);
        c.addView(title("Choose your layout"), lp(MATCH, WRAP, 0));
        c.addView(sub("How should your apps look? You can change this anytime in settings."),
                lp(MATCH, WRAP, 12));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        cardList = makeCard(0, "List", "Just names.\nQuiet and fast.");
        cardGrid = makeCard(1, "Grid", "Traditional,\nwith app icons.");
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, WRAP, 1f);
        l1.rightMargin = dp(7);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, WRAP, 1f);
        l2.leftMargin = dp(7);
        row.addView(cardList, l1);
        row.addView(cardGrid, l2);
        c.addView(row, lp(MATCH, WRAP, 32));

        cardList.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectLayout("list");
            }
        });
        cardGrid.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectLayout("grid");
            }
        });
        String startLayout = "grid".equals(prefs.getString("layout", "list")) ? "grid" : "list";
        styleCard(cardList, "list".equals(startLayout));
        styleCard(cardGrid, "grid".equals(startLayout));

        TextView next = Util.button(this, "Continue", true);
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                go(2, true);
            }
        });
        c.addView(next, lp(MATCH, WRAP, 40));
        return wrap(c);
    }

    private View makeCard(int type, String name, String desc) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(12), dp(16), dp(12), dp(16));
        card.addView(new PreviewView(this, type), new LinearLayout.LayoutParams(MATCH, dp(100)));
        TextView t = Util.text(this, name, 18, FG);
        t.setGravity(Gravity.CENTER);
        card.addView(t, lp(MATCH, WRAP, 14));
        TextView d = Util.text(this, desc, 13, DIM);
        d.setGravity(Gravity.CENTER);
        card.addView(d, lp(MATCH, WRAP, 4));
        return card;
    }

    private void selectLayout(String l) {
        prefs.edit().putString("layout", l).commit();
        Util.click(this);
        styleCard(cardList, "list".equals(l));
        styleCard(cardGrid, "grid".equals(l));
    }

    private void styleCard(View card, boolean sel) {
        card.setBackground(Util.box(this, sel ? 0x22FFFFFF : 0x0DFFFFFF,
                sel ? FG : 0x33FFFFFF, sel ? 2 : 1, 20));
        card.animate().setStartDelay(0).alpha(sel ? 1f : 0.6f)
                .scaleX(sel ? 1f : 0.95f).scaleY(sel ? 1f : 0.95f).setDuration(220).start();
    }

    private View buildBackgroundPage() {
        LinearLayout c = newContent(2);
        c.addView(title("Make it yours"), lp(MATCH, WRAP, 0));
        c.addView(sub("Add your own background photo.\nThis is optional \u2014 you can skip it."),
                lp(MATCH, WRAP, 12));

        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(Util.box(this, 0x0DFFFFFF, 0x33FFFFFF, 1, 18));
        bgHint = Util.text(this, "No photo", 14, DIM);
        bgHint.setGravity(Gravity.CENTER);
        frame.addView(bgHint, new FrameLayout.LayoutParams(MATCH, MATCH));
        bgPreview = new ImageView(this);
        bgPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgPreview.setAlpha(0f);
        bgPreview.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(18));
            }
        });
        bgPreview.setClipToOutline(true);
        frame.addView(bgPreview, new FrameLayout.LayoutParams(MATCH, MATCH));
        c.addView(frame, lp(dp(132), dp(236), 28));

        bgPrimary = Util.button(this, "Choose photo", true);
        bgPrimary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (bgChosen) go(3, true);
                else pickPhoto();
            }
        });
        c.addView(bgPrimary, lp(MATCH, WRAP, 28));

        bgSecondary = Util.button(this, "Skip for now", false);
        bgSecondary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (bgChosen) pickPhoto();
                else go(3, true);
            }
        });
        c.addView(bgSecondary, lp(MATCH, WRAP, 4));
        return wrap(c);
    }

    private void pickPhoto() {
        Util.click(this);
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(i, "Choose a background"), REQ_BG);
        } catch (Exception e) {
            Toast.makeText(this, "No gallery app found", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_BG || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        bgPrimary.setText("Saving\u2026");
        bgPrimary.setEnabled(false);
        Util.saveBackground(this, uri, new Util.Done() {
            @Override
            public void done(boolean ok) {
                if (isFinishing() || isDestroyed()) return;
                bgPrimary.setEnabled(true);
                if (!ok) {
                    bgPrimary.setText(bgChosen ? "Continue" : "Choose photo");
                    Toast.makeText(SetupActivity.this, "Couldn\u2019t use that image", Toast.LENGTH_SHORT).show();
                    return;
                }
                bgChosen = true;
                Util.bump(SetupActivity.this);
                Util.success(SetupActivity.this);
                try {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inSampleSize = 4;
                    Bitmap bm = BitmapFactory.decodeFile(Util.bgFile(SetupActivity.this).getPath(), o);
                    bgPreview.setImageBitmap(bm);
                } catch (Throwable ignored) {
                }
                bgHint.setVisibility(View.GONE);
                bgPreview.animate().setStartDelay(0).alpha(1f).setDuration(400).start();
                bgPrimary.setText("Continue");
                bgSecondary.setText("Choose another photo");
            }
        });
    }

    private View buildWeatherPage() {
        LinearLayout c = newContent(3);
        c.addView(title("Weather"), lp(MATCH, WRAP, 0));
        c.addView(sub("Show the weather under your clock. This uses a free OpenWeather API key. Optional."),
                lp(MATCH, WRAP, 12));

        keyEdit = field("OpenWeather API key");
        cityEdit = field("City, e.g. Berlin or Berlin,DE");
        keyEdit.setText(prefs.getString("owm_key", ""));
        cityEdit.setText(prefs.getString("owm_city", ""));
        c.addView(keyEdit, lp(MATCH, WRAP, 24));
        c.addView(cityEdit, lp(MATCH, WRAP, 10));

        TextWatcher reset = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int d) {
                if (wPrimary != null) wPrimary.setText("Enable weather");
                if (wStatus != null) wStatus.setText("");
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        keyEdit.addTextChangedListener(reset);
        cityEdit.addTextChangedListener(reset);

        unitsView = Util.text(this, "", 14, DIM);
        unitsView.setGravity(Gravity.CENTER);
        unitsView.setPadding(dp(8), dp(12), dp(8), dp(4));
        updateUnitsText();
        unitsView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                units = "imperial".equals(units) ? "metric" : "imperial";
                updateUnitsText();
                Util.tick(SetupActivity.this);
            }
        });
        c.addView(unitsView, lp(WRAP, WRAP, 6));

        TextView link = Util.text(this, "Get a free key at openweathermap.org/api", 14, FG);
        link.setGravity(Gravity.CENTER);
        link.setPadding(dp(8), dp(8), dp(8), dp(8));
        link.setPaintFlags(link.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        link.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://openweathermap.org/api")));
                } catch (Exception e) {
                    Toast.makeText(SetupActivity.this, "No browser found", Toast.LENGTH_SHORT).show();
                }
            }
        });
        c.addView(link, lp(WRAP, WRAP, 2));

        wStatus = Util.text(this, "", 14, 0xFFE57373);
        wStatus.setGravity(Gravity.CENTER);
        c.addView(wStatus, lp(MATCH, WRAP, 6));

        wPrimary = Util.button(this, "Enable weather", true);
        wPrimary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enableWeather();
            }
        });
        c.addView(wPrimary, lp(MATCH, WRAP, 14));

        TextView skip = Util.button(this, "Skip for now", false);
        skip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideKeyboard();
                prefs.edit().putBoolean("weather_on", false).commit();
                go(4, true);
            }
        });
        c.addView(skip, lp(MATCH, WRAP, 4));
        return wrap(c);
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(DIM);
        e.setTextColor(FG);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setBackground(Util.box(this, 0x0DFFFFFF, 0x33FFFFFF, 1, 14));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        return e;
    }

    private void updateUnitsText() {
        unitsView.setText("Units: " + ("imperial".equals(units) ? "Fahrenheit" : "Celsius")
                + "  (tap to change)");
    }

    private void enableWeather() {
        hideKeyboard();
        final String k = keyEdit.getText().toString().trim();
        final String city = cityEdit.getText().toString().trim();
        if (k.length() == 0 || city.length() == 0) {
            wStatus.setText("Enter both an API key and a city.");
            return;
        }
        final String sig = k + "|" + city + "|" + units;
        if (sig.equals(lastFailed)) {
            saveWeather(k, city, null);
            go(4, true);
            return;
        }
        wPrimary.setText("Checking\u2026");
        wPrimary.setEnabled(false);
        wStatus.setText("");
        Weather.fetch(k, city, units, new Weather.Callback() {
            @Override
            public void done(String text, String error) {
                if (isFinishing() || isDestroyed()) return;
                wPrimary.setEnabled(true);
                if (error == null) {
                    saveWeather(k, city, text);
                    go(4, true);
                } else {
                    lastFailed = sig;
                    wStatus.setText(error + "\nTap again to save anyway.");
                    wPrimary.setText("Save anyway");
                    Util.heavy(SetupActivity.this);
                }
            }
        });
    }

    private void saveWeather(String k, String city, String text) {
        prefs.edit().putBoolean("weather_on", true).putString("owm_key", k)
                .putString("owm_city", city).putString("units", units).commit();
        if (text != null) Util.cacheWeather(this, text);
    }

    private View buildDonePage() {
        LinearLayout c = newContent(4);
        OLogoView small = new OLogoView(this);
        c.addView(small, new LinearLayout.LayoutParams(dp(72), dp(72)));
        c.addView(title("You\u2019re all set"), lp(MATCH, WRAP, 28));
        c.addView(sub("Long-press an app to pin it to the top.\nLong-press the clock to switch dark and light.\nTap the gear any time for settings."),
                lp(MATCH, WRAP, 14));

        TextView finish = Util.button(this, "Start using O Launcher", true);
        finish.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().putBoolean("setup_done", true).commit();
                Util.bump(SetupActivity.this);
                Util.success(SetupActivity.this);
                finish();
            }
        });
        c.addView(finish, lp(MATCH, WRAP, 40));

        defaultBtn = Util.button(this, "Set as default home app", false);
        defaultBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SetupActivity.this);
                try {
                    startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                } catch (Exception e) {
                    try {
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                    } catch (Exception ignored) {
                    }
                }
            }
        });
        c.addView(defaultBtn, lp(MATCH, WRAP, 4));
        return wrap(c);
    }

    // ------------------------------------------------------------ navigation + animation

    private void go(final int next, boolean forward) {
        if (busy || next < 0 || next >= PAGES || next == cur) return;
        busy = true;
        Util.tick(this);
        hideKeyboard();
        cancelLoops();
        final View out = pages[cur];
        final View in = pages[next];
        float shift = dp(48);

        in.setVisibility(View.VISIBLE);
        in.setAlpha(0f);
        in.setTranslationX(forward ? shift : -shift);
        in.animate().setStartDelay(0).alpha(1f).translationX(0f).setDuration(380)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                    }
                }).start();
        out.animate().setStartDelay(0).alpha(0f).translationX(forward ? -shift : shift).setDuration(260)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        out.setVisibility(View.GONE);
                        out.setAlpha(1f);
                        out.setTranslationX(0f);
                    }
                }).start();

        cur = next;
        for (int i = 0; i < PAGES; i++) {
            dots[i].animate().setStartDelay(0).alpha(i == cur ? 1f : 0.3f)
                    .scaleX(i == cur ? 1.6f : 1f).scaleY(i == cur ? 1.6f : 1f).setDuration(250).start();
        }
        onEnter(next);
    }

    private void onEnter(int index) {
        LinearLayout c = contents[index];
        for (int i = 0; i < c.getChildCount(); i++) {
            View v = c.getChildAt(i);
            v.setAlpha(0f);
            v.setTranslationY(dp(18));
            v.animate().setStartDelay(120 + i * 80).alpha(1f).translationY(0f).setDuration(450)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
        if (index == 0) startLogo();
        if (index == 4) {
            defaultBtn.setVisibility(Util.isDefaultHome(this) ? View.GONE : View.VISIBLE);
        }
    }

    private void startLogo() {
        cancelLoops();
        logo.setSweep(0f);
        ObjectAnimator sweep = ObjectAnimator.ofFloat(logo, "sweep", 0f, 360f);
        sweep.setDuration(1300);
        sweep.setStartDelay(200);
        sweep.setInterpolator(new DecelerateInterpolator());
        sweep.start();
        loops.add(sweep);

        ObjectAnimator sx = ObjectAnimator.ofFloat(logo, "scaleX", 1f, 1.06f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(logo, "scaleY", 1f, 1.06f);
        ObjectAnimator[] pulse = {sx, sy};
        for (ObjectAnimator a : pulse) {
            a.setDuration(1800);
            a.setStartDelay(1600);
            a.setRepeatCount(ValueAnimator.INFINITE);
            a.setRepeatMode(ValueAnimator.REVERSE);
            a.setInterpolator(new AccelerateDecelerateInterpolator());
            a.start();
            loops.add(a);
        }
    }

    private void cancelLoops() {
        for (Animator a : loops) a.cancel();
        loops.clear();
        if (logo != null) {
            logo.setScaleX(1f);
            logo.setScaleY(1f);
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        View f = getCurrentFocus();
        if (imm != null && f != null) imm.hideSoftInputFromWindow(f.getWindowToken(), 0);
    }

    private int dp(int v) {
        return Util.dp(this, v);
    }
}
