package com.aivision.app;
import android.app.*;
import android.media.projection.*;
import android.media.*;
import android.hardware.display.*;
import org.opencv.android.OpenCVLoader;
import org.opencv.android.Utils;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import java.util.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
public class OverlayActivity extends Activity {
 public void onCreate(Bundle b){super.onCreate(b);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(32,32,32,32);Button start=new Button(this);start.setText("Start overlay test");l.addView(start);start.setOnClickListener(v->{if(!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}startActivityForResult(((MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE)).createScreenCaptureIntent(),42);});Button stop=new Button(this);stop.setText("Stop overlay");l.addView(stop);stop.setOnClickListener(v->stopService(new Intent(this,OverlayService.class)));Button camera=new Button(this);camera.setText("Open previous camera mode");l.addView(camera);camera.setOnClickListener(v->startActivity(new Intent(this,MainActivity.class)));setContentView(l);}
 protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==42&&c==RESULT_OK&&d!=null){startForegroundService(new Intent(this,OverlayService.class).putExtra("code",c).putExtra("data",d));moveTaskToBack(true);}}
 public static class OverlayService extends Service {
 WindowManager wm; View layer; MediaProjection projection; VirtualDisplay display; ImageReader reader; HandlerThread worker; volatile java.util.List<float[]> outlines=Collections.emptyList(); int sw,sh;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){if(layer!=null)return START_NOT_STICKY;if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("capture","Screen capture",NotificationManager.IMPORTANCE_LOW));startForeground(3,new Notification.Builder(this,"capture").setSmallIcon(android.R.drawable.ic_menu_camera).setContentTitle("AI Vision screen capture").build(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
 if(!OpenCVLoader.initLocal()){stopSelf();return START_NOT_STICKY;}
 wm=(WindowManager)getSystemService(WINDOW_SERVICE);android.util.DisplayMetrics dm=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(dm);sw=dm.widthPixels;sh=dm.heightPixels;int w=Math.max(2,sw/2),h=Math.max(2,sh/2);
 worker=new HandlerThread("vision");worker.start();Handler handler=new Handler(worker.getLooper());projection=((MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE)).getMediaProjection(i.getIntExtra("code",0),(Intent)i.getParcelableExtra("data"));projection.registerCallback(new MediaProjection.Callback(){public void onStop(){stopSelf();}},new Handler(Looper.getMainLooper()));reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);reader.setOnImageAvailableListener(r->{try(Image im=r.acquireLatestImage()){if(im==null)return;Image.Plane plane=im.getPlanes()[0];int stride=plane.getRowStride()/4;Bitmap bm=Bitmap.createBitmap(stride,h,Bitmap.Config.ARGB_8888);bm.copyPixelsFromBuffer(plane.getBuffer());Mat full=new Mat();Utils.bitmapToMat(bm,full);bm.recycle();Mat crop=full.submat(0,h,0,w),gray=new Mat(),edges=new Mat(),hier=new Mat();Imgproc.cvtColor(crop,gray,Imgproc.COLOR_RGBA2GRAY);Imgproc.GaussianBlur(gray,gray,new Size(5,5),0);Imgproc.Canny(gray,edges,65,140);java.util.List<MatOfPoint> cs=new ArrayList<>();Imgproc.findContours(edges,cs,hier,Imgproc.RETR_EXTERNAL,Imgproc.CHAIN_APPROX_SIMPLE);java.util.List<float[]> result=new ArrayList<>();for(MatOfPoint ct:cs){double a=Imgproc.contourArea(ct);if(a>w*h*0.008&&a<w*h*0.45&&result.size()<20){org.opencv.core.Point[] pts=ct.toArray();float[] xy=new float[pts.length*2];for(int j=0;j<pts.length;j++){xy[2*j]=(float)(pts[j].x/w);xy[2*j+1]=(float)(pts[j].y/h);}result.add(xy);}ct.release();}crop.release();full.release();gray.release();edges.release();hier.release();outlines=result;if(layer!=null)layer.postInvalidate();}catch(Exception e){android.util.Log.e("AI Vision","capture",e);}},handler);display=projection.createVirtualDisplay("AI Vision",w,h,dm.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);layer=new View(this){Paint p=new Paint(3);protected void onDraw(Canvas c){super.onDraw(c);p.setColor(Color.CYAN);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);for(float[] xy:outlines){if(xy.length<4)continue;Path path=new Path();path.moveTo(xy[0]*getWidth(),xy[1]*getHeight());for(int j=2;j<xy.length;j+=2)path.lineTo(xy[j]*getWidth(),xy[j+1]*getHeight());path.close();c.drawPath(path,p);}}};WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);lp.alpha=0.75f;wm.addView(layer,lp);return START_NOT_STICKY;}
 public void onDestroy(){if(display!=null)display.release();if(reader!=null)reader.close();if(projection!=null)projection.stop();if(worker!=null)worker.quitSafely();if(layer!=null){wm.removeView(layer);layer=null;}super.onDestroy();}
 }
}