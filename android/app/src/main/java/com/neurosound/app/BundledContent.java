package com.neurosound.app;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.net.Uri;
import android.webkit.WebResourceResponse;
import androidx.webkit.WebViewAssetLoader;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

/** Serve only the immutable bundled application at a secure synthetic origin. */
final class BundledContent {
 static final String HOST="appassets.androidplatform.net", ORIGIN="https://"+HOST;
 private final Context context;
 private final WebViewAssetLoader loader;
 BundledContent(Context context){
   this.context=context;
   loader=new WebViewAssetLoader.Builder().addPathHandler("/",path->{
       try { String name=clean("/"+path); if(name==null)return error(404,"Not Found"); return response(mime(name),200,"OK",Collections.emptyMap(),context.getAssets().open("www/"+name)); }catch(IOException e){return error(404,"Not Found");}
   }).build();
 }
 static boolean local(Uri uri){return uri!=null&&"https".equals(uri.getScheme())&&HOST.equals(uri.getHost())&&uri.getPort()==-1&&uri.getUserInfo()==null;}
 static String clean(String path){if(path==null||path.equals("/"))return "index.html";String p=path.substring(1);if(!p.matches("[A-Za-z0-9._/-]+")||p.contains("..")||p.contains("//")||p.endsWith("/"))return null;return p;}
 static String mime(String s){if(s.endsWith(".html"))return "text/html";if(s.endsWith(".css"))return "text/css";if(s.endsWith(".js"))return "application/javascript";if(s.endsWith(".json")||s.endsWith(".webmanifest"))return "application/json";if(s.endsWith(".svg"))return "image/svg+xml";if(s.endsWith(".ogg"))return "audio/ogg";if(s.endsWith(".wav"))return "audio/wav";if(s.endsWith(".webm"))return "video/webm";return "text/plain";}
 static WebResourceResponse error(int status,String reason){return response("text/plain",status,reason,Collections.emptyMap(),new ByteArrayInputStream(reason.getBytes(StandardCharsets.UTF_8)));}
 static WebResourceResponse response(String type,int status,String reason,Map<String,String> extra,InputStream data){
    Map<String,String> headers=new HashMap<>(extra);headers.put("X-Content-Type-Options","nosniff");
    headers.put("Content-Security-Policy","default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; media-src 'self' blob:; connect-src 'self'; worker-src 'self' blob:; object-src 'none'; frame-src 'none'; base-uri 'none'; form-action 'none'");
    return new WebResourceResponse(type,type.startsWith("text/")||type.contains("javascript")||type.contains("json")||type.contains("svg")?"UTF-8":null,status,reason,headers,data);
 }
 WebResourceResponse serve(Uri uri,Map<String,String> requestHeaders,String method){
   if(!local(uri))return error(403,"Forbidden");
   if(!"GET".equals(method)&&!"HEAD".equals(method))return error(405,"Method Not Allowed");
   String name=clean(uri.getPath());if(name==null)return error(404,"Not Found");
   if(!(name.startsWith("audio/")||name.startsWith("visuals/"))||!(name.endsWith(".wav")||name.endsWith(".ogg")||name.endsWith(".webm"))){
      WebResourceResponse r=loader.shouldInterceptRequest(uri);
      return r==null?error(404,"Not Found"):r;
   }
   AssetFileDescriptor afd=null;
   try{
      afd=context.getAssets().openFd("www/"+name);long size=afd.getLength(),start=0,end=size-1;
      String range=null;for(Map.Entry<String,String> item:requestHeaders.entrySet())if("Range".equalsIgnoreCase(item.getKey()))range=item.getValue();
      Map<String,String> headers=new HashMap<>();headers.put("Accept-Ranges","bytes");
      if(range!=null){
         Matcher m=Pattern.compile("bytes=(\\d*)-(\\d*)").matcher(range.trim());
         if(!m.matches()||(m.group(1).isEmpty()&&m.group(2).isEmpty())){afd.close();headers.put("Content-Range","bytes */"+size);return response(mime(name),416,"Range Not Satisfiable",headers,new ByteArrayInputStream(new byte[0]));}
         if(m.group(1).isEmpty()){long suffix=Long.parseLong(m.group(2));start=Math.max(0,size-suffix);}else{start=Long.parseLong(m.group(1));if(!m.group(2).isEmpty())end=Math.min(end,Long.parseLong(m.group(2)));}
         if(start>=size||start>end){afd.close();headers.put("Content-Range","bytes */"+size);return response(mime(name),416,"Range Not Satisfiable",headers,new ByteArrayInputStream(new byte[0]));}
         headers.put("Content-Range","bytes "+start+"-"+end+"/"+size);
      }
      long length=end-start+1;headers.put("Content-Length",Long.toString(length));
      if("HEAD".equals(method)){afd.close();return response(mime(name),range==null?200:206,range==null?"OK":"Partial Content",headers,new ByteArrayInputStream(new byte[0]));}
      InputStream stream=afd.createInputStream();long left=start;while(left>0){long n=stream.skip(left);if(n<=0){if(stream.read()<0)throw new EOFException();n=1;}left-=n;}
      final long total=length;
      InputStream bounded=new FilterInputStream(stream){long remaining=total;@Override public int read()throws IOException{if(remaining<=0)return -1;int n=super.read();if(n>=0)remaining--;return n;}@Override public int read(byte[] b,int off,int len)throws IOException{if(len==0)return 0;if(remaining<=0)return -1;int n=super.read(b,off,(int)Math.min(len,remaining));if(n>0)remaining-=n;return n;}};
      return response(mime(name),range==null?200:206,range==null?"OK":"Partial Content",headers,bounded);
   }catch(IOException|RuntimeException e){if(afd!=null)try{afd.close();}catch(IOException ignored){}return error(404,"Not Found");}
 }
}
