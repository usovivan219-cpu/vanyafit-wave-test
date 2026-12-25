package com.vanyafit.wavetest;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.audiofx.Visualizer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView webView;
    private Visualizer visualizer;
    private ValueCallback<Uri[]> filePathCallback;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setMediaPlaybackRequiresUserGesture(false);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                filePathCallback = cb;
                startActivityForResult(params.createIntent(), 101);
                return true;
            }
        });

        webView.loadDataWithBaseURL(null, testHtml(), "text/html", "UTF-8", null);

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 200);
        } else {
            startVisualizer();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 200 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startVisualizer();
        }
    }

    private void startVisualizer() {
        try {
            if (visualizer != null) visualizer.release();
            visualizer = new Visualizer(0);
            visualizer.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
            visualizer.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                @Override
                public void onWaveFormCapture(Visualizer v, byte[] waveform, int samplingRate) {
                    int peak = 0;
                    for (byte b : waveform) peak = Math.max(peak, Math.abs(b));
                    final int level = Math.min(100, (peak * 100) / 128);
                    handler.post(() -> webView.evaluateJavascript("if(window.onNativeWave)window.onNativeWave(" + level + ");", null));
                }

                @Override
                public void onFftCapture(Visualizer v, byte[] fft, int samplingRate) {}
            }, Visualizer.getMaxCaptureRate() / 2, true, false);
            visualizer.setEnabled(true);
        } catch (Exception e) {
            handler.post(() -> webView.evaluateJavascript("if(window.onNativeStatus)window.onNativeStatus('Visualizer error: " + e.getMessage() + "');", null));
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 101 && filePathCallback != null) {
            Uri[] results = WebChromeClient.FileChooserParams.parseResult(res, data);
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (visualizer != null) {
            visualizer.setEnabled(false);
            visualizer.release();
        }
    }

    private String testHtml() {
        return "<!doctype html><html><body style='background:#000;color:#fff;font-family:sans-serif;padding:24px'>"
                + "<h2>Wave Test (session 0)</h2>"
                + "<div id='st'>Ожидание сигнала...</div>"
                + "<div id='bar' style='margin-top:20px;height:28px;width:4%;background:#fed42b;border-radius:14px;transition:width .06s'></div>"
                + "<script>"
                + "window.onNativeWave=function(v){document.getElementById('bar').style.width=Math.max(4,v)+'%';document.getElementById('st').textContent='Уровень: '+v+'%';};"
                + "window.onNativeStatus=function(s){document.getElementById('st').textContent=s;};"
                + "</script></body></html>";
    }
}
