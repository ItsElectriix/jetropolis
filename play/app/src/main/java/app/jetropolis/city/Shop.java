package app.jetropolis.city;

import android.app.Activity;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;

/**
 * Coin packs through Google Play. The game adds the coins and saves first, and only then is the
 * purchase marked as used. If anything goes wrong in between, it is delivered again next time.
 */
class Shop {
  /** These ids must match the one-time products made in Google Play Console. */
  private static final String[] IDS = {"coins_1000", "coins_2500", "coins_7000", "coins_16000"};
  private final Activity act;
  private final WebView web;
  private final BillingClient play;
  private final Map<String, ProductDetails> packs = new ConcurrentHashMap<>();
  private volatile boolean loaded;
  private boolean connecting;

  Shop(Activity act, WebView web) {
    this.act = act;
    this.web = web;
    play = BillingClient.newBuilder(act)
        .setListener((r, list) -> { if (good(r) && list != null) for (Purchase p : list) deliver(p); else if (r.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) deliver(); })
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build();
  }

  private static boolean good(BillingResult r) { return r.getResponseCode() == BillingClient.BillingResponseCode.OK; }

  private void connect() {
    if (connecting || play.isReady()) return;
    connecting = true;
    play.startConnection(new BillingClientStateListener() {
      @Override public void onBillingSetupFinished(BillingResult r) {
        connecting = false;
        if (good(r)) act.runOnUiThread(() -> { loadPrices(); deliver(); });
      }
      @Override public void onBillingServiceDisconnected() { connecting = false; }
    });
  }

  private void loadPrices() {
    List<QueryProductDetailsParams.Product> want = new ArrayList<>();
    for (String id : IDS)
      want.add(QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(BillingClient.ProductType.INAPP).build());
    play.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(want).build(), (r, found) -> {
      if (!good(r)) return;
      for (ProductDetails d : found.getProductDetailsList()) if (d.getOneTimePurchaseOfferDetails() != null) packs.put(d.getProductId(), d);
      act.runOnUiThread(() -> { if (!act.isDestroyed()) web.evaluateJavascript("window.jetroPrices&&jetroPrices()", null); });
    });
  }

  /** Hands over anything bought but not yet delivered, such as a payment that was approved later. */
  void deliver() {
    if (!loaded) return;
    if (!play.isReady()) { connect(); return; }
    if (packs.isEmpty()) loadPrices();
    play.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        (r, list) -> { if (good(r)) for (Purchase p : list) deliver(p); });
  }

  private void deliver(Purchase p) {
    if (!loaded || p.getPurchaseState() != Purchase.PurchaseState.PURCHASED || p.getProducts().isEmpty()) return;
    String js = "window.jetroCoins?jetroCoins(" + JSONObject.quote(p.getProducts().get(0)) + "," + JSONObject.quote(p.getPurchaseToken()) + "):false";
    act.runOnUiThread(() -> {
      if (act.isDestroyed()) return;
      web.evaluateJavascript(js, ok -> {
        if ("true".equals(ok)) play.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build(), (r, token) -> { });
      });
    });
  }

  void close() { play.endConnection(); }

  /** The game has loaded and can take coins. */
  @JavascriptInterface public void ready() { loaded = true; act.runOnUiThread(this::deliver); }

  @JavascriptInterface public String prices() {
    JSONObject o = new JSONObject();
    try { for (ProductDetails d : packs.values()) o.put(d.getProductId(), d.getOneTimePurchaseOfferDetails().getFormattedPrice()); }
    catch (Exception e) { return "{}"; }
    return o.toString();
  }

  @JavascriptInterface public void buy(String id) {
    ProductDetails d = packs.get(id);
    if (d == null) return;
    act.runOnUiThread(() -> play.launchBillingFlow(act, BillingFlowParams.newBuilder().setProductDetailsParamsList(Collections.singletonList(
        BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build())).build()));
  }
}
