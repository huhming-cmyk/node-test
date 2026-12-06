package app.routine;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;

/** Keeps one pending alarm per routine, always for its next occurrence. */
final class Alarms {
  static final String CHANNEL = "routine";
  private static final String PREFS = "alarms";

  static void save(Context c, String json) {
    prefs(c).edit().putString("list", json).apply();
    scheduleAll(c);
  }

  static JSONArray list(Context c) {
    try { return new JSONArray(prefs(c).getString("list", "[]")); } catch (Exception e) { return new JSONArray(); }
  }

  static JSONObject find(Context c, String id) {
    JSONArray a = list(c);
    for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null && id.equals(o.optString("id"))) return o; }
    return null;
  }

  static void scheduleAll(Context c) {
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    SharedPreferences p = prefs(c);
    // cancel everything scheduled before
    for (String id : p.getString("ids", "").split(",")) if (!id.isEmpty()) am.cancel(pending(c, id));
    JSONArray a = list(c);
    StringBuilder ids = new StringBuilder();
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.optJSONObject(i);
      if (o == null) continue;
      long at = next(o);
      if (at <= 0) continue;
      String id = o.optString("id");
      PendingIntent pi = pending(c, id);
      if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
      else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
      ids.append(id).append(',');
    }
    p.edit().putString("ids", ids.toString()).apply();
  }

  /** Next time (ms) this routine's reminder should ring, or 0. */
  static long next(JSONObject o) {
    String[] t = o.optString("time", "07:00").split(":");
    int mins = Integer.parseInt(t[0]) * 60 + (t.length > 1 ? Integer.parseInt(t[1]) : 0);
    int before = o.optInt("before", 0);
    JSONArray days = o.optJSONArray("days");
    if (days == null || days.length() == 0) return 0;
    long now = System.currentTimeMillis();
    for (int d = 0; d <= 8; d++) {
      Calendar cal = Calendar.getInstance();
      cal.add(Calendar.DAY_OF_YEAR, d);
      int dow = cal.get(Calendar.DAY_OF_WEEK) - 1;   // 0 = Sunday, as in the page
      boolean on = false;
      for (int i = 0; i < days.length(); i++) if (days.optInt(i) == dow) on = true;
      if (!on) continue;
      cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
      long at = cal.getTimeInMillis() + (mins - before) * 60_000L;
      if (at > now + 1000) return at;
    }
    return 0;
  }

  static PendingIntent pending(Context c, String id) {
    Intent i = new Intent(c, AlarmReceiver.class).setAction("app.routine.ALARM").putExtra("id", id);
    return PendingIntent.getBroadcast(c, id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void channel(Context c) {
    NotificationChannel ch = new NotificationChannel(CHANNEL, "루틴 알림", NotificationManager.IMPORTANCE_HIGH);
    ch.setDescription("정해진 시간에 루틴을 알려 줍니다");
    ch.enableVibration(true);
    c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
  }

  private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
}
