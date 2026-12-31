package app.jetropolis.city;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;

/** The Google Play version: shows the game that came with the app. Updates arrive through Google Play. */
public class Main extends Activity {
  private WebView web;
  private Frame frame;
  private Shop shop;
  private SharedPreferences save;

  @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    save = getSharedPreferences("save", MODE_PRIVATE);
    web = new WebView(this);
    web.setBackgroundColor(0);
    web.setAlpha(0f); // stays hidden until the game has drawn itself
    web.setVerticalScrollBarEnabled(false);
    web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.getSettings().setAllowFileAccess(false);
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; } // the game never leaves its own page
      @Override public void onPageFinished(WebView v, String url) { v.setAlpha(1f); }
    });
    shop = new Shop(this, web);
    web.addJavascriptInterface(new Droid(), "Droid");
    web.addJavascriptInterface(shop, "JetroBilling");
    frame = new Frame();
    frame.addView(web);
    setContentView(frame);
    if (Build.VERSION.SDK_INT >= 33)
      getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
    web.loadUrl("file:///android_asset/index.html");
  }

  @Override protected void onPause() { super.onPause(); web.onPause(); }
  @Override protected void onResume() { super.onResume(); web.onResume(); shop.deliver(); }
  @Override protected void onDestroy() { shop.close(); super.onDestroy(); frame.removeView(web); web.destroy(); }

  /** Back closes a panel, or pauses a level, or leaves the app from the city. */
  private void back() {
    web.evaluateJavascript("window.appBack?appBack():0", v -> { if (!"1".equals(v)) finish(); });
  }
  @SuppressLint("GestureBackNavigation") // Android 12 and older only; newer phones use the callback above
  @SuppressWarnings("deprecation")
  @Override public void onBackPressed() { back(); }

  /** Keeps the game clear of the phone's own bars, and paints behind them in the game's colours. */
  private class Frame extends FrameLayout {
    private final Paint paint = new Paint();
    int top = 0xff17143f, bottom = 0xff17143f;
    Frame() { super(Main.this); setWillNotDraw(false); }
    @SuppressWarnings("deprecation")
    @Override public WindowInsets onApplyWindowInsets(WindowInsets i) {
      setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(), i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
      return i.consumeSystemWindowInsets();
    }
    @Override protected void onDraw(Canvas c) {
      paint.setColor(top);
      c.drawRect(0, 0, getWidth(), getHeight() / 2f, paint);
      paint.setColor(bottom);
      c.drawRect(0, getHeight() / 2f, getWidth(), getHeight(), paint);
    }
  }

  /** What the game page can ask the app to do. Calls arrive on a background thread. */
  private class Droid {
    @SuppressWarnings("deprecation")
    @JavascriptInterface public void bar(int top, int bottom, boolean light) {
      runOnUiThread(() -> {
        frame.top = top;
        frame.bottom = bottom;
        frame.invalidate();
        web.setAlpha(1f);
        if (Build.VERSION.SDK_INT < 35) { getWindow().setStatusBarColor(top); getWindow().setNavigationBarColor(bottom); }
        getWindow().getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0); // dark icons on a light top bar
      });
    }
    /** A second copy of the save, which Android backs up with the player's Google account. */
    @JavascriptInterface public void keep(String json) { save.edit().putString("game", json).apply(); }
    @JavascriptInterface public String kept() { return save.getString("game", ""); }
  }
}
