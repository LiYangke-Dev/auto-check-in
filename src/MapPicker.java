package com.autocheck.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Full-screen map picker for the built-in mock location target. The map itself is a local
// Leaflet page in assets/map.html; only AMap (高德) tiles and on-demand Photon searches use the
// network. This Activity never injects a mock location: "保存" only writes the target through
// MockLocation.saveTarget, and Flow/MockLocation do the actual work later.
//
// Coordinates: AMap tiles are GCJ-02 while AutoCheckIn stores, shows and injects WGS-84. The
// Leaflet page works entirely in GCJ-02; this Activity converts at the WebView boundary with
// MapGeo (WGS-84 -> GCJ-02 before init/setPoint/centerTo, GCJ-02 -> WGS-84 on a map pick).
// Everything kept in Java (pickLat/pickLng, UI label, MockLocation, search, locate, manual
// input) is WGS-84.
//
// No R or Main references: everything is built in code with android.R themes and the same
// palette as Main (bg/card/ink/muted/blue/pale), read from the "theme" preference.
public class MapPicker extends Activity {
 private static final String MAP_URL = "file:///android_asset/map.html";
 private static final String SEARCH_ENDPOINT = "https://photon.komoot.io/api/?q=";
 private static final String SEARCH_FAILED = "搜索失败，请检查网络或直接在地图上选点/手动输入";
 private static final String SEARCH_CREDIT = "搜索数据 © OpenStreetMap contributors (Photon)";
 private static final String USER_AGENT = "AutoCheckIn/"+AppVersion.NAME+" (Android; com.autocheck.app)";
 private static final String WEBVIEW_UA_SUFFIX = " AutoCheckIn/"+AppVersion.NAME;
 private static final int REQ_LOCATION = 312;
 private static final long LOCATION_TIMEOUT_MS = 10000L;
 private static final long FRESH_LOCATION_MS = 2L * 60L * 1000L;
 private static final long SEARCH_MIN_INTERVAL_MS = 1200L;
 private static final long LOAD_TIMEOUT_MS = 10000L;
 private static final int SEARCH_LIMIT = 5;
 private static final double DEFAULT_LAT = 35.0;
 private static final double DEFAULT_LNG = 105.0;
 private static final int DEFAULT_ZOOM = 4;
 private static final int PLACE_ZOOM = 16;

 private boolean dark;
 private int bg, card, ink, muted, blue, pale, warn;
 private Handler main;
 private LocationManager locationManager;
 private ExecutorService searchPool;

 private WebView webView;
 private FrameLayout mapHost;
 private LinearLayout loadingBox;
 private ProgressBar loadingSpinner;
 private TextView loadingText;
 private TextView retryButton;
 private EditText searchInput;
 private TextView searchButton;
 private TextView coordText, statusText, helperText;
 private TextView locateButton, manualButton, saveButton;
 private boolean pageReady;
 private Runnable loadTimeout;

 private boolean hasPick;
 private double pickLat, pickLng;
 private double initialLat = DEFAULT_LAT, initialLng = DEFAULT_LNG;
 private int initialZoom = DEFAULT_ZOOM;
 private boolean pendingCenter;
 private double pendingCenterLat, pendingCenterLng;
 private int pendingCenterZoom = PLACE_ZOOM;

 private boolean searching;
 private long lastSearchAt;

 private boolean locating;
 private LocationListener locationListener;
 private Runnable locationTimeout;

 @Override protected void onCreate(Bundle savedInstanceState) {
  int theme = Timer.p(getApplicationContext()).getInt("theme", 0);
  dark = theme == 3 || theme == 2 || (theme == 0 && (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
  setTheme(dark ? R.style.AppThemeDark : R.style.AppThemeLight);
  super.onCreate(savedInstanceState);
  setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
  bg = dark ? 0xff000000 : 0xfff4eddf;
  card = dark ? 0xff141518 : 0xfffffbf1;
  ink = dark ? 0xffd4d3cf : 0xff332c24;
  muted = dark ? 0xffabaeb6 : 0xff655b4e;
  blue = dark ? 0xffdfba76 : 0xff83560f;
  pale = dark ? 0xff302713 : 0xfff7e8c8;
  warn = dark ? 0xffff9e9e : 0xffc62828;
  getWindow().setStatusBarColor(bg);
  getWindow().setNavigationBarColor(card);
  getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : 8208);
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) getWindow().getDecorView().setForceDarkAllowed(false);
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);

  main = new Handler(Looper.getMainLooper());
  locationManager = getSystemService(LocationManager.class);
  searchPool = Executors.newSingleThreadExecutor(r -> {
   Thread t = new Thread(r, "autocheck-map-search");
   t.setDaemon(true);
   return t;
  });
  loadTimeout = () -> {
   if (!pageReady && !isFinishing() && !isDestroyed()) showMapError("地图加载超时，请重试");
  };

