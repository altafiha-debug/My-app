package com.example.myapp;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

public class App extends MainActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setAlarm(this);
        open(getIntent());
        if (Ringer.ringing) startActivity(new Intent(this, Screen.class));
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        open(i);
    }

    void open(Intent i) {
        String go = i.getStringExtra("go");
        i.removeExtra("go");
        if ("review".equals(go)) review();
        if ("add".equals(go)) add();
    }

    @Override
    void settings() {
        super.settings();
        setAlarm(this);
        button("🎵 انتخاب زنگ آلارم", 0xFF8E24AA, () -> {
            Intent i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
            i.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM);
            i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
            i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, sound(this));
            startActivityForResult(i, 5);
        });
        button("🔊 آزمایش آلارم", 0xFF8E24AA, () -> {
            ring(this);
            startActivity(new Intent(this, Screen.class));
        });
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 5 || data == null) return;
        Uri uri = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
        if (uri == null) return;
        getSharedPreferences("data", MODE_PRIVATE).edit()
                .putString("sound", uri.toString()).apply();
        toast("زنگ انتخاب شد");
    }

    static Uri sound(Context c) {
        String s = c.getSharedPreferences("data", MODE_PRIVATE).getString("sound", null);
        if (s != null) return Uri.parse(s);
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
    }

    static void ring(Context c) {
        Intent i = new Intent(c, Ringer.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    static void silence(Context c) {
        Ringer.ringing = false;
        c.stopService(new Intent(c, Ringer.class));
    }

    static void setAlarm(Context c) {
        SharedPreferences p = c.getSharedPreferences("data", MODE_PRIVATE);
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, p.getInt("hour", 17));
        t.set(Calendar.MINUTE, p.getInt("minute", 0));
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis())
            t.add(Calendar.DATE, 1);
        setAt(c, t.getTimeInMillis(), 10, "daily");
    }

    static void setAt(Context c, long time, int code, String action) {
        AlarmManager am = (AlarmManager) c.getSystemService(ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(c, code,
                new Intent(c, Receiver.class).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
            return;
        }
        PendingIntent show = PendingIntent.getActivity(c, 2,
                new Intent(c, App.class), PendingIntent.FLAG_IMMUTABLE);
        am.setAlarmClock(new AlarmManager.AlarmClockInfo(time, show), pi);
    }

    public static class Receiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if ("daily".equals(a) || "snooze".equals(a)) {
                try {
                    ring(c);
                } catch (Exception e) {
                    Toast.makeText(c, "وقت مرور لغت‌هاست", Toast.LENGTH_LONG).show();
                }
            }
            setAlarm(c);
        }
    }

    public static class Ringer extends Service {
        static boolean ringing;
        MediaPlayer player;
        Vibrator vibrator;

        @Override
        public IBinder onBind(Intent i) {
            return null;
        }

        @Override
        public int onStartCommand(Intent i, int flags, int id) {
            NotificationManager nm =
                    (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            Notification.Builder n;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(
                        "alarm", "آلارم", NotificationManager.IMPORTANCE_HIGH);
                ch.setSound(null, null);
                nm.createNotificationChannel(ch);
                n = new Notification.Builder(this, "alarm");
            } else {
                n = new Notification.Builder(this).setPriority(Notification.PRIORITY_MAX);
            }
            if (Build.VERSION.SDK_INT >= 31)
                n.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
            PendingIntent screen = PendingIntent.getActivity(this, 3,
                    new Intent(this, Screen.class), PendingIntent.FLAG_IMMUTABLE);
            startForeground(7, n.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("ماکان یار")
                    .setContentText("برای قطع زنگ اینجا بزنید")
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setContentIntent(screen)
                    .setFullScreenIntent(screen, true)
                    .setOngoing(true)
                    .build());
            if (!ringing) {
                ringing = true;
                play();
            }
            return START_STICKY;
        }

        void play() {
            if (!start(sound(this)))
                start(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
            vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            vibrator.vibrate(new long[]{0, 800, 600}, 0,
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM).build());
        }

        boolean start(Uri uri) {
            try {
                player = new MediaPlayer();
                player.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM).build());
                player.setDataSource(this, uri);
                player.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
                player.setLooping(true);
                player.prepare();
                player.start();
                return true;
            } catch (Exception e) {
                player.release();
                player = null;
                return false;
            }
        }

        @Override
        public void onDestroy() {
            ringing = false;
            if (player != null) player.release();
            if (vibrator != null) vibrator.cancel();
            super.onDestroy();
        }
    }

    public static class Screen extends Activity {
        @Override
        protected void onCreate(Bundle b) {
            super.onCreate(b);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            LinearLayout page = new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            page.setGravity(Gravity.CENTER);
            page.setPadding(60, 60, 60, 60);
            page.setBackgroundColor(0xFF00695C);
            TextView t = new TextView(this);
            t.setText("⏰\nوقت ماکان یار است");
            t.setTextSize(32);
            t.setTextColor(Color.WHITE);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, 0, 0, 100);
            page.addView(t);
            boolean due = hasDue();
            add(page, due ? "▶️ شروع مرور" : "➕ افزودن لغت", () -> {
                silence(this);
                startActivity(new Intent(this, App.class)
                        .putExtra("go", due ? "review" : "add")
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                                | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                finish();
            });
            add(page, "😴 ۱۰ دقیقه بعد", () -> {
                silence(this);
                setAt(this, System.currentTimeMillis() + 600000, 11, "snooze");
                finish();
            });
            setContentView(page);
        }

        void add(LinearLayout page, String s, Runnable action) {
            Button b = new Button(this);
            b.setText(s);
            b.setTextSize(22);
            b.setPadding(30, 50, 30, 50);
            b.setOnClickListener(v -> action.run());
            page.addView(b, new LinearLayout.LayoutParams(-1, -2));
        }

        boolean hasDue() {
            try {
                JSONArray words = new JSONArray(
                        getSharedPreferences("data", MODE_PRIVATE).getString("words", "[]"));
                for (int i = 0; i < words.length(); i++)
                    if (words.getJSONObject(i).optLong("due") <= MainActivity.today())
                        return true;
            } catch (JSONException e) {
                return false;
            }
            return false;
        }

        @Override
        public void onBackPressed() {
        }
    }
}
