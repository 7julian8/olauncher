package com.minimal.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

final class Util {
    private Util() {
    }

    interface Done {
        void done(boolean ok);
    }

    // ---------- prefs ----------

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("launcher", Context.MODE_PRIVATE);
    }

    static void bump(Context c) {
        SharedPreferences p = prefs(c);
        p.edit().putInt("rev", p.getInt("rev", 0) + 1).commit();
    }

    static String defaultUnits() {
        String cc = Locale.getDefault().getCountry();
        if ("US".equals(cc) || "LR".equals(cc) || "MM".equals(cc)) return "imperial";
        return "metric";
    }

    static String weatherSig(SharedPreferences p) {
        return p.getString("owm_key", "").trim() + "|" + p.getString("owm_city", "").trim()
                + "|" + p.getString("units", defaultUnits());
    }

    static void cacheWeather(Context c, String text) {
        SharedPreferences p = prefs(c);
        p.edit().putString("w_text", text)
                .putLong("w_time", System.currentTimeMillis())
                .putString("w_sig", weatherSig(p)).commit();
    }

    // ---------- sizes / colors ----------

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static int fg(boolean dark) {
        return dark ? 0xFFEDEDED : 0xFF111111;
    }

    static int dim(boolean dark) {
        return dark ? 0xFF9A9A9A : 0xFF6B6B6B;
    }

    // ---------- haptics ----------

    private static long lastVib = 0;

    private static Vibrator vibrator(Context c) {
        return (Vibrator) c.getApplicationContext().getSystemService(Context.VIBRATOR_SERVICE);
    }

    static void vib(Context c, long ms) {
        if (!prefs(c).getBoolean("vib", true)) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastVib < 25) return;
        lastVib = now;
        try {
            Vibrator v = vibrator(c);
            if (v != null && v.hasVibrator()) v.vibrate(ms);
        } catch (Exception ignored) {
        }
    }

    static void tick(Context c) {
        vib(c, 10);
    }

    static void click(Context c) {
        vib(c, 18);
    }

    static void heavy(Context c) {
        vib(c, 38);
    }

    static void success(Context c) {
        if (!prefs(c).getBoolean("vib", true)) return;
        lastVib = SystemClock.uptimeMillis();
        try {
            Vibrator v = vibrator(c);
            if (v != null && v.hasVibrator()) v.vibrate(new long[]{0, 22, 70, 42}, -1);
        } catch (Exception ignored) {
        }
    }

    // ---------- ui helpers ----------

    static TextView text(Context c, CharSequence s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static GradientDrawable box(Context c, int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        if (strokeDp > 0) g.setStroke(Math.max(1, dp(c, strokeDp)), stroke);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    static TextView button(Context c, String label, boolean primary) {
        TextView b = text(c, label, 16, primary ? 0xFF000000 : 0xFF9A9A9A);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 28), dp(c, 15), dp(c, 28), dp(c, 15));
        if (primary) b.setBackground(box(c, 0xFFEDEDED, 0, 0, 30));
        b.setClickable(true);
        pressable(b);
        return b;
    }

    static void pressable(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                int a = e.getAction();
                if (a == MotionEvent.ACTION_DOWN) {
                    view.animate().setStartDelay(0).scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    view.animate().setStartDelay(0).scaleX(1f).scaleY(1f).setDuration(140).start();
                }
                return false;
            }
        });
    }

    static boolean isDefaultHome(Context c) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = c.getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
            return ri != null && ri.activityInfo != null
                    && c.getPackageName().equals(ri.activityInfo.packageName);
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- background image ----------

    static File bgFile(Context c) {
        return new File(c.getFilesDir(), "bg.jpg");
    }

    /** Applies the custom background if one exists. Returns true if applied. */
    static boolean applyBackground(Activity a, boolean dark) {
        File f = bgFile(a);
        if (!f.exists()) return false;
        try {
            Bitmap bm = BitmapFactory.decodeFile(f.getPath());
            if (bm == null) return false;
            BitmapDrawable d = new BitmapDrawable(a.getResources(), bm);
            d.setColorFilter(dark ? 0x99000000 : 0x99FFFFFF, PorterDuff.Mode.SRC_ATOP);
            a.getWindow().setBackgroundDrawable(d);
            a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            a.getWindow().setStatusBarColor(Color.TRANSPARENT);
            a.getWindow().setNavigationBarColor(Color.TRANSPARENT);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static void saveBackground(final Activity a, final Uri uri, final Done cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        Point size = new Point();
        a.getWindowManager().getDefaultDisplay().getRealSize(size);
        final int tw = Math.min(size.x, size.y);
        final int th = Math.max(size.x, size.y);
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                File src = new File(a.getCacheDir(), "bg_src");
                File tmp = new File(a.getFilesDir(), "bg_tmp.jpg");
                try {
                    InputStream in = a.getContentResolver().openInputStream(uri);
                    if (in == null) throw new Exception("no stream");
                    OutputStream os = new FileOutputStream(src);
                    try {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) != -1) os.write(buf, 0, n);
                    } finally {
                        try {
                            os.close();
                        } catch (Exception ignored) {
                        }
                        try {
                            in.close();
                        } catch (Exception ignored) {
                        }
                    }

                    int rot = 0;
                    try {
                        ExifInterface ei = new ExifInterface(src.getPath());
                        int o = ei.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL);
                        if (o == ExifInterface.ORIENTATION_ROTATE_90) rot = 90;
                        else if (o == ExifInterface.ORIENTATION_ROTATE_180) rot = 180;
                        else if (o == ExifInterface.ORIENTATION_ROTATE_270) rot = 270;
                    } catch (Exception ignored) {
                    }

                    BitmapFactory.Options bo = new BitmapFactory.Options();
                    bo.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(src.getPath(), bo);
                    int sw = (rot == 90 || rot == 270) ? bo.outHeight : bo.outWidth;
                    int sh = (rot == 90 || rot == 270) ? bo.outWidth : bo.outHeight;
                    if (sw <= 0 || sh <= 0) throw new Exception("bad image");
                    int sample = 1;
                    while (sw / (sample * 2) >= tw && sh / (sample * 2) >= th) sample *= 2;

                    BitmapFactory.Options o2 = new BitmapFactory.Options();
                    o2.inSampleSize = sample;
                    Bitmap bm = BitmapFactory.decodeFile(src.getPath(), o2);
                    if (bm == null) throw new Exception("decode failed");
                    if (rot != 0) {
                        Matrix m = new Matrix();
                        m.postRotate(rot);
                        Bitmap r = Bitmap.createBitmap(bm, 0, 0, bm.getWidth(), bm.getHeight(), m, true);
                        if (r != bm) bm.recycle();
                        bm = r;
                    }

                    Bitmap out = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888);
                    Canvas cv = new Canvas(out);
                    float scale = Math.max(tw / (float) bm.getWidth(), th / (float) bm.getHeight());
                    float dx = (tw - bm.getWidth() * scale) / 2f;
                    float dy = (th - bm.getHeight() * scale) / 2f;
                    Matrix m2 = new Matrix();
                    m2.setScale(scale, scale);
                    m2.postTranslate(dx, dy);
                    cv.drawBitmap(bm, m2, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
                    bm.recycle();

                    FileOutputStream fo = new FileOutputStream(tmp);
                    try {
                        out.compress(Bitmap.CompressFormat.JPEG, 90, fo);
                    } finally {
                        fo.close();
                    }
                    out.recycle();

                    File dest = bgFile(a);
                    if (dest.exists()) dest.delete();
                    ok = tmp.renameTo(dest);
                } catch (Throwable t) {
                    ok = false;
                } finally {
                    src.delete();
                }
                final boolean result = ok;
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.done(result);
                    }
                });
            }
        }).start();
    }
}
