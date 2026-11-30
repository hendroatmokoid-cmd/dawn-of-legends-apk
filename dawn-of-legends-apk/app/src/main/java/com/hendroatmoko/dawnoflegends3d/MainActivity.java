package com.hendroatmoko.dawnoflegends3d;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Dawn of Legends 3D — Fullscreen Immersive Landscape WebView Wrapper
 * Created by Hendro Atmoko
 * Automatically loads the latest live Blogger game revision without reinstalling the APK!
 */
public class MainActivity extends Activity {

    // Live Blogger URL (?m=0 guarantees Blogger serves our full custom 3D template!)
    private static final String GAME_URL = "https://game2dbastion.blogspot.com/?m=0";

    private WebView webView;
    private LinearLayout splashOverlay;
    private LinearLayout errorOverlay;
    private ProgressBar progressBar;
    private TextView statusLabel;
    private long lastBackPressMs = 0L;
    private boolean pageHadError = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Fullscreen + Keep Screen Awake + Edge-to-Edge Cutout Support
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        // Root Container
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#070B14"));

        // 1) Hardware-Accelerated Fullscreen WebView
        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#070B14"));
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        // Always load the newest Blogger update automatically without reinstalling APK!
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        // 2) Branded Native Splash Screen Overlay
        splashOverlay = buildSplashOverlay();

        // 3) Offline / Connection Retry Overlay
        errorOverlay = buildErrorOverlay();
        errorOverlay.setVisibility(View.GONE);

        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(splashOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(errorOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        applyImmersiveFullscreen();

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (progressBar != null) {
                    progressBar.setProgress(newProgress);
                }
                if (statusLabel != null) {
                    statusLabel.setText("Memuat Land of Dawn... " + newProgress + "%");
                }
                if (newProgress >= 95 && !pageHadError && splashOverlay.getVisibility() == View.VISIBLE) {
                    fadeOutSplash();
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                pageHadError = false;
                errorOverlay.setVisibility(View.GONE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                applyImmersiveFullscreen();
                if (!pageHadError) {
                    fadeOutSplash();
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    pageHadError = true;
                    splashOverlay.setVisibility(View.GONE);
                    errorOverlay.setVisibility(View.VISIBLE);
                }
            }

            @Override
            @SuppressWarnings("deprecation")
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                pageHadError = true;
                splashOverlay.setVisibility(View.GONE);
                errorOverlay.setVisibility(View.VISIBLE);
            }
        });

        loadLatestGame();
    }

    private void loadLatestGame() {
        if (!isNetworkAvailable()) {
            splashOverlay.setVisibility(View.GONE);
            errorOverlay.setVisibility(View.VISIBLE);
            return;
        }
        pageHadError = false;
        errorOverlay.setVisibility(View.GONE);
        splashOverlay.setAlpha(1f);
        splashOverlay.setVisibility(View.VISIBLE);
        // Clear old page cache so Blogger revisions take effect immediately
        webView.clearCache(true);
        webView.loadUrl(GAME_URL);
    }

    private void fadeOutSplash() {
        splashOverlay.animate()
                .alpha(0f)
                .setDuration(360)
                .withEndAction(() -> splashOverlay.setVisibility(View.GONE))
                .start();
    }

    private LinearLayout buildSplashOverlay() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(24), dp(24), dp(24), dp(24));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#132240"), Color.parseColor("#070B14")}
        );
        box.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("DAWN OF LEGENDS 3D");
        title.setTextColor(Color.parseColor("#FEF08A"));
        title.setTextSize(28);
        title.setTypeface(Typeface.SERIF, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Created by Hendro Atmoko");
        sub.setTextColor(Color.parseColor("#7DD3FC"));
        sub.setTextSize(14);
        sub.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(6);
        subLp.bottomMargin = dp(24);
        box.addView(sub, subLp);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(12);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(dp(260), dp(10));
        box.addView(progressBar, pbLp);

        statusLabel = new TextView(this);
        statusLabel.setText("Menghubungkan ke server terbaru...");
        statusLabel.setTextColor(Color.parseColor("#CBD5E1"));
        statusLabel.setTextSize(12);
        statusLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(10);
        box.addView(statusLabel, stLp);

        return box;
    }

    private LinearLayout buildErrorOverlay() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(28), dp(28), dp(28), dp(28));
        box.setBackgroundColor(Color.parseColor("#070B14"));

        TextView title = new TextView(this);
        title.setText("Koneksi Internet Terputus");
        title.setTextColor(Color.parseColor("#FEF08A"));
        title.setTextSize(22);
        title.setTypeface(Typeface.SERIF, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView desc = new TextView(this);
        desc.setText("Pastikan HP terhubung ke internet untuk memuat versi terbaru Dawn of Legends 3D.");
        desc.setTextColor(Color.parseColor("#CBD5E1"));
        desc.setTextSize(13);
        desc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                dp(360), ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = dp(8);
        dLp.bottomMargin = dp(20);
        box.addView(desc, dLp);

        Button retryBtn = new Button(this);
        retryBtn.setText("COBA LAGI");
        retryBtn.setTextColor(Color.WHITE);
        retryBtn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        GradientDrawable btnBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#0284C7"), Color.parseColor("#1D4ED8")}
        );
        btnBg.setCornerRadius(dp(10));
        btnBg.setStroke(dp(2), Color.parseColor("#FACC15"));
        retryBtn.setBackground(btnBg);
        retryBtn.setPadding(dp(28), dp(12), dp(28), dp(12));
        retryBtn.setOnClickListener(v -> loadLatestGame());
        box.addView(retryBtn);

        return box;
    }

    private void applyImmersiveFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController ctrl = getWindow().getInsetsController();
            if (ctrl != null) {
                ctrl.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                ctrl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            @SuppressWarnings("deprecation")
            int flags = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN;
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
    }

    private boolean isNetworkAvailable() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveFullscreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersiveFullscreen();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onPause() {
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        long now = System.currentTimeMillis();
        if (now - lastBackPressMs < 2000L) {
            super.onBackPressed();
        } else {
            lastBackPressMs = now;
            Toast.makeText(this, "Tekan Back sekali lagi untuk keluar dari Dawn of Legends 3D", Toast.LENGTH_SHORT).show();
        }
    }
}
