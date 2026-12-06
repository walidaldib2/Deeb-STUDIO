package com.deepstudio.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebChromeClient;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.util.Base64;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.os.Build;
import android.net.Uri;
import java.io.OutputStream;

public class MainActivity extends Activity {
  private WebView web;
  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.setWebViewClient(new WebViewClient());
    web.setWebChromeClient(new WebChromeClient());
    web.addJavascriptInterface(new Bridge(), "AndroidBridge");
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
  }
  private String saveToMediaStore(String data, String name, String mime, String folder) {
    try {
      byte[] bytes = Base64.decode(data, Base64.DEFAULT);
      ContentValues values = new ContentValues();
      values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
      values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
      if (Build.VERSION.SDK_INT >= 29) {
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, folder);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
      }
      Uri collection;
      if ("application/pdf".equals(mime) && Build.VERSION.SDK_INT >= 29) {
        collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
      } else if ("application/pdf".equals(mime)) {
        collection = MediaStore.Files.getContentUri("external");
      } else {
        collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
      }
      Uri uri = getContentResolver().insert(collection, values);
      if (uri == null) return "تعذر إنشاء ملف في مساحة التخزين.";
      OutputStream out = getContentResolver().openOutputStream(uri);
      if (out == null) return "تعذر فتح ملف الحفظ.";
      try { out.write(bytes); out.flush(); } finally { out.close(); }
      if (Build.VERSION.SDK_INT >= 29) {
        ContentValues done = new ContentValues();
        done.put(MediaStore.MediaColumns.IS_PENDING, 0);
        getContentResolver().update(uri, done, null, null);
      }
      return "تم الحفظ بنجاح: " + folder + "/" + name;
    } catch (Exception e) {
      return "تعذر الحفظ: " + e.getMessage();
    }
  }
  public class Bridge {
    @JavascriptInterface public String savePng(String data, String name) {
      String raw = data.substring(data.indexOf(",") + 1);
      return saveToMediaStore(raw, name, "image/png", "Pictures/DEEP-STUDIO");
    }
    @JavascriptInterface public String savePdf(String data, String name) {
      return saveToMediaStore(data, name, "application/pdf", "Download/DEEP-STUDIO");
    }
  }
  @Override public void onBackPressed() { if(web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
