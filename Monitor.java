package id.siaga.nusantara;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.work.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class Monitor extends Worker {
    public Monitor(@NonNull Context context,@NonNull WorkerParameters params){super(context,params);}
    static void schedule(Context c){Constraints constraints=new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();PeriodicWorkRequest work=new PeriodicWorkRequest.Builder(Monitor.class,15,TimeUnit.MINUTES).setConstraints(constraints).build();WorkManager.getInstance(c).enqueueUniquePeriodicWork("siaga-monitor",ExistingPeriodicWorkPolicy.KEEP,work);}
    static void cancel(Context c){WorkManager.getInstance(c).cancelUniqueWork("siaga-monitor");}
    static void channel(Context c){NotificationManager n=c.getSystemService(NotificationManager.class);NotificationChannel ch=new NotificationChannel("siaga_alert","Peringatan dan informasi bencana",NotificationManager.IMPORTANCE_HIGH);ch.enableVibration(true);n.createNotificationChannel(ch);}
    static boolean permitted(Context c){return (Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)&&c.getSystemService(NotificationManager.class).areNotificationsEnabled();}
    static void send(Context c,String key,String title,String msg){if(!permitted(c))return;channel(c);Intent i=new Intent(c,MainActivity.class);i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);PendingIntent pi=PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);Notification n=new Notification.Builder(c,"siaga_alert").setSmallIcon(R.drawable.ic_shield).setContentTitle(title).setContentText(msg).setStyle(new Notification.BigTextStyle().bigText(msg)).setContentIntent(pi).setAutoCancel(true).setPriority(Notification.PRIORITY_HIGH).build();c.getSystemService(NotificationManager.class).notify(key.hashCode(),n);}
    static synchronized void once(Context c,String key,String title,String msg){if(!permitted(c)||!Data.prefs(c).getBoolean("monitor",false))return;Set<String> old=new LinkedHashSet<>(Data.prefs(c).getStringSet("sent",Collections.emptySet()));if(old.contains(key))return;send(c,key,title,msg);if(old.size()>=300)old.clear();old.add(key);Data.prefs(c).edit().putStringSet("sent",old).apply();}
    static void quakeAlerts(Context c,Data.Place p,List<Data.Quake> list){if(!p.valid())return;for(Data.Quake q:list){double d=q.distance(p);if(q.recent()&&Double.isFinite(d)&&d<=150&&q.mag>=5)once(c,"q/"+q.id,"Info gempa BMKG • M "+Data.num(q.mag),q.region+" | sekitar "+Data.num(d)+" km dari lokasi tersimpan. "+q.potential+". Ini informasi kejadian, bukan prediksi guncangan.");}}
    static void weatherAlerts(Context c,List<Data.Alert> list){for(Data.Alert a:list)if(a.local)once(c,"w/"+a.id,"Peringatan cuaca BMKG",a.title+". "+a.desc);}
    @NonNull @Override public Result doWork(){Context c=getApplicationContext();if(!Data.prefs(c).getBoolean("monitor",false)||!Data.place(c).valid())return Result.success();Data.Place p=Data.place(c);boolean failed=false;try{quakeAlerts(c,p,Data.quakes("gempaterkini.json"));}catch(Exception e){failed=true;}try{weatherAlerts(c,Data.alerts(p));}catch(Exception e){failed=true;}return failed?Result.retry():Result.success();}
}
