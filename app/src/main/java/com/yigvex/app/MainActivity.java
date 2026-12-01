package com.yigvex.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

/** Loads only the HTTPS production origin inside the app. No privileged JS bridge. */
public final class MainActivity extends Activity {
    private static final String HOME = "https://yigvex.vercel.app/";
    private static final String HOST = "yigvex.vercel.app";
    private static final int PICK_IMAGE = 61;
    private WebView web;
    private ProgressBar loading;
    private LinearLayout errorView;
    private String retryUrl = HOME;
    private boolean loadFailed = false;
    private boolean backInProgress = false;
    private ValueCallback<Uri[]> pendingFile;

    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private static boolean trusted(Uri u) {
        return u != null && "https".equalsIgnoreCase(u.getScheme())
            && HOST.equalsIgnoreCase(u.getHost()) && u.getUserInfo() == null
            && (u.getPort() == -1 || u.getPort() == 443);
    }
    private static boolean trusted(String u) { return u != null && trusted(Uri.parse(u)); }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(Color.rgb(8,9,11));
        getWindow().setNavigationBarColor(Color.rgb(8,9,11));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(8,9,11));
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        } else root.setFitsSystemWindows(true);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(8,9,11));
        root.addView(web, new FrameLayout.LayoutParams(-1,-1));
        loading = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        loading.setMax(100);
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(-1,dp(3),Gravity.TOP);
        root.addView(loading,progressParams);
        errorView = new LinearLayout(this);
        errorView.setOrientation(LinearLayout.VERTICAL);
        errorView.setGravity(Gravity.CENTER);
        errorView.setPadding(dp(28),dp(24),dp(28),dp(24));
        errorView.setBackgroundColor(Color.rgb(8,9,11));
        TextView heading = new TextView(this);
        heading.setText("Bağlantı kurulamadı"); heading.setTextSize(23); heading.setTextColor(Color.WHITE);
        heading.setGravity(Gravity.CENTER);
        errorView.addView(heading,new LinearLayout.LayoutParams(-1,-2));
        TextView detail = new TextView(this);
        detail.setText("İnternet bağlantını kontrol et veya Yigvex'in yeniden açılmasını dene.");
        detail.setTextSize(15); detail.setTextColor(Color.LTGRAY); detail.setGravity(Gravity.CENTER);
        detail.setPadding(0,dp(12),0,dp(20));
        errorView.addView(detail,new LinearLayout.LayoutParams(-1,-2));
        Button retry = new Button(this); retry.setText("Tekrar dene");
        retry.setOnClickListener(v -> { errorView.setVisibility(View.GONE); web.loadUrl(trusted(retryUrl)?retryUrl:HOME); });
        errorView.addView(retry,new LinearLayout.LayoutParams(-2,-2));
        errorView.setVisibility(View.GONE);
        root.addView(errorView,new FrameLayout.LayoutParams(-1,-1));
        setContentView(root);
        root.requestApplyInsets();
        configureWeb();
        if (saved == null || web.restoreState(saved) == null) web.loadUrl(HOME);
    }

    @SuppressWarnings("deprecation") private void configureWeb() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= 26) s.setSafeBrowsingEnabled(true);
        WebView.setWebContentsDebuggingEnabled(false);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri uri=req.getUrl();
                if (!req.isForMainFrame()) return false;
                if (trusted(uri)) return false;
                if (req.hasGesture()) openExternal(uri);
                return true;
            }
            @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap favicon) {
                if (!trusted(url)) { v.stopLoading(); fail(HOME); return; }
                retryUrl=url; loadFailed=false; errorView.setVisibility(View.GONE); loading.setProgress(0); loading.setVisibility(View.VISIBLE);
            }
            @Override public void onPageFinished(WebView v,String url) {
                loading.setVisibility(View.GONE);
                if (!loadFailed && trusted(url)) errorView.setVisibility(View.GONE);
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest request,WebResourceError error) {
                if (request.isForMainFrame()) fail(request.getUrl().toString());
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest request,WebResourceResponse response) {
                if (request.isForMainFrame() && response.getStatusCode()>=400) fail(request.getUrl().toString());
            }
            @Override public void onReceivedSslError(WebView v,android.webkit.SslErrorHandler handler,android.net.http.SslError error) {
                handler.cancel(); // Never bypass certificate validation.
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view,int n) { if (!loadFailed) loading.setProgress(n); }
            @Override public void onPermissionRequest(PermissionRequest req) { req.deny(); }
            @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> cb,FileChooserParams params) {
                if (pendingFile!=null) { pendingFile.onReceiveValue(null); pendingFile=null; }
                if (!trusted(view.getUrl())) { cb.onReceiveValue(null); return true; }
                // Only images selected through the OS document picker; no broad storage/camera access.
                String[] types=params.getAcceptTypes();
                boolean imageAllowed=false;
                for(String type:types) if(type!=null && type.toLowerCase(java.util.Locale.ROOT).contains("image/")) imageAllowed=true;
                if (!imageAllowed) { cb.onReceiveValue(null); Toast.makeText(MainActivity.this,"Bu dosya türü için web tarayıcısını kullan.",Toast.LENGTH_SHORT).show(); return true; }
                pendingFile=cb;
                Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE); pick.setType("image/*");
                pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
                pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try { startActivityForResult(pick,PICK_IMAGE); } catch(ActivityNotFoundException ex) { pendingFile.onReceiveValue(null); pendingFile=null; }
                return true;
            }
        });
        web.setDownloadListener((url,userAgent,disposition,mime,length)->{
            if (url!=null && url.startsWith("https://")) openExternal(Uri.parse(url));
            else Toast.makeText(this,"Bu indirme için Yigvex'i tarayıcıda aç.",Toast.LENGTH_LONG).show();
        });
    }

    private void openExternal(Uri u) {
        String scheme=u.getScheme();
        if (u.getHost()==null || !("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme))) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW,u)); }
        catch(ActivityNotFoundException ex) { Toast.makeText(this,"Bağlantı açılmadı.",Toast.LENGTH_SHORT).show(); }
    }
    private void fail(String url) {
        if (trusted(url)) retryUrl=url;
        loadFailed=true; loading.setVisibility(View.GONE); errorView.setVisibility(View.VISIBLE);
    }

    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if (code!=PICK_IMAGE || pendingFile==null) return;
        ValueCallback<Uri[]> cb=pendingFile; pendingFile=null;
        ArrayList<Uri> files=new ArrayList<>();
        if (result==RESULT_OK && data!=null && trusted(web.getUrl())) {
            ClipData clip=data.getClipData();
            if (clip!=null) for(int i=0;i<Math.min(clip.getItemCount(),4);i++) addImage(files,clip.getItemAt(i).getUri());
            else addImage(files,data.getData());
        }
        cb.onReceiveValue(files.isEmpty()?null:files.toArray(new Uri[0]));
    }
    private void addImage(ArrayList<Uri> files,Uri uri) {
        if (uri==null || !"content".equals(uri.getScheme())) return;
        try { String mime=getContentResolver().getType(uri); if(mime!=null && mime.startsWith("image/")) files.add(uri); }
        catch (Exception ignored) { }
    }
    @Override public void onBackPressed() {
        if (backInProgress) return;
        if (loadFailed || !trusted(web.getUrl())) { nativeBack(); return; }
        // Cooperate with existing single-page navigation. No native methods exposed to the page.
        backInProgress=true;
        web.evaluateJavascript("(function(){try{const modals=Array.from(document.querySelectorAll('.modal-backdrop')).filter(m=>getComputedStyle(m).display!=='none');if(modals.length&&typeof closeModal==='function'){closeModal(modals[modals.length-1].id);return true;}if(typeof hasSession==='function'&&hasSession()&&typeof switchView==='function'){if(activeView==='post'&&typeof backFromPostDetail==='function'){backFromPostDetail();return true;}if(activeView!=='home'){switchView('home');return true;}}}catch(e){}return false;})()", value->{
            backInProgress=false;
            if (!"true".equals(value)) nativeBack();
        });
    }
    private void nativeBack() {
        if (web.canGoBack()) web.goBack();
        else new AlertDialog.Builder(this).setTitle("Yigvex").setMessage("Uygulamayı kapatmak istiyor musun?").setNegativeButton("Vazgeç",null).setPositiveButton("Kapat",(d,w)->finish()).show();
    }
    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }
    @Override protected void onPause() { CookieManager.getInstance().flush(); web.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); if(web!=null)web.onResume(); }
    @Override protected void onDestroy() {
        if(pendingFile!=null){pendingFile.onReceiveValue(null);pendingFile=null;}
        if(web!=null){web.stopLoading();if(web.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)web.getParent()).removeView(web);web.destroy();}
        super.onDestroy();
    }
}
