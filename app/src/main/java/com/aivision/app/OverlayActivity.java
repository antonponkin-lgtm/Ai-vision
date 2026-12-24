package com.aivision.app;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
public class OverlayActivity extends Activity {
 public void onCreate(Bundle b){super.onCreate(b);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(32,32,32,32);Button start=new Button(this);start.setText("Start overlay test");l.addView(start);start.setOnClickListener(v->{if(!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}startService(new Intent(this,OverlayService.class));moveTaskToBack(true);});Button stop=new Button(this);stop.setText("Stop overlay");l.addView(stop);stop.setOnClickListener(v->stopService(new Intent(this,OverlayService.class)));Button camera=new Button(this);camera.setText("Open previous camera mode");l.addView(camera);camera.setOnClickListener(v->startActivity(new Intent(this,MainActivity.class)));setContentView(l);}
 public static class OverlayService extends Service {
 WindowManager wm; View layer;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){if(layer!=null)return START_NOT_STICKY;if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}wm=(WindowManager)getSystemService(WINDOW_SERVICE);layer=new View(this){Paint p=new Paint(3);protected void onDraw(Canvas c){super.onDraw(c);p.setColor(Color.GREEN);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);float x=getWidth()/2f,y=getHeight()/2f;c.drawOval(x-100,y-75,x+100,y+75,p);p.setStyle(Paint.Style.FILL);p.setTextSize(32);c.drawText("AI Vision TEST",Math.max(8,x-110),y-90,p);}};WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);lp.alpha=0.75f;wm.addView(layer,lp);return START_NOT_STICKY;}
 public void onDestroy(){if(layer!=null){wm.removeView(layer);layer=null;}super.onDestroy();}
 }
}