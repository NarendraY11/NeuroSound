package com.neurosound.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

public final class MainActivity extends Activity {
 private static final int PICK=401, SAVE=402;
 WebView web;
 private ValueCallback<Uri[]> fileCallback;
 private String pendingExport;
 @Override public void onCreate(Bundle saved){
    super.onCreate(saved);
    FrameLayout root=new FrameLayout(this);root.setBackgroundColor(0xff101713);
    root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i.consumeSystemWindowInsets();});
    web=new WebView(this);web.setBackgroundColor(0xff101713);root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
    WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setMediaPlaybackRequiresUserGesture(true);s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSafeBrowsingEnabled(true);
    CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
    BundledContent content=new BundledContent(this);
    web.setWebViewClient(new WebViewClient(){
      @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest req){return content.serve(req.getUrl(),req.getRequestHeaders(),req.getMethod());}
      @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){
        Uri u=req.getUrl();if(!req.isForMainFrame())return true;
        if(BundledContent.local(u)){
           if("/native-player".equals(u.getPath())){if(req.hasGesture())openNative();return true;}
           return !("/".equals(u.getPath())||"/index.html".equals(u.getPath()));
        }
        if(req.hasGesture()&&"https".equals(u.getScheme())){try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){Toast.makeText(MainActivity.this,"No browser available",Toast.LENGTH_SHORT).show();}}
        return true;
      }
      @Override public void onReceivedSslError(WebView v,SslErrorHandler h,android.net.http.SslError e){h.cancel();}
    });
    web.setWebChromeClient(new WebChromeClient(){
      @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> cb,FileChooserParams params){
         if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=cb;
         Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
         try{startActivityForResult(intent,PICK);}catch(Exception e){fileCallback.onReceiveValue(null);fileCallback=null;}return true;
      }
      @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
      @Override public boolean onJsConfirm(WebView view,String url,String message,JsResult result){new android.app.AlertDialog.Builder(MainActivity.this).setMessage(message).setPositiveButton("Continue",(d,w)->result.confirm()).setNegativeButton("Cancel",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}
    });
    // The only JS bridge writes explicitly requested local JSON exports. Remote pages and frames are blocked.
    web.addJavascriptInterface(new ExportBridge(),"NeuroAndroid");
    if(saved==null||web.restoreState(saved)==null)web.loadUrl(BundledContent.ORIGIN+"/index.html");
 }
 private void openNative(){
    if(web==null)return;
    web.evaluateJavascript("(function(){try{stopRecord();document.getElementById('music').pause();stop('Switched to native background player');}catch(e){}return true})()",v->{if(!isFinishing())startActivity(new Intent(this,BackgroundActivity.class));});
 }
 public final class ExportBridge {
    @JavascriptInterface public void saveJson(String name,String json){
       if(!("neurosound-preferences.json".equals(name)||"neurosound-history.json".equals(name))||json==null||json.length()>2000000)return;
       runOnUiThread(()->{if(isFinishing()||pendingExport!=null||!BundledContent.local(Uri.parse(web.getUrl())))return;pendingExport=json;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(i,SAVE);}catch(Exception e){pendingExport=null;Toast.makeText(MainActivity.this,"Export unavailable",Toast.LENGTH_SHORT).show();}});
    }
 }
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);
    Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
    if(req==PICK&&fileCallback!=null){ValueCallback<Uri[]> cb=fileCallback;fileCallback=null;String mime=uri==null?null:getContentResolver().getType(uri);cb.onReceiveValue(uri!=null&&"content".equals(uri.getScheme())&&mime!=null&&mime.startsWith("audio/")?new Uri[]{uri}:null);}
    if(req==SAVE){String json=pendingExport;pendingExport=null;if(uri!=null&&json!=null)try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException();out.write(json.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Export saved",Toast.LENGTH_SHORT).show();}catch(IOException|SecurityException e){Toast.makeText(this,"Could not save export",Toast.LENGTH_SHORT).show();}}
 }
 @Override public void onBackPressed(){if(web!=null){web.evaluateJavascript("(function(){if(document.querySelector('dialog[open]')){document.querySelector('dialog[open]').close();return true;}if(location.hash!=='#home'){go('home');return true;}return false;})()",v->{if("false".equals(v))super.onBackPressed();});}else super.onBackPressed();}
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);if(web!=null)web.saveState(out);}
 @Override protected void onPause(){super.onPause();if(web!=null)web.onPause();}
 @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
 @Override protected void onDestroy(){if(fileCallback!=null){fileCallback.onReceiveValue(null);fileCallback=null;}if(web!=null){web.removeJavascriptInterface("NeuroAndroid");web.destroy();web=null;}super.onDestroy();}
}
