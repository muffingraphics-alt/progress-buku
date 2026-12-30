package id.muffingraphics.muffinflow;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import java.util.Map;

public final class MuffinMessagingService extends FirebaseMessagingService {
  private static final String CHANNEL="muffinflow_updates";
  @Override public void onNewToken(String token){
    getSharedPreferences("fcm",MODE_PRIVATE).edit().putString("pending_token",token).apply();
    // The backend must bind this token to an authenticated MuffinFlow session.
  }
  @Override public void onMessageReceived(RemoteMessage message){
    Map<String,String> d=message.getData();
    String go=d.get("go");
    if(!"chat".equals(go)&&!"inbox".equals(go)&&!"books".equals(go))go="inbox";
    Intent target=new Intent(this,MainActivity.class)
      .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("go",go);
    for(String k:new String[]{"peer","code","period","n"})if(d.containsKey(k))target.putExtra(k,d.get(k));
    PendingIntent open=PendingIntent.getActivity(this,(int)(System.currentTimeMillis()&0x7fffffff),
      target,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    NotificationManager mgr=(NotificationManager)getSystemService(Context.NOTIFICATION_SERVICE);
    mgr.createNotificationChannel(new NotificationChannel(CHANNEL,"MuffinFlow",NotificationManager.IMPORTANCE_HIGH));
    String title=d.get("title"),body=d.get("body");
    Notification n=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle(title==null?"MuffinFlow":title).setContentText(body==null?"Ada aktivitas baru":body)
      .setContentIntent(open).setAutoCancel(true).build();
    mgr.notify((int)(System.currentTimeMillis()&0x7fffffff),n);
  }
}