  initState(savedInstanceState);
  buildUi();
  if (savedInstanceState != null) {
   String query = savedInstanceState.getString("query", "");
   if (searchInput != null && !query.isEmpty()) searchInput.setText(query);
  }
  loadMap();
 }

 private void initState(Bundle saved) {
  initialLat = DEFAULT_LAT;
  initialLng = DEFAULT_LNG;
  initialZoom = DEFAULT_ZOOM;
  if (saved != null && saved.containsKey("hasPick")) {
   hasPick = saved.getBoolean("hasPick", false);
   pickLat = saved.getDouble("pickLat", 0);
   pickLng = saved.getDouble("pickLng", 0);
   if (hasPick && !MockRule.valid(pickLat, pickLng)) hasPick = false;
  } else {
   double[] target = null;
   try { target = MockLocation.target(this); } catch (Exception ignored) {}
   if (target != null && target.length >= 2 && MockRule.valid(target[0], target[1])) {
    hasPick = true;
    pickLat = target[0];
    pickLng = target[1];
   }
  }
  // Only centre on a last known position when the permission is already granted; never ask
  // for location just because the page opened. "定位到我" is the explicit runtime request.
  if (!hasPick && hasLocationPermission()) {
   Location last = bestLastKnown();
   if (last != null && MockRule.valid(last.getLatitude(), last.getLongitude())) {
    initialLat = last.getLatitude();
    initialLng = last.getLongitude();
    initialZoom = PLACE_ZOOM;
   }
  }
 }

 private void buildUi() {
  LinearLayout root = stack(false);
  root.setBackgroundColor(bg);

  LinearLayout top = stack(false);
  top.setPadding(dp(12), dp(10), dp(12), dp(8));

  LinearLayout header = stack(true);
  TextView back = btn("‹", blue, pale, this::finish);
  back.setTextSize(30);
  back.setPadding(0, 0, 0, dp(3));
  back.setContentDescription("返回");
  header.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
  gap(header, 10);
  TextView title = txt("选择目标位置", 22, ink, true);
  title.setGravity(Gravity.CENTER_VERTICAL);
  header.addView(title, new LinearLayout.LayoutParams(0, dp(48), 1f));
  top.addView(header);
  gap(top, 8);

  LinearLayout searchRow = stack(true);
  searchInput = new EditText(this);
  searchInput.setSingleLine(true);
  searchInput.setInputType(InputType.TYPE_CLASS_TEXT);
  searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
  searchInput.setHint("搜索地点或地址");
  searchInput.setHintTextColor(muted);
  searchInput.setTextColor(ink);
  searchInput.setTextSize(16);
  searchInput.setBackground(shape(card, 14));
  searchInput.setPadding(dp(14), 0, dp(14), 0);
  searchInput.setMinHeight(dp(48));
  searchInput.setSelectAllOnFocus(false);
  searchInput.setOnEditorActionListener((v, actionId, event) -> {
   if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE
       || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
    requestSearch();
    return true;
   }
   return false;
  });
  searchRow.addView(searchInput, new LinearLayout.LayoutParams(0, dp(48), 1f));
  gap(searchRow, 8);
  searchButton = btn("搜索", blue, pale, this::requestSearch);
  searchButton.setMinWidth(dp(64));
  searchRow.addView(searchButton, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
  top.addView(searchRow);
  root.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

  mapHost = new FrameLayout(this);
  buildMapHost();
  root.addView(mapHost, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

  LinearLayout bottom = stack(false);
  bottom.setBackground(shape(card, 22));
  bottom.setPadding(dp(16), dp(14), dp(16), dp(14));
  LinearLayout.LayoutParams bottomParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
  bottomParams.setMargins(dp(12), dp(8), dp(12), dp(12));
  root.addView(bottom, bottomParams);

  LinearLayout headingRow = stack(true);
  headingRow.addView(txt("目标坐标 · WGS84", 13, muted, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
  statusText = txt("未选择", 13, muted, true);
  headingRow.addView(statusText, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  bottom.addView(headingRow);

  coordText = txt("", 22, ink, false);
  coordText.setTypeface(Typeface.create("sans-serif-medium", 0));
  coordText.setPadding(0, dp(6), 0, dp(2));
  bottom.addView(coordText);

  helperText = txt("纬度, 经度 · 点击地图选点", 12, muted, false);
  bottom.addView(helperText);
  gap(bottom, 10);

  LinearLayout actions = stack(true);
  locateButton = btn("定位到我", blue, pale, this::onLocateClicked);
  manualButton = btn("手动输入", blue, pale, this::showManualDialog);
  saveButton = btn("保存", dark ? bg : 0xffffffff, blue, this::saveAndFinish);
  // Height follows the 48dp minimum but may grow when a large system font wraps a label.
  actions.addView(locateButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
  gap(actions, 8);
  actions.addView(manualButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
  gap(actions, 8);
  actions.addView(saveButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
  bottom.addView(actions);

  setContentView(root);
  updateCoordinateUi();
 }

 private void buildMapHost() {
  webView = new WebView(this);
  WebSettings s = webView.getSettings();
  s.setJavaScriptEnabled(true);
  s.setDomStorageEnabled(true);
  s.setAllowFileAccess(true);
  s.setAllowContentAccess(false);
  s.setAllowFileAccessFromFileURLs(false);
  s.setAllowUniversalAccessFromFileURLs(false);
  s.setSupportZoom(false);
  s.setBuiltInZoomControls(false);
  s.setDisplayZoomControls(false);
  s.setUseWideViewPort(true);
  s.setLoadWithOverviewMode(false);
  String ua = s.getUserAgentString();
  s.setUserAgentString((ua == null || ua.isEmpty() ? "Mozilla/5.0 (Linux; Android)" : ua) + WEBVIEW_UA_SUFFIX);
  webView.setBackgroundColor(bg);
  webView.setVerticalScrollBarEnabled(false);
  webView.setHorizontalScrollBarEnabled(false);
  webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) webView.setForceDarkAllowed(false);
  webView.setWebViewClient(new MapClient());
  webView.addJavascriptInterface(new MapBridge(), "AutoCheckInBridge");
  mapHost.addView(webView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

  loadingBox = new LinearLayout(this);
  loadingBox.setOrientation(LinearLayout.VERTICAL);
  loadingBox.setGravity(Gravity.CENTER);
  loadingBox.setBackgroundColor(bg);
  loadingBox.setClickable(true);
  loadingSpinner = new ProgressBar(this);
  loadingSpinner.setIndeterminate(true);
  loadingSpinner.setIndeterminateTintList(ColorStateList.valueOf(blue));
  loadingBox.addView(loadingSpinner, new LinearLayout.LayoutParams(dp(32), dp(32)));
  loadingText = txt("正在加载地图…", 14, muted, false);
  loadingText.setGravity(Gravity.CENTER);
  LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
  textParams.topMargin = dp(12);
  loadingBox.addView(loadingText, textParams);
  retryButton = btn("重试", blue, pale, this::retryMap);
  retryButton.setVisibility(View.GONE);
  LinearLayout.LayoutParams retryParams = new LinearLayout.LayoutParams(dp(112), dp(48));
  retryParams.topMargin = dp(14);
  loadingBox.addView(retryButton, retryParams);
  mapHost.addView(loadingBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
 }

 @Override protected void onResume() {
  super.onResume();
  if (webView != null) webView.onResume();
 }

 @Override protected void onPause() {
  if (locating) stopLocate();
  if (webView != null) webView.onPause();
  super.onPause();
 }

 @Override protected void onSaveInstanceState(Bundle outState) {
  super.onSaveInstanceState(outState);
  outState.putBoolean("hasPick", hasPick);
  outState.putDouble("pickLat", pickLat);
  outState.putDouble("pickLng", pickLng);
  if (searchInput != null) outState.putString("query", searchInput.getText().toString());
 }

 @Override protected void onDestroy() {
  stopLocate();
  if (main != null) main.removeCallbacksAndMessages(null);
  if (searchPool != null) searchPool.shutdownNow();
  if (webView != null) {
   try { webView.removeJavascriptInterface("AutoCheckInBridge"); } catch (Exception ignored) {}
   try { webView.stopLoading(); } catch (Exception ignored) {}
   try { webView.destroy(); } catch (Exception ignored) {}
   webView = null;
  }
  super.onDestroy();
 }

 @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
  super.onRequestPermissionsResult(requestCode, permissions, grantResults);
  if (requestCode != REQ_LOCATION || isFinishing() || isDestroyed()) return;
  boolean granted = false;
  if (grantResults != null) {
   for (int result : grantResults) {
    if (result == PackageManager.PERMISSION_GRANTED) { granted = true; break; }
   }
  }
  if (granted) locateMe();
  else toast("未授予位置权限，可在系统设置中开启，或直接在地图上选点");
 }

 // ---------- map page bridge ----------

 private final class MapClient extends WebViewClient {
  @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
   // Only pages under file:///android_asset/ may load; external links (OSM/Leaflet credits,
   // search result links, etc.) are blocked instead of opening a browser or in-app page.
   Uri uri = request == null ? null : request.getUrl();
   if (uri != null && "file".equals(uri.getScheme())) {
    String path = uri.getPath();
    if (path != null && path.startsWith("/android_asset/")) return false;
   }
   return true;
  }

  @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
   if (request != null && request.isForMainFrame() && !isFinishing() && !isDestroyed()) {
    if (main != null && loadTimeout != null) main.removeCallbacks(loadTimeout);
    showMapError("地图页面加载失败，请重试");
   }
  }
 }

 // Methods here run on WebView's JavaBridge thread, so every UI/state change is posted to the
 // main looper. Only these three calls are exposed to the local map page.
 public final class MapBridge {
  @JavascriptInterface public void onReady() {
   if (main != null) main.post(() -> handleReady());
  }

  @JavascriptInterface public void onPick(final String lat, final String lng) {
   if (main != null) main.post(() -> handlePick(lat, lng));
  }

  @JavascriptInterface public void onFatal(final String message) {
   if (main != null) main.post(() -> handleFatal(message));
  }
 }

 private void loadMap() {
  if (webView == null) return;
  pageReady = false;
  showMapLoading();
  if (main != null && loadTimeout != null) {
   main.removeCallbacks(loadTimeout);
   main.postDelayed(loadTimeout, LOAD_TIMEOUT_MS);
  }
  try {
   webView.loadUrl(MAP_URL + (dark ? "#dark" : "#light"));
  } catch (Exception e) {
   if (main != null && loadTimeout != null) main.removeCallbacks(loadTimeout);
   showMapError("地图页面加载失败，请重试");
  }
 }

 private void retryMap() {
  hideKeyboard();
  loadMap();
 }

 private void showMapLoading() {
  if (loadingBox == null) return;
  loadingBox.setVisibility(View.VISIBLE);
  loadingSpinner.setVisibility(View.VISIBLE);
  loadingText.setText("正在加载地图…");
  loadingText.setTextColor(muted);
  retryButton.setVisibility(View.GONE);
 }

 private void showMapError(String message) {
  pageReady = false;
  if (loadingBox == null) return;
  loadingBox.setVisibility(View.VISIBLE);
  loadingSpinner.setVisibility(View.GONE);
  loadingText.setText(message);
  loadingText.setTextColor(warn);
  retryButton.setVisibility(View.VISIBLE);
 }

 private void handleReady() {
  if (isFinishing() || isDestroyed() || webView == null) return;
  pageReady = true;
  if (main != null && loadTimeout != null) main.removeCallbacks(loadTimeout);
  if (loadingBox != null) loadingBox.setVisibility(View.GONE);
  evalJs("AutoCheckInMap.setTheme('" + (dark ? "dark" : "light") + "')");
  // The page (Leaflet + AMap tiles) is GCJ-02, so every WGS-84 position is converted here.
  if (hasPick) evalJs("AutoCheckInMap.init(true," + jsPair(pickLat, pickLng) + "," + PLACE_ZOOM + ")");
  else evalJs("AutoCheckInMap.init(false," + jsPair(initialLat, initialLng) + "," + initialZoom + ")");
  // A locate result may have arrived while the page was still loading; apply that view now
  // without touching any marker that init() just placed.
  if (pendingCenter) {
   pendingCenter = false;
   centerMap(pendingCenterLat, pendingCenterLng, pendingCenterZoom);
  }
 }

 private void handleFatal(String message) {
  if (isFinishing() || isDestroyed()) return;
  pageReady = false;
  if (main != null && loadTimeout != null) main.removeCallbacks(loadTimeout);
  String msg = message == null ? "" : message.replace('\n', ' ').replace('\r', ' ').trim();
  if (msg.isEmpty() || msg.length() > 80) msg = "地图加载失败，请重试";
  showMapError(msg);
 }

 private void handlePick(String latS, String lngS) {
  if (isFinishing() || isDestroyed()) return;
  double gcjLat, gcjLng;
  try {
   gcjLat = Double.parseDouble(latS);
   gcjLng = Double.parseDouble(lngS);
  } catch (Exception e) {
   return;
  }
  // The page reports GCJ-02 (AMap coordinates); convert to WGS-84 before validation, display
  // and storage. Rounding happens after the conversion, so the label matches what is saved.
  double[] wgs = MapGeo.gcjToWgs(gcjLat, gcjLng);
  if (wgs == null || wgs.length < 2) return;
  double lat = round6(wgs[0]);
  double lng = round6(wgs[1]);
  if (!MockRule.valid(lat, lng)) return;
  hasPick = true;
  pickLat = lat;
  pickLng = lng;
  updateCoordinateUi();
 }

 private boolean setPick(double lat, double lng, boolean center, int zoom) {
  if (!MockRule.valid(lat, lng)) return false;
  // New selections are stored with the same 6-decimal precision that the page and the
  // bottom label show, so what is saved is exactly what the user sees. lat/lng here are
  // WGS-84; jsPair() converts to GCJ-02 for the map page.
  lat = round6(lat);
  lng = round6(lng);
  if (!MockRule.valid(lat, lng)) return false;
  hasPick = true;
  pickLat = lat;
  pickLng = lng;
  updateCoordinateUi();
  if (pageReady) {
   evalJs("if(window.AutoCheckInMap){AutoCheckInMap.setPoint(" + jsPair(lat, lng) + "," + (center ? "true" : "false") + "," + zoom + ");}");
  }
  return true;
 }

 private void saveAndFinish() {
  hideKeyboard();
  if (MockLocation.manual() || Flow.busy.get()) { toast("请先关闭虚拟定位或结束任务"); return; }
  if (!hasPick) { toast("请先在地图上选择位置"); return; }
  if (!MockRule.valid(pickLat, pickLng)) { toast("坐标无效，请重新选择位置"); return; }
  try {
   MockLocation.saveTarget(this, pickLat, pickLng);
  } catch (IllegalArgumentException e) {
   toast("坐标无效，请重新选择位置");
   return;
  } catch (Exception e) {
   toast("保存失败，请重试");
   return;
  }
  toast("已保存目标位置");
  Intent out = new Intent();
  out.putExtra("lat", pickLat);
  out.putExtra("lng", pickLng);
  setResult(RESULT_OK, out);
  finish();
 }

 // ---------- search (Photon, on demand) ----------

 private void requestSearch() {
  if (searching) return;
  final String query = searchInput.getText().toString().trim();
  if (query.isEmpty()) { toast("请输入地点或地址"); return; }
  hideKeyboard();
  searching = true;
  setSearchBusy(true);
  // Photon is a public demo API: the button is disabled while a request is in flight, and
  // quick retries are spaced out. No autocomplete or background requests are made.
  long wait = Math.max(0L, SEARCH_MIN_INTERVAL_MS - (System.currentTimeMillis() - lastSearchAt));
  final Runnable task = () -> startSearch(query);
  main.postDelayed(task, wait);
 }

 private void setSearchBusy(boolean busy) {
  if (searchButton == null) return;
  searchButton.setEnabled(!busy);
  searchButton.setAlpha(busy ? 0.55f : 1f);
  searchButton.setText(busy ? "搜索中" : "搜索");
 }

 private void startSearch(final String query) {
  if (isFinishing() || isDestroyed()) return;
  lastSearchAt = System.currentTimeMillis();
  try {
   searchPool.execute(() -> {
    SearchOutcome out = fetchSearch(query);
    if (main != null) main.post(() -> finishSearch(out));
   });
  } catch (Exception e) {
   finishSearch(new SearchOutcome(null, SEARCH_FAILED));
  }
 }

 private void finishSearch(SearchOutcome out) {
  if (isFinishing() || isDestroyed()) return;
  searching = false;
  setSearchBusy(false);
  if (out == null) { toast(SEARCH_FAILED); return; }
  if (out.error != null) { toast(out.error); return; }
  if (out.items == null || out.items.isEmpty()) { toast("没有找到相关地点，请换个关键词"); return; }
  showSearchResults(out.items);
 }

 private void showSearchResults(final List<String[]> items) {
  // Each item is {latWgs84, lngWgs84, title, subtitle}. Results come from Photon/OSM, so the
  // OSM attribution is shown in the result dialog (under the title).
  BaseAdapter adapter = new BaseAdapter() {
   @Override public int getCount() { return items.size(); }
   @Override public Object getItem(int position) { return items.get(position); }
   @Override public long getItemId(int position) { return position; }
   @Override public View getView(int position, View convertView, ViewGroup parent) {
    String[] item = items.get(position);
    String name = item[2];
    String rest = item[3];
    LinearLayout row = stack(false);
    row.setPadding(dp(22), dp(10), dp(22), dp(10));
    TextView title = txt(name, 16, ink, true);
    title.setMaxLines(2);
    title.setEllipsize(TextUtils.TruncateAt.END);
    row.addView(title);
    if (rest != null && !rest.isEmpty()) {
     TextView sub = txt(rest, 13, muted, false);
     sub.setMaxLines(2);
     sub.setEllipsize(TextUtils.TruncateAt.END);
     row.addView(sub);
    }
    return row;
   }
  };
  LinearLayout heading = stack(false);
  heading.setPadding(dp(22), dp(16), dp(22), dp(4));
  heading.addView(txt("搜索结果", 20, ink, true));
  TextView credit = txt(SEARCH_CREDIT, 11, muted, false);
  credit.setPadding(0, dp(3), 0, 0);
  heading.addView(credit);
  new AlertDialog.Builder(this)
      .setCustomTitle(heading)
      .setAdapter(adapter, (d, which) -> {
       if (which < 0 || which >= items.size()) return;
       String[] item = items.get(which);
       try { setPick(Double.parseDouble(item[0]), Double.parseDouble(item[1]), true, PLACE_ZOOM); }
       catch (Exception ignored) {}
      })
      .setNegativeButton("取消", null)
      .show();
 }

 // Runs on the search worker thread. Never touches views.
 private SearchOutcome fetchSearch(String query) {
  HttpURLConnection conn = null;
  try {
   // Photon GeoJSON. Do not add a "lang" parameter (Photon answers 400 for unsupported values
   // such as zh) and do not send Accept-Language either: sending that header makes Photon
   // switch the address fields (street/district/city/...) to English. With neither, the
   // default response has Chinese names and Chinese address fields for places in China.
   URL url = new URL(SEARCH_ENDPOINT + URLEncoder.encode(query, "UTF-8") + "&limit=" + SEARCH_LIMIT);
   conn = (HttpURLConnection) url.openConnection();
   conn.setConnectTimeout(8000);
   conn.setReadTimeout(10000);
   conn.setRequestMethod("GET");
   conn.setUseCaches(false);
   conn.setRequestProperty("User-Agent", USER_AGENT);
   conn.setRequestProperty("Accept", "application/json");
   int code = conn.getResponseCode();
   if (code == 429) return new SearchOutcome(null, "搜索过于频繁，请稍后再试");
   if (code != HttpURLConnection.HTTP_OK) return new SearchOutcome(null, SEARCH_FAILED);
   StringBuilder body = new StringBuilder();
   try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
    char[] buf = new char[2048];
    int n;
    while ((n = reader.read(buf)) != -1) {
     body.append(buf, 0, n);
     if (body.length() > 512 * 1024) break;
    }
   }
   JSONObject root = new JSONObject(body.toString());
   JSONArray features = root.optJSONArray("features");
   List<String[]> items = new ArrayList<>();
   if (features != null) {
    for (int i = 0; i < features.length() && items.size() < SEARCH_LIMIT; i++) {
     JSONObject feature = features.optJSONObject(i);
     if (feature == null) continue;
     JSONObject geometry = feature.optJSONObject("geometry");
     JSONArray coordinates = geometry == null ? null : geometry.optJSONArray("coordinates");
     if (coordinates == null || coordinates.length() < 2) continue;
     // GeoJSON order is [longitude, latitude]; Photon coordinates are WGS-84, which is what
     // Java state, validation, display and MockLocation use. setPick() converts for the map.
     double lng = coordinates.optDouble(0, Double.NaN);
     double lat = coordinates.optDouble(1, Double.NaN);
     if (!MockRule.valid(lat, lng)) continue;
     JSONObject props = feature.optJSONObject("properties");
     if (props == null) props = new JSONObject();
     String[] label = placeLabel(props);
     items.add(new String[]{Double.toString(lat), Double.toString(lng), label[0], label[1]});
    }
   }
   return new SearchOutcome(items, null);
  } catch (Exception e) {
   return new SearchOutcome(null, SEARCH_FAILED);
  } finally {
   if (conn != null) {
    try { conn.disconnect(); } catch (Exception ignored) {}
   }
  }
 }

 // Builds a readable title/subtitle from Photon's OSM address fields. The title prefers the
 // POI name and falls back to street/district/city/state/country; the subtitle lists the
 // remaining non-empty fields in that order, without repeating the title or duplicates.
 private static String[] placeLabel(JSONObject props) {
  String name = property(props, "name");
  String street = property(props, "street");
  String district = property(props, "district");
  String city = property(props, "city");
  String state = property(props, "state");
  String country = property(props, "country");
  String title = name;
  if (title.isEmpty()) title = street;
  if (title.isEmpty()) title = district;
  if (title.isEmpty()) title = city;
  if (title.isEmpty()) title = state;
  if (title.isEmpty()) title = country;
  if (title.isEmpty()) title = "未命名地点";
  List<String> parts = new ArrayList<>();
  for (String part : new String[]{street, district, city, state, country}) {
   if (part.isEmpty() || part.equals(title) || parts.contains(part)) continue;
   parts.add(part);
  }
  StringBuilder subtitle = new StringBuilder();
  for (int i = 0; i < parts.size(); i++) {
   if (i > 0) subtitle.append(", ");
   subtitle.append(parts.get(i));
  }
  return new String[]{title, subtitle.toString()};
 }

 private static String property(JSONObject props, String key) {
  if (props == null || props.isNull(key)) return "";
  return cleanText(props.optString(key, ""));
 }

 private static String cleanText(String value) {
  if (value == null) return "";
  return value.replaceAll("\\s+", " ").trim();
 }

 private static final class SearchOutcome {
  final List<String[]> items;
  final String error;

  SearchOutcome(List<String[]> items, String error) {
   this.items = items;
   this.error = error;
  }
 }

 // ---------- locate me ----------

 private boolean hasLocationPermission() {
  return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
      || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
 }

 private void onLocateClicked() {
  hideKeyboard();
  if (locating) { toast("正在获取位置…"); return; }
  if (!hasLocationPermission()) {
   requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
   return;
  }
  locateMe();
 }

 private void locateMe() {
  if (isFinishing() || isDestroyed() || locating) return;
  if (!hasLocationPermission()) return;
  LocationManager lm = locationManager != null ? locationManager : getSystemService(LocationManager.class);
  if (lm == null) { toast("无法获取位置，请直接在地图上选点"); return; }
  Location last = bestLastKnown(lm);
  long now = System.currentTimeMillis();
  if (last != null && now - last.getTime() <= FRESH_LOCATION_MS) {
   applyLocated(last, true);
   return;
  }
  List<String> providers = new ArrayList<>();
  try {
   if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) providers.add(LocationManager.GPS_PROVIDER);
  } catch (Exception ignored) {}
  try {
   if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) providers.add(LocationManager.NETWORK_PROVIDER);
  } catch (Exception ignored) {}
  if (providers.isEmpty()) {
   // Location service is off: the last cached position is the only thing available, and it
   // is clearly labelled as such. Without one, explain what to do instead.
   if (last != null) applyLocated(last, false);
   else toast("无法获取位置，请开启系统定位服务，或直接在地图上选点");
   return;
  }
  locating = true;
  setLocateBusy(true);
  final LocationManager manager = lm;
  final LocationListener listener = new LocationListener() {
   @Override public void onLocationChanged(Location location) {
    if (!locating || location == null) return;
    finishLocation(location);
   }
   @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
   @Override public void onProviderEnabled(String provider) {}
   @Override public void onProviderDisabled(String provider) {}
  };
  locationListener = listener;
  boolean registered = false;
  for (String provider : providers) {
   try {
    manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper());
    registered = true;
   } catch (SecurityException ignored) {
   } catch (Exception ignored) {}
  }
  if (!registered) {
   locationListener = null;
   locating = false;
   setLocateBusy(false);
   if (last != null) applyLocated(last, false);
   else toast("无法获取位置，请直接在地图上选点");
   return;
  }
  final Runnable timeout = () -> {
   if (!locating) return;
   Location fallback = bestLastKnown(manager);
   stopLocate();
   if (fallback != null) applyLocated(fallback, false);
   else toast("未能获取当前位置，请到开阔处重试，或直接在地图上选点");
  };
  locationTimeout = timeout;
  main.postDelayed(timeout, LOCATION_TIMEOUT_MS);
 }

 private void finishLocation(Location location) {
  if (location == null) return;
  stopLocate();
  applyLocated(location, true);
 }

 // "定位到我" only moves the map view. It never replaces an existing target on its own;
 // the user still chooses the target by tapping the map, searching or entering coordinates.
 private void applyLocated(Location location, boolean fresh) {
  if (location == null) return;
  double lat = location.getLatitude(), lng = location.getLongitude();
  if (!MockRule.valid(lat, lng)) { toast("未能获取有效位置，请在地图上手动选择"); return; }
  centerMap(lat, lng, PLACE_ZOOM);
  toast(fresh ? "已定位到当前位置，请在地图上点击选择位置" : "已定位到最近已知位置，请在地图上点击选择位置");
 }

 // Moves the map view only. lat/lng are WGS-84 (converted to GCJ-02 for the page);
 // hasPick/pickLat/pickLng and any existing marker are untouched.
 private void centerMap(double lat, double lng, int zoom) {
  if (pageReady) {
   evalJs("if(window.AutoCheckInMap){AutoCheckInMap.centerTo(" + jsPair(lat, lng) + "," + zoom + ");}");
  } else {
   // Keep the latest requested view and apply it after the page reports ready.
   pendingCenter = true;
   pendingCenterLat = lat;
   pendingCenterLng = lng;
   pendingCenterZoom = zoom;
  }
 }

 private Location bestLastKnown() {
  return bestLastKnown(locationManager != null ? locationManager : getSystemService(LocationManager.class));
 }

 private Location bestLastKnown(LocationManager lm) {
  if (lm == null) return null;
  Location best = null;
  String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER};
  for (String provider : providers) {
   try {
    Location l = lm.getLastKnownLocation(provider);
    if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
   } catch (SecurityException ignored) {
   } catch (Exception ignored) {}
  }
  return best;
 }

 private void stopLocate() {
  if (locationManager != null && locationListener != null) {
   try { locationManager.removeUpdates(locationListener); } catch (Exception ignored) {}
  }
  if (main != null && locationTimeout != null) main.removeCallbacks(locationTimeout);
  locationListener = null;
  locationTimeout = null;
  locating = false;
  setLocateBusy(false);
 }

 private void setLocateBusy(boolean busy) {
  if (locateButton == null) return;
  locateButton.setEnabled(!busy);
  locateButton.setAlpha(busy ? 0.55f : 1f);
  locateButton.setText(busy ? "定位中…" : "定位到我");
 }

 // ---------- manual coordinate entry ----------

 private void showManualDialog() {
  hideKeyboard();
  LinearLayout form = stack(false);
  form.setPadding(dp(20), dp(8), dp(20), 0);

  form.addView(txt("纬度（WGS84）", 14, muted, true));
  final EditText latInput = coordinateInput("例如 31.230416", EditorInfo.IME_ACTION_NEXT);
  form.addView(latInput, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  gap(form, 6);
  form.addView(txt("经度（WGS84）", 14, muted, true));
  final EditText lngInput = coordinateInput("例如 121.473701", EditorInfo.IME_ACTION_DONE);
  form.addView(lngInput, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  gap(form, 8);

  final TextView error = txt("", 13, warn, false);
  error.setVisibility(View.GONE);
  form.addView(error);
  form.addView(txt("纬度在前、经度在后。范围：纬度 -90 ~ 90，经度 -180 ~ 180。", 12, muted, false));

  if (hasPick) {
   latInput.setText(fmt6(pickLat));
   lngInput.setText(fmt6(pickLng));
  }

  final AlertDialog dialog = new AlertDialog.Builder(this)
      .setTitle("手动输入坐标")
      .setView(form)
      .setPositiveButton("确定", null)
      .setNegativeButton("取消", null)
      .create();
  dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
   double[] point = MockRule.parse(latInput.getText().toString(), lngInput.getText().toString());
   if (point == null) {
    error.setText("坐标无效：纬度需在 -90 ~ 90、经度需在 -180 ~ 180，纬度在前、经度在后。");
    error.setVisibility(View.VISIBLE);
    return;
   }
   if (!setPick(point[0], point[1], true, PLACE_ZOOM)) {
    error.setText("坐标无效，请检查后重试。");
    error.setVisibility(View.VISIBLE);
    return;
   }
   dialog.dismiss();
   hideKeyboard();
  }));
  if (dialog.getWindow() != null) dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
  dialog.show();
  latInput.requestFocus();
 }

 private EditText coordinateInput(String hint, int imeAction) {
  EditText e = new EditText(this);
  e.setSingleLine(true);
  e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
  e.setImeOptions(imeAction);
  e.setHint(hint);
  e.setHintTextColor(muted);
  e.setTextColor(ink);
  e.setTextSize(17);
  e.setSelectAllOnFocus(true);
  return e;
 }

 // ---------- small UI helpers ----------

 private int dp(int v) {
  return Math.round(v * getResources().getDisplayMetrics().density);
 }

 private LinearLayout stack(boolean row) {
  LinearLayout v = new LinearLayout(this);
  v.setOrientation(row ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
  v.setGravity(row ? Gravity.CENTER_VERTICAL : Gravity.START);
  return v;
 }

 private GradientDrawable shape(int color, int radius) {
  GradientDrawable d = new GradientDrawable();
  d.setColor(color);
  d.setCornerRadius(dp(radius));
  return d;
 }

 private TextView txt(String s, int size, int color, boolean bold) {
  TextView v = new TextView(this);
  v.setText(s);
  v.setTextSize(size);
  v.setTextColor(color);
  v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
  v.setIncludeFontPadding(false);
  v.setPadding(0, dp(4), 0, dp(4));
  return v;
 }

 private TextView btn(String s, int color, int back, Runnable fn) {
  TextView t = txt(s, 15, color, true);
  t.setGravity(Gravity.CENTER);
  t.setMinHeight(dp(48));
  t.setPadding(dp(8), dp(10), dp(8), dp(10));
  // Filled (blue) buttons get a contrasting ripple; pale buttons match Main's ripple.
  int ripple = (back == blue) ? (dark ? 0x33000000 : 0x33ffffff) : (dark ? 0x22ffffff : 0x1883560f);
  t.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), shape(back, 12), shape(0xffffffff, 12)));
  t.setOnClickListener(v -> fn.run());
  return t;
 }

 private void gap(LinearLayout parent, int h) {
  parent.addView(new Space(this), dp(h), dp(h));
 }

 private void toast(String message) {
  Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
 }

 private void hideKeyboard() {
  try {
   View focus = getCurrentFocus();
   InputMethodManager imm = getSystemService(InputMethodManager.class);
   if (focus != null) {
    if (imm != null) imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
    focus.clearFocus();
   }
   if (searchInput != null) searchInput.clearFocus();
  } catch (Exception ignored) {}
 }

 private void updateCoordinateUi() {
  if (coordText == null) return;
  if (hasPick) {
   String lat = fmt6(pickLat), lng = fmt6(pickLng);
   coordText.setText(lat + ", " + lng);
   coordText.setTextSize(22);
   coordText.setTextColor(ink);
   coordText.setContentDescription("纬度 " + lat + "，经度 " + lng);
   statusText.setText("已选择");
   statusText.setTextColor(blue);
   helperText.setText("纬度, 经度 · 点击地图可重新选点");
  } else {
   coordText.setText("未选择位置");
   coordText.setTextSize(18);
   coordText.setTextColor(muted);
   coordText.setContentDescription("未选择位置");
   statusText.setText("未选择");
   statusText.setTextColor(muted);
   helperText.setText("纬度, 经度 · 点击地图选点");
  }
 }

 private static double round6(double v) {
  return Math.round(v * 1e6) / 1e6;
 }

 private static String fmt6(double v) {
  String s = String.format(Locale.ROOT, "%.6f", v);
  return "-0.000000".equals(s) ? "0.000000" : s;
 }

 private static String jsNum(double v) {
  return String.format(Locale.ROOT, "%.6f", v);
 }

 // Formats a WGS-84 point for the Leaflet page, which works entirely in GCJ-02 because the
 // AMap tile layer is GCJ-02. This is the only outbound WGS-84 -> GCJ-02 boundary.
 private static String jsPair(double latWgs, double lngWgs) {
  double[] gcj = MapGeo.wgsToGcj(latWgs, lngWgs);
  return jsNum(gcj[0]) + "," + jsNum(gcj[1]);
 }

 private void evalJs(String js) {
  if (webView == null || !pageReady) return;
  try { webView.evaluateJavascript(js, null); } catch (Exception ignored) {}
 }
}
