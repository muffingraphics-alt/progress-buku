package id.muffingraphics.muffinflow;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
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
  private static final String URL =
      "https://script.google.com/macros/s/AKfycbx-ucRHd_Rm8jzo0e9ZvVYCQ7lPzDAqQ9FFRJJqsYUIciNtPoVFkBoq1JiRHy7zb1832Q/exec?action=muffinflow";
  private final int BACKGROUND = Color.rgb(255,249,252);
  private final int INK = Color.rgb(63,38,58);
  private WebView web;
  private View splash;
  private ValueCallback<Uri[]> upload;

  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    configureSystemBars();
    FrameLayout root = new FrameLayout(this);
    root.setBackgroundColor(BACKGROUND);
    setContentView(root);
    applySafeArea(root);

    web = new WebView(this);
    web.setBackgroundColor(BACKGROUND);
    web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    root.addView(web,new FrameLayout.LayoutParams(-1,-1));
    configureWebView();

    splash = buildSplash();
    root.addView(splash,new FrameLayout.LayoutParams(-1,-1));
    if (Build.VERSION.SDK_INT >= 33 &&
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},100);
    }
    initFcm();
    web.loadUrl(launch(getIntent()));
  }

  @SuppressWarnings("deprecation")
  private void configureSystemBars() {
    Window window = getWindow();
    window.setStatusBarColor(Color.TRANSPARENT);
    window.setNavigationBarColor(Color.TRANSPARENT);
    if (Build.VERSION.SDK_INT >= 29) {
      window.setNavigationBarContrastEnforced(false);
      window.setStatusBarContrastEnforced(false);
    }
    // Layout behind bars; padding is provided exclusively by applySafeArea().
    int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
        View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
        View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
    window.getDecorView().setSystemUiVisibility(flags);
    window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  }

  @SuppressWarnings("deprecation")
  private void applySafeArea(FrameLayout root) {
    root.setOnApplyWindowInsetsListener((view,insets) -> {
      int left, top, right, bottom;
      if (Build.VERSION.SDK_INT >= 30) {
        android.graphics.Insets safe = insets.getInsets(
            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        left=safe.left; top=safe.top; right=safe.right; bottom=safe.bottom;
      } else {
        left=insets.getSystemWindowInsetLeft();
        top=insets.getSystemWindowInsetTop();
        right=insets.getSystemWindowInsetRight();
        bottom=insets.getSystemWindowInsetBottom();
      }
      view.setPadding(left,top,right,bottom);
      return insets;
    });
    root.requestApplyInsets();
  }

  private View buildSplash() {
    LinearLayout pane = new LinearLayout(this);
    pane.setOrientation(LinearLayout.VERTICAL);
    pane.setGravity(Gravity.CENTER);
    pane.setBackgroundColor(BACKGROUND);
    int logoSize = dp(88);
    ImageView logo = new ImageView(this);
    logo.setImageResource(R.drawable.muffin_logo);
    LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(logoSize,logoSize);
    logoParams.bottomMargin=dp(18);
    pane.addView(logo,logoParams);
    TextView title = new TextView(this);
    title.setText("MuffinFlow");
    title.setTextSize(26);
    title.setTextColor(INK);
    title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
    pane.addView(title);
    TextView subtitle = new TextView(this);
    subtitle.setText("Redaksi & Promosi");
    subtitle.setTextSize(13);
    subtitle.setTextColor(Color.rgb(139,92,123));
    LinearLayout.LayoutParams sub=new LinearLayout.LayoutParams(-2,-2);
    sub.topMargin=dp(5);sub.bottomMargin=dp(24);
    pane.addView(subtitle,sub);
    ProgressBar progress = new ProgressBar(this);
    pane.addView(progress,new LinearLayout.LayoutParams(dp(32),dp(32)));
    return pane;
  }
  private int dp(float value) { return Math.round(getResources().getDisplayMetrics().density * value); }

  private void configureWebView() {
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setUseWideViewPort(true);
    s.setLoadWithOverviewMode(false);
    s.setTextZoom(100);
    s.setAllowFileAccess(false);
    s.setAllowContentAccess(true);
    s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    CookieManager.getInstance().setAcceptCookie(true);
    CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
    web.setWebChromeClient(new WebChromeClient(){
      @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
        if(upload!=null)upload.onReceiveValue(null);
        upload=cb;
        try { startActivityForResult(p.createIntent(),101); return true; }
        catch (Exception e) { upload=null; return false; }
      }
    });
    web.setWebViewClient(new WebViewClient(){
      @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
        Uri u=r.getUrl();
        if ("https".equals(u.getScheme()) && trusted(u.getHost())) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW,u)); } catch (Exception ignored) {}
        return true;
      }
      @Override public void onPageFinished(WebView v,String url){
        CookieManager.getInstance().flush();
        if(splash!=null) { splash.setVisibility(View.GONE); }
      }
    });
    web.setDownloadListener((url,ua,disp,mime,size)->{
      Uri u=Uri.parse(url);
      if(!"https".equals(u.getScheme()) || !trusted(u.getHost()))return;
      try {
        DownloadManager.Request req=new DownloadManager.Request(u);
        String cookies=CookieManager.getInstance().getCookie(url);
        if(cookies!=null)req.addRequestHeader("Cookie",cookies);
        if(ua!=null)req.addRequestHeader("User-Agent",ua);
        req.setDestinationInExternalFilesDir(MainActivity.this,
            Environment.DIRECTORY_DOWNLOADS,"muffinflow-export");
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
      } catch(Exception e) { Toast.makeText(this,"Unduhan gagal",Toast.LENGTH_SHORT).show(); }
    });
  }

  private boolean trusted(String host) {
    return host!=null && (host.equals("script.google.com") ||
      host.equals("script.googleusercontent.com") ||
      host.endsWith(".googleusercontent.com") || host.equals("accounts.google.com"));
  }
  private String launch(Intent intent) {
    Uri.Builder b=Uri.parse(URL).buildUpon();
    if(intent!=null){
      String go=intent.getStringExtra("go");
      if("chat".equals(go)||"inbox".equals(go)||"books".equals(go)){
        b.appendQueryParameter("go",go);
        for(String key:new String[]{"peer","code","period"}){
          String v=intent.getStringExtra(key);
          if(v!=null&&v.length()<101&&v.matches("[A-Za-z0-9_ ,.-]+"))
            b.appendQueryParameter(key,v);
        }
      }
      String n=intent.getStringExtra("n");
      if(n!=null&&n.matches("(?i)[a-f0-9]{10}"))b.appendQueryParameter("n",n);
    }
    return b.build().toString();
  }
  @Override protected void onNewIntent(Intent intent){
    super.onNewIntent(intent);setIntent(intent);
    if(web!=null)web.loadUrl(launch(intent));
  }
  @Override protected void onActivityResult(int request,int result,Intent data){
    super.onActivityResult(request,result,data);
    if(request==101&&upload!=null){
      upload.onReceiveValue(result==RESULT_OK?
          WebChromeClient.FileChooserParams.parseResult(result,data):null);
      upload=null;
    }
  }
  @Override public void onBackPressed(){
    if(web!=null&&web.canGoBack())web.goBack();
    else super.onBackPressed();
  }
  private void initFcm(){
    if(BuildConfig.FIREBASE_APP_ID.isEmpty()||BuildConfig.FIREBASE_API_KEY.isEmpty()||
       BuildConfig.FIREBASE_PROJECT_ID.isEmpty()||BuildConfig.FIREBASE_SENDER_ID.isEmpty())return;
    try {
      FirebaseOptions options=new FirebaseOptions.Builder().setApplicationId(BuildConfig.FIREBASE_APP_ID)
        .setApiKey(BuildConfig.FIREBASE_API_KEY).setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
        .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID).build();
      if(FirebaseApp.getApps(this).isEmpty())FirebaseApp.initializeApp(this,options);
      FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token->
        getSharedPreferences("fcm",MODE_PRIVATE).edit()
          .putString("pending_token",token).apply());
    } catch(Exception ignored){}
  }
}
