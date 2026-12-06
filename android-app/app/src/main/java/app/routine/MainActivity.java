package app.routine;

import android.app.Activity;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
  private WebView web;

  @Override protected void onCreate(Bundle saved) {
    super.onCreate(saved);
    Alarms.channel(this);
    getWindow().setStatusBarColor(0xFF0B5D47);
    web = new WebView(this);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);   // localStorage keeps the routines on the phone
    s.setAllowFileAccess(true);
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
        Uri u = req.getUrl();
        if ("file".equals(u.getScheme())) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
        return true;   // links open in YouTube, the app, or the phone's browser
      }
    });
    s.setSupportMultipleWindows(false);
    web.addJavascriptInterface(new Bridge(), "Android");
    setContentView(web);
    if (saved != null) web.restoreState(saved); else web.loadUrl("file:///android_asset/index.html");
  }

  @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }

  @Override public void onBackPressed() {
    web.evaluateJavascript("(function(){var s=document.getElementById('sheet');if(s&&s.classList.contains('on')){s.classList.remove('on');return 1}return 0})()",
      v -> { if (!"1".equals(v)) MainActivity.super.onBackPressed(); });
  }

  class Bridge {
    @JavascriptInterface public void setAlarms(String json) {
      Alarms.save(MainActivity.this, json);
      if (json.length() > 2 && Build.VERSION.SDK_INT >= 33
          && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
        runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1));
    }

    @JavascriptInterface public void share(String text) {
      Intent i = new Intent(Intent.ACTION_SEND);
      i.setType("text/plain");
      i.putExtra(Intent.EXTRA_SUBJECT, "루틴과 목표 백업");
      i.putExtra(Intent.EXTRA_TEXT, text);
      runOnUiThread(() -> startActivity(Intent.createChooser(i, "백업 보내기")));
    }
  }
}
