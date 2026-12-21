package com.minimal.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private static final int REQ_BG = 31;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private interface OnText {
        void ok(String s);
    }

    private SharedPreferences prefs;
    private boolean dark;
    private int fg, dim;
    private LinearLayout box;

    @Override
    protected void onCreate(Bundle b) {
        prefs = Util.prefs(this);
        dark = prefs.getBoolean("dark", true);
        setTheme(dark ? R.style.Dark : R.style.Light);
        super.onCreate(b);
        fg = Util.fg(dark);
        dim = Util.dim(dark);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(12), dp(24), dp(40));
        sv.addView(box, new FrameLayout.LayoutParams(MATCH, WRAP));
        setContentView(sv);

        if (!dark) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10);
        }
        build();
    }

    // ------------------------------------------------------------ building

    private void build() {
        box.removeAllViews();
        boolean grid = "grid".equals(prefs.getString("layout", "list"));
        boolean hasBg = Util.bgFile(this).exists();
        String key = prefs.getString("owm_key", "");
        String city = prefs.getString("owm_city", "");
        String units = prefs.getString("units", Util.defaultUnits());

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = Util.text(this, "\u2190", 26, fg);
        back.setPadding(0, dp(8), dp(18), dp(8));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SettingsActivity.this);
                finish();
            }
        });
        bar.addView(back);
        TextView title = Util.text(this, "Settings", 28, fg);
        title.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        bar.addView(title);
        box.addView(bar);

        header("Appearance");
        box.addView(row("Layout", grid ? "Grid with icons" : "List", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SettingsActivity.this);
                chooseLayout();
            }
        }));
        box.addView(row("Theme", dark ? "Dark" : "Light", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SettingsActivity.this);
                chooseTheme();
            }
        }));
        box.addView(row("Background photo", hasBg ? "Custom photo" : "None", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SettingsActivity.this);
                chooseBackground();
            }
        }));

        header("Weather");
        box.addView(toggleRow("Show weather", "Under the clock and date", "weather_on", false));
        box.addView(row("OpenWeather API key",
                key.length() == 0 ? "Not set"
                        : "\u2022\u2022\u2022\u2022" + key.substring(Math.max(0, key.length() - 4)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Util.click(SettingsActivity.this);
                        ask("OpenWeather API key", "Paste your API key",
                                prefs.getString("owm_key", ""), new OnText() {
                                    @Override
                                    public void ok(String s) {
                                        prefs.edit().putString("owm_key", s).commit();
                                        build();
                                    }
                                });
                    }
                }));
        box.addView(row("City", city.length() == 0 ? "Not set" : city, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SettingsActivity.this);
                ask("City", "e.g. Berlin or Berlin,DE", prefs.getString("owm_city", ""), new OnText() {
                    @Override
                    public void ok(String s) {
                        prefs.edit().putString("owm_city", s).commit();
                        build();
                    }
                });
            }
        }));
        box.addView(row("Units", "imperial".equals(units) ? "Fahrenheit" : "Celsius",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Util.click(SettingsActivity.this);
                        chooseUnits();
                    }
                }));
        box.addView(row("Check weather now", "Test your key and city", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SettingsActivity.this);
                testWeather();
            }
        }));
        box.addView(row("Get a free API key", "openweathermap.org/api", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SettingsActivity.this);
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://openweathermap.org/api")));
                } catch (Exception e) {
                    Toast.makeText(SettingsActivity.this, "No browser found", Toast.LENGTH_SHORT).show();
                }
            }
        }));

        header("Feedback");
        box.addView(toggleRow("Vibration", "Haptics for taps, scrolling and the wheel", "vib", true));
        box.addView(toggleRow("Vibrate every second", "A gentle tick with the clock", "vib_sec", true));

        header("Launcher");
        box.addView(row("Set as default home app", "Make the Home button open O Launcher",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Util.click(SettingsActivity.this);
                        try {
                            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                        } catch (Exception e) {
                            try {
                                startActivity(new Intent(Settings.ACTION_SETTINGS));
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }));
        box.addView(row("Run setup again", "Walk through the welcome screens", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.click(SettingsActivity.this);
                prefs.edit().putBoolean("setup_done", false).commit();
                Util.bump(SettingsActivity.this);
                finish();
            }
        }));
        box.addView(row("About", "O Launcher 2.0", null));
    }

    private void header(String s) {
        TextView t = Util.text(this, s.toUpperCase(), 12, dim);
        t.setLetterSpacing(0.12f);
        t.setPadding(0, dp(28), 0, dp(4));
        box.addView(t);
    }

    private View row(String title, String sub, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(0, dp(12), 0, dp(12));
        r.addView(Util.text(this, title, 17, fg));
        if (sub != null) r.addView(Util.text(this, sub, 14, dim));
        if (l != null) {
            r.setOnClickListener(l);
            TypedValue tv = new TypedValue();
            if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) {
                r.setBackgroundResource(tv.resourceId);
            }
        }
        return r;
    }

    private View toggleRow(String title, String sub, final String key, boolean def) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(12), 0, dp(12));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Util.text(this, title, 17, fg));
        texts.addView(Util.text(this, sub, 14, dim));
        r.addView(texts, new LinearLayout.LayoutParams(0, WRAP, 1f));

        final Switch sw = new Switch(this);
        sw.setChecked(prefs.getBoolean(key, def));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton btn, boolean checked) {
                prefs.edit().putBoolean(key, checked).commit();
                Util.click(SettingsActivity.this);
            }
        });
        r.addView(sw, new LinearLayout.LayoutParams(WRAP, WRAP));
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sw.toggle();
            }
        });
        return r;
    }

    // ------------------------------------------------------------ dialogs

    private void chooseLayout() {
        boolean grid = "grid".equals(prefs.getString("layout", "list"));
        new AlertDialog.Builder(this).setTitle("Layout")
                .setSingleChoiceItems(new CharSequence[]{"List", "Grid with icons"}, grid ? 1 : 0,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                prefs.edit().putString("layout", which == 1 ? "grid" : "list").commit();
                                Util.bump(SettingsActivity.this);
                                d.dismiss();
                                build();
                            }
                        }).show();
    }

    private void chooseTheme() {
        new AlertDialog.Builder(this).setTitle("Theme")
                .setSingleChoiceItems(new CharSequence[]{"Dark", "Light"}, dark ? 0 : 1,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                prefs.edit().putBoolean("dark", which == 0).commit();
                                Util.bump(SettingsActivity.this);
                                d.dismiss();
                                recreate();
                            }
                        }).show();
    }

    private void chooseUnits() {
        boolean imperial = "imperial".equals(prefs.getString("units", Util.defaultUnits()));
        new AlertDialog.Builder(this).setTitle("Units")
                .setSingleChoiceItems(new CharSequence[]{"Celsius", "Fahrenheit"}, imperial ? 1 : 0,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                prefs.edit().putString("units", which == 1 ? "imperial" : "metric").commit();
                                d.dismiss();
                                build();
                            }
                        }).show();
    }

    private void chooseBackground() {
        final boolean hasBg = Util.bgFile(this).exists();
        CharSequence[] items = hasBg
                ? new CharSequence[]{"Choose photo", "Remove photo"}
                : new CharSequence[]{"Choose photo"};
        new AlertDialog.Builder(this).setTitle("Background photo")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            try {
                                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                                i.setType("image/*");
                                i.addCategory(Intent.CATEGORY_OPENABLE);
                                startActivityForResult(Intent.createChooser(i, "Choose a background"), REQ_BG);
                            } catch (Exception e) {
                                Toast.makeText(SettingsActivity.this, "No gallery app found",
                                        Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Util.bgFile(SettingsActivity.this).delete();
                            Util.bump(SettingsActivity.this);
                            build();
                        }
                    }
                }).show();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_BG || res != RESULT_OK || data == null || data.getData() == null) return;
        Toast.makeText(this, "Saving\u2026", Toast.LENGTH_SHORT).show();
        Util.saveBackground(this, data.getData(), new Util.Done() {
            @Override
            public void done(boolean ok) {
                if (isFinishing() || isDestroyed()) return;
                if (ok) {
                    Util.bump(SettingsActivity.this);
                    Util.success(SettingsActivity.this);
                } else {
                    Toast.makeText(SettingsActivity.this, "Couldn\u2019t use that image",
                            Toast.LENGTH_SHORT).show();
                }
                build();
            }
        });
    }

    private void ask(String title, String hint, String current, final OnText cb) {
        final EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setText(current);
        e.setSelection(e.length());
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(20), dp(8), dp(20), 0);
        wrap.addView(e, new FrameLayout.LayoutParams(MATCH, WRAP));
        new AlertDialog.Builder(this).setTitle(title).setView(wrap)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        cb.ok(e.getText().toString().trim());
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void testWeather() {
        String key = prefs.getString("owm_key", "").trim();
        String city = prefs.getString("owm_city", "").trim();
        String units = prefs.getString("units", Util.defaultUnits());
        if (key.length() == 0 || city.length() == 0) {
            Toast.makeText(this, "Add an API key and a city first", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Checking\u2026", Toast.LENGTH_SHORT).show();
        Weather.fetch(key, city, units, new Weather.Callback() {
            @Override
            public void done(String text, String error) {
                if (isFinishing() || isDestroyed()) return;
                if (text != null) Util.cacheWeather(SettingsActivity.this, text);
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle(text != null ? "It works" : "Weather problem")
                        .setMessage(text != null ? text : error)
                        .setPositiveButton("OK", null)
                        .show();
            }
        });
    }

    private int dp(int v) {
        return Util.dp(this, v);
    }
}
