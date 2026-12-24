package com.example.myapp;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

public class MainActivity extends Activity {
    static final int[] DAYS = {0, 1, 2, 4, 8, 16};
    static final int TEAL = 0xFF00897B, DARK = 0xFF00695C, BG = 0xFFF1F8F7;
    static final int INK = 0xFF263238, RED = 0xFFE53935, GREEN = 0xFF2E7D32;
    static final int[] BOX = {0, 0xFFE53935, 0xFFEF6C00, 0xFFF9A825, 0xFF7CB342, 0xFF2E7D32};
    SharedPreferences prefs;
    JSONArray words;
    LinearLayout page;
    boolean atHome;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("data", MODE_PRIVATE);
        try {
            words = new JSONArray(prefs.getString("words", "[]"));
        } catch (JSONException e) {
            words = new JSONArray();
        }
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        schedule(this);
        home();
    }

    static long today() {
        long now = System.currentTimeMillis();
        return (now + TimeZone.getDefault().getOffset(now)) / 86400000L;
    }

    void save() {
        prefs.edit().putString("words", words.toString()).apply();
    }

    GradientDrawable round(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(45);
        return g;
    }

    void place(View v) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 14, 0, 14);
        page.addView(v, p);
    }

    void screen(String title) {
        atHome = false;
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setPadding(45, 45, 45, 45);
        scroll.addView(page);
        setContentView(scroll);
        TextView t = text(title, 28);
        card(t, DARK, Color.WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(30, 55, 30, 55);
    }

    TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(INK);
        t.setGravity(Gravity.CENTER);
        t.setPadding(20, 18, 20, 18);
        place(t);
        return t;
    }

    void card(TextView t, int bg, int fg) {
        t.setBackground(round(bg));
        t.setTextColor(fg);
        t.setElevation(6);
    }

    Button button(String s, Runnable action) {
        return button(s, TEAL, action);
    }

    Button button(String s, int color, Runnable action) {
        Button btn = new Button(this);
        btn.setText(s
