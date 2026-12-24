package com.aivision.app;
import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.content.pm.PackageManager;
import org.opencv.android.*;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import java.util.*;

public class MainActivity extends Activity implements CameraBridgeViewBase.CvCameraViewListener2 {
 JavaCameraView camera;
 static class Track { Point p; int id, age; Track(Point p,int id){this.p=p;this.id=id;} }
 ArrayList<Track> tracks=new ArrayList<>(); int next=1;
 public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);camera=new JavaCameraView(this,0);camera.setCvCameraViewListener(this);camera.setMaxFrameSize(960,720);setContentView(camera);if(!OpenCVLoader.initLocal()){android.widget.Toast.makeText(this,"OpenCV initialization failed",1).show();return;} if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.CAMERA},1);else camera.setCameraPermissionGranted();}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(g.length>0&&g[0]==0){camera.setCameraPermissionGranted();camera.enableView();}}
 public void onResume(){super.onResume();if(camera!=null&&checkSelfPermission(android.Manifest.permission.CAMERA)==0)camera.enableView();}
 public void onPause(){super.onPause();if(camera!=null)camera.disableView();}
 public void onDestroy(){super.onDestroy();if(camera!=null)camera.disableView();}
 public void onCameraViewStarted(int w,int h){tracks.clear();next=1;}
 public void onCameraViewStopped(){}
 public Mat onCameraFrame(CameraBridgeViewBase.CvCameraViewFrame frame){
 Mat rgba=frame.rgba(), rgb=new Mat(), hsv=new Mat(), a=new Mat(), b=new Mat(), mask=new Mat(), hierarchy=new Mat();
 Imgproc.cvtColor(rgba,rgb,Imgproc.COLOR_RGBA2RGB);Imgproc.cvtColor(rgb,hsv,Imgproc.COLOR_RGB2HSV);
 Core.inRange(hsv,new Scalar(0,65,45),new Scalar(28,255,255),a);Core.inRange(hsv,new Scalar(165,65,45),new Scalar(180,255,255),b);Core.bitwise_or(a,b,mask);
 Mat kernel=Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE,new Size(5,5));Imgproc.morphologyEx(mask,mask,Imgproc.MORPH_OPEN,kernel);
 List<MatOfPoint> contours=new ArrayList<>();Imgproc.findContours(mask,contours,hierarchy,Imgproc.RETR_EXTERNAL,Imgproc.CHAIN_APPROX_SIMPLE);
 for(Track t:tracks)t.age++;Set<Integer> used=new HashSet<>();
 for(MatOfPoint c:contours){double area=Imgproc.contourArea(c);Rect r=Imgproc.boundingRect(c);if(area>350&&area<rgba.total()*0.55&&r.width>15&&r.height>15){Point p=new Point(r.x+r.width/2.0,r.y+r.height/2.0);Track best=null;double dist=85;for(Track t:tracks){double d=Math.hypot(t.p.x-p.x,t.p.y-p.y);if(!used.contains(t.id)&&d<dist){dist=d;best=t;}}if(best==null){best=new Track(p,next++);tracks.add(best);}best.p=p;best.age=0;used.add(best.id);Imgproc.drawContours(rgba,Collections.singletonList(c),-1,new Scalar(60,255,100,255),3);Imgproc.putText(rgba,"#"+best.id,p,Imgproc.FONT_HERSHEY_SIMPLEX,0.9,new Scalar(255,255,255,255),3);}c.release();}
 tracks.removeIf(t->t.age>12);Imgproc.putText(rgba,"AI Vision | Red / orange: "+used.size(),new Point(12,30),Imgproc.FONT_HERSHEY_SIMPLEX,0.65,new Scalar(255,255,255,255),2);
 rgb.release();hsv.release();a.release();b.release();mask.release();hierarchy.release();kernel.release();return rgba;
 }
}