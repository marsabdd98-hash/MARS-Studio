package kz.mars.pocketstudio;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.util.Base64;
import java.io.*;
public class Main extends Activity {
 WebView w;
 PermissionRequest request;
 ValueCallback<Uri[]> picker;
 OutputStream stream;
 static final String ROOT="https://studio.invalid/";
 public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(0xff11111a);
  getWindow().setNavigationBarColor(0xff11111a);
  getWindow().addFlags(128);
  w=new WebView(this);
  setContentView(w);
  WebSettings s=w.getSettings();
  s.setJavaScriptEnabled(true);
  s.setDomStorageEnabled(true);
  s.setAllowFileAccess(false);
  s.setAllowContentAccess(false);
  s.setMediaPlaybackRequiresUserGesture(false);
  w.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    if(r.getUrl().toString().equals(ROOT))try{
     return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));
    }catch(Exception e){}
    return new WebResourceResponse("text/plain","UTF-8",null);
   }
  });
  w.setWebChromeClient(new WebChromeClient(){
   public void onPermissionRequest(PermissionRequest p){
    if(!p.getOrigin().toString().matches("https://studio[.]invalid/?")||request!=null){p.deny();return;}
    request=p;
    if(checkSelfPermission("android.permission.RECORD_AUDIO")==PackageManager.PERMISSION_GRANTED)grant(true);
    else requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},9);
   }
   public void onPermissionRequestCanceled(PermissionRequest p){if(request==p)request=null;}
   public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams f){
    if(picker!=null)picker.onReceiveValue(null);
    picker=cb;
    try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"),1);}
    catch(Exception e){picker=null;cb.onReceiveValue(null);}
    return true;
   }
  });
  w.addJavascriptInterface(new Export(),"Mars");
  w.loadUrl(ROOT);
 }
 void grant(boolean yes){
  if(request!=null){if(yes)request.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});else request.deny();request=null;}
 }
 public void onRequestPermissionsResult(int i,String[] p,int[] g){grant(g.length>0&&g[0]==0);}
 public class Export {
  @JavascriptInterface public void choose(){runOnUiThread(()->{
   try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/wav").putExtra(Intent.EXTRA_TITLE,"MARS-"+System.currentTimeMillis()+".wav"),2);}
   catch(Exception e){ready(false);}
  });}
  @JavascriptInterface public synchronized boolean write(String data){
   try{stream.write(Base64.decode(data,0));return true;}catch(Exception e){finishFile();return false;}
  }
  @JavascriptInterface public synchronized boolean finishFile(){
   try{stream.close();return true;}catch(Exception e){return false;}finally{stream=null;}
  }
 }
 void ready(boolean ok){w.evaluateJavascript("destination("+ok+")",null);}
 protected void onActivityResult(int i,int code,Intent data){
  Uri u=code==RESULT_OK&&data!=null?data.getData():null;
  if(i==1&&picker!=null){picker.onReceiveValue(u==null?null:new Uri[]{u});picker=null;}
  if(i==2){
   try{if(u!=null)stream=new BufferedOutputStream(getContentResolver().openOutputStream(u,"wt"));}catch(Exception e){stream=null;}
   ready(stream!=null);
  }
 }
 protected void onStop(){w.evaluateJavascript("if(window.halt)halt()",null);super.onStop();}
 public void onBackPressed(){w.evaluateJavascript("if(window.halt)halt()",null);moveTaskToBack(true);}
 protected void onDestroy(){if(stream!=null)new Export().finishFile();w.destroy();super.onDestroy();}
}
