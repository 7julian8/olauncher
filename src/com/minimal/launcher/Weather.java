package com.minimal.launcher;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

final class Weather {
    private Weather() {
    }

    interface Callback {
        /** Exactly one of text / error is non-null. Always called on the main thread. */
        void done(String text, String error);
    }

    static void fetch(final String key, final String city, final String units, final Callback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                String text = null;
                String err = null;
                HttpURLConnection con = null;
                try {
                    String u = "https://api.openweathermap.org/data/2.5/weather?q="
                            + URLEncoder.encode(city, "UTF-8")
                            + "&appid=" + URLEncoder.encode(key, "UTF-8")
                            + "&units=" + units;
                    con = (HttpURLConnection) new URL(u).openConnection();
                    con.setConnectTimeout(8000);
                    con.setReadTimeout(8000);
                    int code = con.getResponseCode();
                    if (code == 200) {
                        JSONObject o = new JSONObject(read(con.getInputStream()));
                        String name = o.optString("name", "");
                        if (name.length() == 0) name = city;
                        double t = o.getJSONObject("main").getDouble("temp");
                        String desc = "";
                        if (o.has("weather") && o.getJSONArray("weather").length() > 0) {
                            desc = o.getJSONArray("weather").getJSONObject(0).optString("description", "");
                        }
                        if (desc.length() > 0) {
                            desc = Character.toUpperCase(desc.charAt(0)) + desc.substring(1);
                        }
                        text = name + " \u00b7 " + Math.round(t) + "\u00b0"
                                + ("imperial".equals(units) ? "F" : "C")
                                + (desc.length() > 0 ? " \u00b7 " + desc : "");
                    } else if (code == 401) {
                        err = "Invalid API key. New keys can take up to a couple of hours to activate.";
                    } else if (code == 404) {
                        err = "City not found. Try the format \"Berlin,DE\".";
                    } else if (code == 429) {
                        err = "Too many requests. Try again later.";
                    } else {
                        err = "Weather service error (" + code + ").";
                    }
                } catch (IOException e) {
                    err = "No connection.";
                } catch (Exception e) {
                    err = "Couldn't read the weather response.";
                } finally {
                    if (con != null) con.disconnect();
                }
                final String ft = text;
                final String fe = err;
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.done(ft, fe);
                    }
                });
            }
        }).start();
    }

    private static String read(InputStream in) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        try {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        } finally {
            r.close();
        }
        return sb.toString();
    }
}
