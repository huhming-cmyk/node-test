package app.routine;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import org.json.JSONObject;

/** Rings a routine reminder, then re-arms every alarm for its next day. Also re-arms after reboot. */
public class AlarmReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent in) {
    if ("app.routine.ALARM".equals(in.getAction())) {
      String id = in.getStringExtra("id");
      JSONObject o = id == null ? null : Alarms.find(c, id);
      if (o != null) notify(c, o);
    }
    Alarms.scheduleAll(c);
  }

  private void notify(Context c, JSONObject o) {
    Alarms.channel(c);
    String title = o.optString("time") + "  " + o.optString("name");
    String amt = o.optString("amt"), how = o.optString("how");
    int before = o.optInt("before", 0);
    StringBuilder text = new StringBuilder();
    if (before > 0) text.append(before).append("분 후 시작");
    if (!amt.isEmpty()) text.append(text.length() > 0 ? " · " : "").append(amt);
    if (!how.isEmpty()) text.append(text.length() > 0 ? "\n" : "").append(how);
    if (text.length() == 0) text.append("지금 할 시간입니다");
    PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    Notification n = new Notification.Builder(c, Alarms.CHANNEL)
        .setSmallIcon(R.drawable.ic_stat)
        .setColor(0xFF0B5D47)
        .setContentTitle(title)
        .setContentText(text.toString().split("\n")[0])
        .setStyle(new Notification.BigTextStyle().bigText(text))
        .setCategory(Notification.CATEGORY_REMINDER)
        .setContentIntent(open)
        .setAutoCancel(true)
        .build();
    c.getSystemService(NotificationManager.class).notify(o.optString("id").hashCode(), n);
  }
}
