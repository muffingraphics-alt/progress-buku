package id.muffingraphics.muffinflow;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;

public final class MainActivity extends Activity {
  static final String URL="https://script.google.com/macros/s/AKfycbx-ucRHd_Rm8jzo0e9ZvVYCQ7lPzDAqQ9FFRJJqsYUIciNtPoVFkBoq1JiRHy7zb1832Q/exec?action=muffinflow";
  WebView web; ValueCallback<Uri[]> upload;
  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    web=new WebView(this); setContentView(web);
    WebSettings s=web.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
    s.setAllowFileAccess(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    CookieManager.getInstance().setAcceptCookie(true);
    CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
    web.setWebChromeClient(new WebChromeClient(){
      @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb, FileChooserParams p){
        if(upload!=null)upload.onReceiveValue(null);
        upload=cb;
        try{startActivityForResult(p.createIntent(),101);return true;}
        catch(Exception e){upload=null;return false;}
      }
    });
    web.setWebViewClient(new WebViewClient(){
      @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
        Uri u=r.getUrl();
        if("https".equals(u.getScheme())&&trusted(u.getHost()))return false;
        try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception ignored){}
        return true;
      }
      @Override public void onPageFinished(WebView v,String url){CookieManager.getInstance().flush();}
    });
    web.setDownloadListener((url,ua,disp,mime,size)->{
      Uri u=Uri.parse(url);
      if(!"https".equals(u.getScheme())||!trusted(u.getHost()))return;
      try{
        DownloadManager.Request req=new DownloadManager.Request(u);
        req.addRequestHeader("Cookie",CookieManager.getInstance().getCookie(url));
        req.addRequestHeader("User-Agent",ua);
        req.setDestinationInExternalFilesDir(MainActivity.this,Environment.DIRECTORY_DOWNLOADS,"muffinflow-export");
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
      }catch(Exception e){Toast.makeText(this,"Unduhan tidak berhasil",Toast.LENGTH_SHORT).show();}
    });
    if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},100);
    initFcm();
    web.loadUrl(launch(getIntent()));
  }
  private boolean trusted(String host){
    return host!=null&&(host.equals("script.google.com")||host.equals("script.googleusercontent.com")||
      host.endsWith(".googleusercontent.com")||host.equals("accounts.google.com"));
  }
  private String launch(Intent intent){
    Uri.Builder b=Uri.parse(URL).buildUpon();
    if(intent!=null){
      String go=intent.getStringExtra("go");
      if("chat".equals(go)||"inbox".equals(go)||"books".equals(go)){
        b.appendQueryParameter("go",go);
        for(String key:new String[]{"peer","code","period"}){
          String v=intent.getStringExtra(key);
          if(v!=null&&v.length()<101&&v.matches("[A-Za-z0-9_ ,.-]+"))b.appendQueryParameter(key,v);
        }
      }
      String n=intent.getStringExtra("n");
      if(n!=null&&n.matches("(?i)[a-f0-9]{10}"))b.appendQueryParameter("n",n);
    }
    return b.build().toString();
  }
  @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(web!=null)web.loadUrl(launch(intent));}
  @Override protected void onActivityResult(int request,int result,Intent data){
    super.onActivityResult(request,result,data);
    if(request==101&&upload!=null){upload.onReceiveValue(result==RESULT_OK?WebChromeClient.FileChooserParams.parseResult(result,data):null);upload=null;}
  }
  @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
  private void initFcm(){
    if(BuildConfig.FIREBASE_APP_ID.isEmpty()||BuildConfig.FIREBASE_API_KEY.isEmpty()||
        BuildConfig.FIREBASE_PROJECT_ID.isEmpty()||BuildConfig.FIREBASE_SENDER_ID.isEmpty())return;
    try{
      FirebaseOptions options=new FirebaseOptions.Builder().setApplicationId(BuildConfig.FIREBASE_APP_ID)
        .setApiKey(BuildConfig.FIREBASE_API_KEY).setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
        .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID).build();
      if(FirebaseApp.getApps(this).isEmpty())FirebaseApp.initializeApp(this,options);
      FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token->
        getSharedPreferences("fcm",MODE_PRIVATE).edit().putString("pending_token",token).apply()
      );
    }catch(Exception ignored){}
  }
}
