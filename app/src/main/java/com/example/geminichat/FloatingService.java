package com.example.geminichat;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.ServiceInfo;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import android.content.Context;
import android.content.ContextWrapper;
import android.util.Log;
import android.util.Base64;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.view.ViewOutlineProvider;
import org.json.JSONObject;
import android.widget.Toast;
import android.os.Handler;
import android.os.Looper;
import android.view.ContextThemeWrapper;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.webkit.WebViewAssetLoader;

public class FloatingService extends Service {

    private static final String PAGE = "https://appassets.androidplatform.net/assets/index.html?float=1";

    private WindowManager wm;
    private ImageView bubble;
    private WindowManager.LayoutParams bubbleLp;
    private WebView panel;
    private FrameLayout container;
    private static FloatingService current;
    private WindowManager.LayoutParams panelLp;
    private WebViewAssetLoader loader;

    private float downRawX, downRawY;
    private int downX, downY;
    private boolean moved;

    private int dp(int v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        current = this;
        startAsForeground();
        loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();
        addBubble();
    }

    // Chạy dạng foreground service có thông báo cố định, để hệ thống (kể cả HiOS) không tắt bong bóng
    private void startAsForeground() {
        String channelId = "gemini_bubble";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(channelId, "Bong bóng Gemini", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
        Notification n = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_gemini)
                .setContentTitle("Gemini Chat")
                .setContentText("Bong bóng đang hoạt động")
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
        ServiceCompat.startForeground(this, 1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void addBubble() {
        bubble = new ImageView(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#1f232c"));
        bg.setStroke(dp(1), Color.parseColor("#2a2f3a"));
        bubble.setBackground(bg);
        bubble.setImageResource(R.drawable.ic_gemini);
        bubble.setPadding(dp(8), dp(8), dp(8), dp(8));

        bubbleLp = new WindowManager.LayoutParams(
                dp(36), dp(36), overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        bubbleLp.gravity = Gravity.TOP | Gravity.START;
        bubbleLp.x = dp(0);
        bubbleLp.y = dp(200);

        bubble.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downRawX = e.getRawX();
                    downRawY = e.getRawY();
                    downX = bubbleLp.x;
                    downY = bubbleLp.y;
                    moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - downRawX;
                    float dy = e.getRawY() - downRawY;
                    if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) moved = true;
                    bubbleLp.x = downX + (int) dx;
                    bubbleLp.y = downY + (int) dy;
                    wm.updateViewLayout(bubble, bubbleLp);
                    if (panel != null) placePanel();
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved) togglePanel();
                    return true;
            }
            return false;
        });

        wm.addView(bubble, bubbleLp);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void togglePanel() {
        if (panel != null) {
            closePanel();
            return;
        }
        try {
            openPanel();
        } catch (Throwable t) {
            Log.e("FloatingService", "Không mở được cửa sổ chat nổi", t);
            toast("Lỗi mở chat nổi: " + t);
            closePanel();
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void openPanel() {
        // WebView trong Service cần context có theme, nếu không sẽ crash
        Context ctx = new ContextThemeWrapper(this, android.R.style.Theme_Material_NoActionBar);
        panel = new WebView(ctx);
        WebSettings s = panel.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        panel.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }
        });
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(Color.parseColor("#0f1115"));
        bg.setStroke(dp(1), Color.parseColor("#2a2f3a"));
        panel.setBackgroundColor(Color.TRANSPARENT);
        container = new FrameLayout(ctx);
        container.setBackground(bg);
        container.setClipToOutline(true);
        container.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        container.addView(panel, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        panel.addJavascriptInterface(new PanelBridge(), "Android");

        panelLp = new WindowManager.LayoutParams(
                dp(320), dp(460), overlayType(),
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        panelLp.gravity = Gravity.TOP | Gravity.START;
        panelLp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        placePanel();

        panel.setVisibility(View.VISIBLE);
        panel.setAlpha(1f);
        panel.loadUrl(PAGE);
        wm.addView(container, panelLp);
        toast("Đã mở cửa sổ chat");
    }

    // Đặt cửa sổ chat cạnh bong bóng, không để ra ngoài màn hình
    private void placePanel() {
        if (panel == null) return;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int x = bubbleLp.x + dp(44);
        if (x + dp(320) > screenW) x = Math.max(0, bubbleLp.x - dp(320) - dp(8));
        int y = Math.min(Math.max(0, bubbleLp.y), Math.max(0, screenH - dp(460)));
        panelLp.x = x;
        panelLp.y = y;
        // Chỉ cập nhật vị trí khi cửa sổ đã được gắn; gọi khi chưa gắn sẽ gây lỗi và không mở được chat
        if (container != null && container.isAttachedToWindow()) wm.updateViewLayout(container, panelLp);
    }

    // Cầu nối để nút "‹ Quay lại" trong cửa sổ nổi thu gọn lại thành bong bóng
    private class PanelBridge {
        @JavascriptInterface
        public void close() {
            new Handler(Looper.getMainLooper()).post(FloatingService.this::closePanel);
        }

        // Copy trong cửa sổ nổi: ghi trực tiếp vào bộ nhớ tạm của máy
        @JavascriptInterface
        public void copyText(String text) {
            new Handler(Looper.getMainLooper()).post(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("gemini", text));
                toast("Đã copy");
            });
        }

        @JavascriptInterface
        public void pickFile() {
            Intent i = new Intent(FloatingService.this, FilePickerActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }
    }

    private void toast(String msg) {
        new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_LONG).show());
    }

    private void closePanel() {
        if (panel == null) return;
        try { if (container != null) wm.removeView(container); } catch (Exception ignored) { }
        container = null;
        try { panel.destroy(); } catch (Exception ignored) { }
        panel = null;
    }

    // Nhận file từ FilePickerActivity và đưa vào cửa sổ chat
    static void deliver(String name, byte[] bytes, String err) {
        FloatingService s = current;
        if (s != null) s.sendToPanel(name, bytes, err);
    }

    private void sendToPanel(String name, byte[] bytes, String err) {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (panel == null) { toast("Mở cửa sổ chat trước khi đính kèm"); return; }
            if (err != null || bytes == null) {
                panel.evaluateJavascript("window.onNativeError && onNativeError(" + JSONObject.quote(err == null ? "Lỗi đọc file" : err) + ")", null);
                return;
            }
            String b64 = Base64.encodeToString(bytes, Base64.NO_WRAP);
            panel.evaluateJavascript("window.onNativeFile && onNativeFile(" + JSONObject.quote(name) + "," + JSONObject.quote(b64) + ")", null);
        });
    }

    @Override
    public void onDestroy() {
        current = null;
        closePanel();
        if (bubble != null) {
            try { wm.removeView(bubble); } catch (Exception ignored) { }
            bubble = null;
        }
        super.onDestroy();
    }
}
