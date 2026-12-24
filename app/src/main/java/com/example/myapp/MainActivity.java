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
        btn.setText(s);
        btn.setTextSize(19);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setBackground(round(color));
        btn.setPadding(30, 35, 30, 35);
        btn.setOnClickListener(v -> action.run());
        place(btn);
        return btn;
    }

    EditText input(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(22);
        e.setTextColor(INK);
        e.setHintTextColor(0xFF90A4AE);
        e.setGravity(Gravity.CENTER);
        GradientDrawable g = round(Color.WHITE);
        g.setStroke(4, TEAL);
        e.setBackground(g);
        e.setPadding(30, 40, 30, 40);
        place(e);
        return e;
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    List<JSONObject> due() {
        List<JSONObject> list = new ArrayList<>();
        for (int i = 0; i < words.length(); i++) {
            JSONObject w = words.optJSONObject(i);
            if (w.optLong("due") <= today()) list.add(w);
        }
        return list;
    }

    int addedToday() {
        int n = 0;
        for (int i = 0; i < words.length(); i++)
            if (words.optJSONObject(i).optLong("added") == today()) n++;
        return n;
    }

    void home() {
        screen("📚 ماکان یار");
        atHome = true;
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        page.addView(logo, new LinearLayout.LayoutParams(-1, 450));
        card(text("✏️ لغت جدید امروز: " + addedToday() + " از " + prefs.getInt("limit", 10), 18),
                Color.WHITE, INK);
        card(text("🔔 آماده‌ی مرور: " + due().size(), 20), 0xFFFFF3E0, 0xFFE65100);
        int[] boxes = new int[6];
        for (int i = 0; i < words.length(); i++)
            boxes[words.optJSONObject(i).optInt("box", 1)]++;
        for (int i = 1; i <= 5; i++)
            card(text("خانه " + i + "  •  " + boxes[i] + " لغت", 17), BOX[i], Color.WHITE);
        button("▶️ شروع مرور", 0xFFEF6C00, this::review);
        button("➕ افزودن لغت", this::add);
        button("📋 فهرست لغات", 0xFF3949AB, this::list);
        button("⚙️ تنظیمات", 0xFF546E7A, this::settings);
    }

    void add() {
        int limit = prefs.getInt("limit", 10);
        screen("➕ افزودن لغت");
        text("امروز: " + addedToday() + " از " + limit, 18);
        EditText a = input("لغت عربی", "");
        EditText f = input("معنی فارسی", "");
        button("💾 ذخیره", () -> {
            String ar = a.getText().toString().trim();
            String fa = f.getText().toString().trim();
            if (ar.isEmpty() || fa.isEmpty()) {
                toast("هر دو کادر را پر کنید");
            } else if (addedToday() >= limit) {
                toast("سهمیه‌ی امروز کامل شده است");
            } else {
                try {
                    words.put(new JSONObject().put("a", ar).put("f", fa)
                            .put("box", 1).put("due", today()).put("added", today()));
                    save();
                    toast("ذخیره شد");
                    add();
                } catch (JSONException e) {
                    toast("خطا در ذخیره");
                }
            }
        });
        button("بازگشت", 0xFF90A4AE, this::home);
    }

    static String clean(String s) {
        return s.replaceAll("[\\u064B-\\u065F\\u0670\\u0640\\u200C\\s]", "")
                .replace('\u064A', '\u06CC').replace('\u0649', '\u06CC')
                .replace('\u0643', '\u06A9').replace('\u0629', '\u0647')
                .replace('\u0623', '\u0627').replace('\u0625', '\u0627')
                .replace('\u0622', '\u0627');
    }

    static boolean correct(String answer, String meaning) {
        String a = clean(answer);
        if (a.isEmpty()) return false;
        for (String m : meaning.split("[,،؛;/]"))
            if (clean(m).equals(a)) return true;
        return a.equals(clean(meaning));
    }

    void review() {
        List<JSONObject> list = due();
        screen("🧠 مرور");
        if (list.isEmpty()) {
            card(text("🌟 فعلاً لغتی برای مرور ندارید", 20), Color.WHITE, INK);
            button("بازگشت", this::home);
            return;
        }
        JSONObject w = list.get(0);
        int box = w.optInt("box", 1);
        text("باقی‌مانده: " + list.size() + "  •  خانه " + box, 16);
        TextView word = text(w.optString("a"), 44);
        card(word, Color.WHITE, BOX[box]);
        word.setPadding(30, 90, 30, 90);
        EditText answer = input("معنی را بنویسید", "");
        button("✔️ بررسی",
                () -> result(w, correct(answer.getText().toString(), w.optString("f"))));
        button("بازگشت", 0xFF90A4AE, this::home);
    }

    void result(JSONObject w, boolean ok) {
        screen(ok ? "✅ آفرین، درست بود" : "❌ نادرست");
        card(text(w.optString("a"), 40), Color.WHITE, INK);
        card(text(w.optString("f"), 28), ok ? 0xFFE8F5E9 : 0xFFFFEBEE, ok ? GREEN : RED);
        button("بعدی", () -> grade(w, ok));
        if (!ok) button("جوابم درست بود", GREEN, () -> grade(w, true));
    }

    void grade(JSONObject w, boolean ok) {
        int box = ok ? Math.min(5, w.optInt("box", 1) + 1) : 1;
        try {
            w.put("box", box).put("due", today() + DAYS[box]);
            save();
        } catch (JSONException e) {
            toast("خطا در ذخیره");
        }
        review();
    }

    void list() {
        screen("📋 فهرست لغات");
        button("بازگشت", 0xFF90A4AE, this::home);
        for (int i = words.length() - 1; i >= 0; i--) {
            final int index = i;
            JSONObject w = words.optJSONObject(i);
            button(w.optString("a") + " : " + w.optString("f"),
                    BOX[w.optInt("box", 1)], () -> edit(index));
        }
    }

    void edit(int index) {
        JSONObject w = words.optJSONObject(index);
        screen("✏️ ویرایش");
        EditText a = input("لغت عربی", w.optString("a"));
        EditText f = input("معنی فارسی", w.optString("f"));
        button("💾 ذخیره", () -> {
            try {
                w.put("a", a.getText().toString().trim());
                w.put("f", f.getText().toString().trim());
                save();
            } catch (JSONException e) {
                toast("خطا در ذخیره");
            }
            list();
        });
        button("🗑 حذف", RED, () -> new AlertDialog.Builder(this)
                .setMessage("این لغت حذف شود؟")
                .setPositiveButton("بله", (d, x) -> {
                    words.remove(index);
                    save();
                    list();
                })
                .setNegativeButton("خیر", null).show());
        button("بازگشت", 0xFF90A4AE, this::list);
    }

    void settings() {
        screen("⚙️ تنظیمات");
        text("تعداد لغت جدید روزانه (حداقل ۱۰)", 18);
        EditText limit = input("۱۰", String.valueOf(prefs.getInt("limit", 10)));
        limit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        button("ذخیره‌ی تعداد", () -> {
            int n = 10;
            try {
                n = Integer.parseInt(limit.getText().toString().trim());
            } catch (NumberFormatException e) {
                toast("عدد نامعتبر است");
            }
            prefs.edit().putInt("limit", Math.max(10, n)).apply();
            toast("ذخیره شد");
            settings();
        });
        int h = prefs.getInt("hour", 17), m = prefs.getInt("minute", 0);
        button(String.format(Locale.US, "⏰ ساعت یادآور: %02d:%02d", h, m), 0xFFEF6C00,
                () -> new TimePickerDialog(this, (v, hour, minute) -> {
                    prefs.edit().putInt("hour", hour).putInt("minute", minute).apply();
                    schedule(this);
                    settings();
                }, h, m, true).show());
        ClipboardManager clip = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        button("📤 کپی پشتیبان لغات", 0xFF3949AB, () -> {
            clip.setPrimaryClip(ClipData.newPlainText("backup", words.toString()));
            toast("کپی شد؛ جایی مثل Saved Messages نگه دارید");
        });
        button("📥 بازیابی از متن کپی‌شده", 0xFF3949AB, () -> {
            try {
                JSONArray data = new JSONArray(
                        clip.getPrimaryClip().getItemAt(0).getText().toString());
                for (int i = 0; i < data.length(); i++) {
                    JSONObject w = data.getJSONObject(i);
                    w.getString("a");
                    w.getString("f");
                    int box = w.getInt("box");
                    if (box < 1 || box > 5) throw new JSONException("box");
                }
                new AlertDialog.Builder(this)
                        .setMessage("لغات فعلی جایگزین شوند؟")
                        .setPositiveButton("بله", (d, x) -> {
                            words = data;
                            save();
                            home();
                        })
                        .setNegativeButton("خیر", null).show();
            } catch (Exception e) {
                toast("متن کپی‌شده پشتیبان معتبر نیست");
            }
        });
        button("بازگشت", 0xFF90A4AE, this::home);
    }

    @Override
    public void onBackPressed() {
        if (atHome) super.onBackPressed();
        else home();
    }

    static void schedule(Context c) {
        SharedPreferences p = c.getSharedPreferences("data", MODE_PRIVATE);
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, p.getInt("hour", 17));
        t.set(Calendar.MINUTE, p.getInt("minute", 0));
        t.set(Calendar.SECOND, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis())
            t.add(Calendar.DATE, 1);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0,
                new Intent(c, Reminder.class).setAction("remind"),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = (AlarmManager) c.getSystemService(ALARM_SERVICE);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi);
    }

    public static class Reminder extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent intent) {
            if ("remind".equals(intent.getAction())) {
                NotificationManager nm =
                        (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
                Notification.Builder n;
                if (Build.VERSION.SDK_INT >= 26) {
                    nm.createNotificationChannel(new NotificationChannel(
                            "daily", "یادآور روزانه", NotificationManager.IMPORTANCE_DEFAULT));
                    n = new Notification.Builder(c, "daily");
                } else {
                    n = new Notification.Builder(c);
                }
                PendingIntent open = PendingIntent.getActivity(c, 1,
                        new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
                nm.notify(1, n.setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("ماکان یار")
                        .setContentText("وقت مرور لغت‌هاست")
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .build());
            }
            schedule(c);
        }
    }
}
