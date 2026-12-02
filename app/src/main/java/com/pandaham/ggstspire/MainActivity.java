package com.pandaham.ggstspire;
import android.app.*;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.*;
import android.view.WindowManager;
import android.widget.Toast;
import android.util.AtomicFile;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.*;
import org.json.JSONObject;
public class MainActivity extends Activity {
 private WebView web;
 private ValueCallback<Uri[]> picker;
 private String pendingBackup;
 private AtomicFile current, previous;
 private boolean busy=false;
 private final Object mediaLock=new Object();
 private static final String MEDIA_API="https://api.github.com/repos/pandaham/Ggst-spire/contents/app/src/main/assets/media/";
 private static final String RAW="https://raw.githubusercontent.com/pandaham/Ggst-spire/main/app/src/main/assets/media/";
 private static final String HOME="https://appassets.androidplatform.net/index.html";
 private static final String API="https://api.github.com/repos/pandaham/Ggst-spire/contents/app/src/main/assets/index.html?ref=main";
 private static final int MAX=2000000;
 @Override public void onCreate(Bundle b) {
  super.onCreate(b);
  current=new AtomicFile(new File(getFilesDir(),"rpg-content.html"));
  previous=new AtomicFile(new File(getFilesDir(),"rpg-previous.html"));
  getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
  web=new WebView(this);setContentView(web);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !HOME.equals(r.getUrl().toString());}
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    if(HOME.equals(r.getUrl().toString())){try{byte[] bundled=read(getAssets().open("index.html"),MAX);byte[] data=bundled;try{byte[] stored=current.readFully();if(version(stored)>=version(bundled))data=stored;}catch(Exception ignored){}return new WebResourceResponse("text/html","UTF-8",new ByteArrayInputStream(data));}catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream("Content load failed".getBytes(StandardCharsets.UTF_8)));}}
    String url=r.getUrl().toString();if(url.startsWith("https://appassets.androidplatform.net/media/")){String rel=url.substring("https://appassets.androidplatform.net/media/".length());return serveMedia(rel);}
    return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
   }
  });
  web.addJavascriptInterface(new Object(){@JavascriptInterface public void exportSave(String json){runOnUiThread(()->{pendingBackup=json;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"ggst-rpg-save.json");startActivityForResult(i,2);});}},"NativeSave");
  web.addJavascriptInterface(new Object(){@JavascriptInterface public void check(int v){runOnUiThread(()->checkUpdate(v));}@JavascriptInterface public void rollback(){runOnUiThread(()->rollbackContent());}},"NativeUpdate");
  web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){if(picker!=null)picker.onReceiveValue(null);picker=c;try{startActivityForResult(p.createIntent(),1);}catch(Exception e){picker.onReceiveValue(null);picker=null;}return true;}});
  web.loadUrl(HOME);
 }
 private boolean allowed(String p){return p.equals("manifest.json")||p.matches("images/(char|mob)_[a-z]+\\.png")||p.equals("images/battle.jpg")||p.matches("(sfx|bgm)/[a-z]+\\.mp3");}
 private File mediaRoot(){return new File(getFilesDir(),"shared-media");}
 private WebResourceResponse serveMedia(String rel){synchronized(mediaLock){if(!allowed(rel))return missing();try{File cached=new File(mediaRoot(),rel);InputStream in;if(mediaRoot().isDirectory()){if(!cached.isFile())return missing();in=new FileInputStream(cached);}else in=getAssets().open("media/"+rel);String mime=rel.endsWith(".json")?"application/json":rel.endsWith(".png")?"image/png":rel.endsWith(".jpg")?"image/jpeg":"audio/mpeg";return new WebResourceResponse(mime,rel.endsWith(".json")?"UTF-8":null,in);}catch(Exception e){return missing();}}}
 private WebResourceResponse missing(){return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
 private byte[] download(String address,int max)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setInstanceFollowRedirects(false);c.setRequestProperty("User-Agent","GGST-RPG-Android");try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());return read(c.getInputStream(),max);}finally{c.disconnect();}}
 private void syncMedia()throws Exception{
  String prefix="app/src/main/assets/media/";
  JSONObject tree=new JSONObject(new String(download("https://api.github.com/repos/pandaham/Ggst-spire/git/trees/main?recursive=1",2000000),StandardCharsets.UTF_8));
  if(tree.optBoolean("truncated"))throw new IOException("incomplete asset list");
  org.json.JSONArray entries=tree.getJSONArray("tree"),files=new org.json.JSONArray();
  java.util.Map<String,String> hashes=new java.util.TreeMap<>();
  for(int i=0;i<entries.length();i++){JSONObject e=entries.getJSONObject(i);String path=e.getString("path");if(!path.startsWith(prefix)||!e.getString("type").equals("blob"))continue;String rel=path.substring(prefix.length());if(allowed(rel)&&!rel.equals("manifest.json"))hashes.put(rel,e.getString("sha"));}
  if(hashes.size()>40)throw new IOException("too many assets");
  for(String rel:hashes.keySet())files.put(rel);
  byte[] manifest=new JSONObject().put("version",1).put("files",files).toString().getBytes(StandardCharsets.UTF_8);
  File tmp=new File(getFilesDir(),"media-staging");deleteTree(tmp);if(!tmp.mkdirs())throw new IOException("staging");long total=0;
  try{for(String rel:hashes.keySet()){File cached=new File(mediaRoot(),rel);byte[] data=null;if(cached.isFile()){try{byte[] old=read(new FileInputStream(cached),30*1024*1024);if(gitHash(old).equals(hashes.get(rel)))data=old;}catch(Exception ignored){}}if(data==null){data=download(RAW+rel,30*1024*1024);if(!gitHash(data).equals(hashes.get(rel)))throw new IOException("asset hash mismatch");}total+=data.length;if(total>120L*1024*1024)throw new IOException("total size limit");File dest=new File(tmp,rel);dest.getParentFile().mkdirs();write(new AtomicFile(dest),data);}
  write(new AtomicFile(new File(tmp,"manifest.json")),manifest);
  synchronized(mediaLock){File root=mediaRoot(),old=new File(getFilesDir(),"media-old");deleteTree(old);if(root.exists()&&!root.renameTo(old))throw new IOException("media backup");if(!tmp.renameTo(root)){old.renameTo(root);throw new IOException("media activation");}deleteTree(old);}}finally{deleteTree(tmp);}
 }
 private void deleteTree(File f){if(f.isDirectory()){File[] children=f.listFiles();if(children!=null)for(File child:children)deleteTree(child);}f.delete();}
 private static byte[] read(InputStream input,int max)throws Exception{try(InputStream in=input;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>max)throw new IOException("size limit");out.write(buf,0,n);}return out.toByteArray();}}
 private static int version(byte[] data)throws Exception{String t=new String(data,StandardCharsets.UTF_8);Matcher m=Pattern.compile("const VERSION=(\\d+),KEY='ggst\\.rpg\\.save\\.v1'").matcher(t);if(!m.find()||!t.endsWith("</html>"))throw new IOException("invalid RPG content");return Integer.parseInt(m.group(1));}
 private static void write(AtomicFile f,byte[] data)throws Exception{FileOutputStream out=null;try{out=f.startWrite();out.write(data);f.finishWrite(out);}catch(Exception e){if(out!=null)f.failWrite(out);throw e;}}
 private static String gitHash(byte[] data)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-1");d.update(("blob "+data.length+"\0").getBytes(StandardCharsets.UTF_8));byte[] hash=d.digest(data);StringBuilder b=new StringBuilder();for(byte x:hash)b.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return b.toString();}
 private void toast(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
 private void checkUpdate(int installed){if(busy)return;busy=true;toast("업데이트 확인 중");new Thread(()->{try{
  HttpURLConnection c=(HttpURLConnection)new URL(API).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept","application/vnd.github+json");c.setRequestProperty("User-Agent","GGST-RPG-Android");
  JSONObject obj;try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());obj=new JSONObject(new String(read(c.getInputStream(),MAX*2),StandardCharsets.UTF_8));}finally{c.disconnect();}
  byte[] data=Base64.decode(obj.getString("content"),Base64.DEFAULT);if(data.length>MAX||!gitHash(data).equals(obj.getString("sha")))throw new IOException("content hash mismatch");int v=version(data);syncMedia();
  runOnUiThread(()->{busy=false;if(v<=installed){web.reload();toast("공통 리소스 동기화 완료 · 최신 콘텐츠입니다.");return;}new AlertDialog.Builder(this).setTitle("새 콘텐츠 "+v).setMessage("게임 저장은 유지됩니다. 공통 리소스를 동기화했습니다. 업데이트할까요?").setNegativeButton("취소",null).setPositiveButton("적용",(dialog,which)->apply(data)).setNegativeButton("취소",(dialog,which)->web.reload()).show();});
 }catch(Exception e){runOnUiThread(()->{busy=false;toast("업데이트 확인 실패: "+e.getMessage());});}}).start();}
 private void apply(byte[] data){try{byte[] old;try{old=current.readFully();}catch(Exception e){old=read(getAssets().open("index.html"),MAX);}version(old);write(previous,old);write(current,data);web.reload();toast("콘텐츠 업데이트 완료");}catch(Exception e){toast("적용 실패: 기존 콘텐츠 유지");}}
 private void rollbackContent(){new AlertDialog.Builder(this).setTitle("이전 콘텐츠 복구").setMessage("콘텐츠만 되돌립니다. 저장 데이터는 그대로이며 이전 버전과 호환되지 않을 수 있습니다.").setNegativeButton("취소",null).setPositiveButton("복구",(d,w)->{try{if(previous.getBaseFile().exists()){byte[] old=previous.readFully();version(old);write(current,old);previous.delete();}else current.delete();web.reload();toast("이전 콘텐츠 복구 완료");}catch(Exception e){toast("복구 실패");}}).show();}
 @Override public void onBackPressed(){if(busy){toast("업데이트 확인 중");return;}new AlertDialog.Builder(this).setTitle("게임 종료 또는 복구").setItems(new String[]{"게임으로 돌아가기","이전 콘텐츠 복구","종료"},(d,w)->{if(w==1)rollbackContent();else if(w==2)finish();}).show();}
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==1&&picker!=null){picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));picker=null;}if(req==2&&result==RESULT_OK&&data!=null&&pendingBackup!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(pendingBackup.getBytes(StandardCharsets.UTF_8));toast("백업 저장 완료");}catch(Exception e){toast("백업 실패");}pendingBackup=null;}}
}
