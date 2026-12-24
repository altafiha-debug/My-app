package com.example.myapp;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

public class MainActivity extends Activity {
    static final int[] DAYS = {0, 1, 2, 4, 8, 16};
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

    void screen(String title) {
        atHome = false;
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setPadding(40, 40, 40, 40);
        scroll.addView(page);
        setContentView(scroll);
        text(title, 26);
    }

    TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 20, 0, 20);
        page.addView(t);
        return t;
    }

    Button button(String s, Runnable action) {
        Button btn = new Button(this);
        btn.setText(s);
        btn.setTextSize(18);
        btn.setOnClickListener(v -> action.run());
        page.addView(btn);
        return btn;
    }

    EditText input(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(22);
        e.setGravity(Gravity.CENTER);
        page.addView(e);
        return e;
    }
