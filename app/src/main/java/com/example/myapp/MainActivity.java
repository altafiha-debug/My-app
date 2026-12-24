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
        screen("ماکان یار");
        atHome = true;
        text("لغت جدید امروز: " + addedToday() + " از " + prefs.getInt("limit", 10), 18);
        text("آماده‌ی مرور: " + due().size(), 18);
        int[] boxes = new int[6];
        for (int i = 0; i < words.length(); i++)
            boxes[words.optJSONObject(i).optInt("box", 1)]++;
        for (int i = 1; i <= 5; i++)
            text("خانه " + i + ": " + boxes[i] + " لغت", 16);
        button("افزودن لغت", this::add);
        button("شروع مرور", this::review);
        button("فهرست لغات", this::list);
        button("تنظیمات", this::settings);
    }

    void add() {
        int limit = prefs.getInt("limit", 10);
        screen("افزودن لغت");
        text("امروز: " + addedToday() + " از " + limit, 18);
        EditText a = input("لغت عربی", "");
        EditText f = input("معنی فارسی", "");
        button("ذخیره", () -> {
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
        button("بازگشت", this::home);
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
        screen("مرور");
        if (list.isEmpty()) {
            text("فعلاً لغتی برای مرور ندارید", 20);
            button("بازگشت", this::home);
            return;
        }
        JSONObject w = list.get(0);
        text("باقی‌مانده: " + list.size(), 16);
        text(w.optString("a"), 36);
        EditText answer = input("معنی را بنویسید", "");
        button("بررسی", () -> result(w, correct(answer.getText().toString(), w.optString("f"))));
        button("بازگشت", this::home);
    }

    void result(JSONObject w, boolean ok) {
        screen(ok ? "✅ درست" : "❌ نادرست");
        text(w.optString("a"), 32);
        text(w.optString("f"), 24);
        button("بعدی", () -> grade(w, ok));
        if (!ok) button("جوابم درست بود", () -> grade(w, true));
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
        screen("فهرست لغات");
        button("بازگشت", this::home);
        for (int i = words.length() - 1; i >= 0; i--) {
            final int index = i;
            JSONObject w = words.optJSONObject(i);
            button(w.optString("a") + " : " + w.optString("f"), () -> edit(index));
        }
    }

    void edit(int index) {
        JSONObject w = words.optJSONObject(index);
        screen("ویرایش");
        EditText a = input("لغت عربی", w.optString("a"));
        EditText f = input("معنی فارسی", w.optString("f"));
        button("ذخیره", () -> {
            try {
                w.put("a", a.getText().toString().trim());
                w.put("f", f.getText().toString().trim());
                save();
            } catch (JSONException e) {
                toast("خطا در ذخیره");
            }
            list();
        });
        button("حذف", () -> new AlertDialog.Builder(this)
                .setMessage("این لغت حذف شود؟")
                .setPositiveButton("بله", (d, x) -> {
                    words.remove(index);
                    save();
                    list();
                })
                .setNegativeButton("خیر", null).show());
        button("بازگشت", this::list);
    }

    void settings() {
        screen("تنظیمات");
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
        button(String.format(Locale.US, "ساعت یادآور: %02d:%02d", h, m),
                () -> new TimePickerDialog(this, (v, hour, minute) -> {
                    prefs.edit().putInt("hour", hour).putInt("minute", minute).apply();
                    schedule(this);
                    settings();
                }, h, m, true).show());
        ClipboardManager clip = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        button("کپی پشتیبان لغات", () -> {
            clip.setPrimaryClip(ClipData.newPlainText("backup", words.toString()));
            toast("کپی شد؛ جایی مثل Saved Messages نگه دارید");
        });
        button("بازیابی از متن کپی‌شده", () -> {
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
        button("بازگشت", this::home);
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
