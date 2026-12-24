package com.aivision.app;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.*;
import java.util.*;
import java.util.regex.*;
public class ResultService extends AccessibilityService {
 static volatile List<float[]> selected=Collections.emptyList();
 static volatile long updated=0;
 static final Pattern BLOCK=Pattern.compile("VISION_RESULT:([0-9.,;| ]{3,4000}):END");
 public void onAccessibilityEvent(AccessibilityEvent e){
 if(e.getPackageName()==null||!e.getPackageName().toString().equals("com.openai.chatgpt"))return;
 AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return;
 StringBuilder b=new StringBuilder();walk(root,b,0);Matcher m=BLOCK.matcher(b);String last=null;while(m.find())last=m.group(1);if(last==null)return;
 List<float[]> out=new ArrayList<>();try{for(String poly:last.split("\\|")){String[] pairs=poly.trim().split(";");if(pairs.length<3||pairs.length>100)continue;float[] xy=new float[pairs.length*2];for(int j=0;j<pairs.length;j++){String[] p=pairs[j].trim().split(",");if(p.length!=2)throw new IllegalArgumentException();for(int k=0;k<2;k++){float v=Float.parseFloat(p[k].trim());if(!Float.isFinite(v)||v<0||v>1000)throw new IllegalArgumentException();xy[2*j+k]=v/1000f;}}out.add(xy);}if(!out.isEmpty()){selected=out;updated=android.os.SystemClock.elapsedRealtime();}}catch(Exception ignored){}
 }
 void walk(AccessibilityNodeInfo n,StringBuilder b,int depth){if(depth>30||b.length()>100000)return;if(n.getText()!=null)b.append(n.getText()).append('\n');for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null){walk(c,b,depth+1);c.recycle();}}}
 public void onInterrupt(){selected=Collections.emptyList();updated=0;}
}