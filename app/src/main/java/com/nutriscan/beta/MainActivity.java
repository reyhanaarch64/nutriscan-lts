/* 

Developer: Reyhan ardiansah
Github: rehan-stecu12
instagram: @rhnardiansh_


*/


package com.nutriscan.beta;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Window;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import com.nutriscan.beta.bridge.WebAppInterface;
import com.nutriscan.beta.camera.CameraCaptureActivity;


public class MainActivity extends android.app.Activity {

    private static final int REQUEST_FILE_CHOOSER = 301;
    private static final int REQUEST_CAMERA_CAPTURE = 302;
    private static final int REQUEST_CAMERA_PERMISSION = 401;

    private WebView webView;
    private ValueCallback<Uri[]> fileChooserCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // no title bar
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);

        setContentView(com.nutriscan.beta.R.layout.main);
        webView = (WebView) findViewById(com.nutriscan.beta.R.id.webview);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setMediaPlaybackRequiresUserGesture(false);

        webView.addJavascriptInterface(new WebAppInterface(this, webView), "NativeBridge");

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onReceivedTitle(WebView view, String title) {
                }
          @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {
                if (fileChooserCallback != null) {
                    fileChooserCallback.onReceiveValue(null);
                }
                fileChooserCallback = filePathCallback;

                Intent intent = fileChooserParams.createIntent();
                try {
                    startActivityForResult(intent, REQUEST_FILE_CHOOSER);
                } catch (android.content.ActivityNotFoundException e) {
                    fileChooserCallback = null;
                    Toast.makeText(MainActivity.this, "Tidak ada aplikasi galeri yang bisa dipakai", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    public void requestImageFromCamera() {
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
                return;
            }
        }
        launchCameraCaptureActivity();
    }

    private void launchCameraCaptureActivity() {
        Intent intent = new Intent(this, CameraCaptureActivity.class);
        startActivityForResult(intent, REQUEST_CAMERA_CAPTURE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchCameraCaptureActivity();
            } else {
                notifyJsImageError("Izin kamera ditolak, gak bisa buka kamera");
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_FILE_CHOOSER) {
            handleFileChooserResult(resultCode, data);
            return;
        }
        if (requestCode == REQUEST_CAMERA_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                String path = data.getStringExtra(CameraCaptureActivity.EXTRA_IMAGE_PATH);
                if (path != null) {
                    notifyJsImagePicked(path);
                } else {
                    notifyJsImageError("Gagal mengambil foto");
                }
            } else {
                notifyJsImageError("Pengambilan foto dibatalkan");
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void handleFileChooserResult(int resultCode, Intent data) {
        if (fileChooserCallback == null) return;

        Uri[] results = null;
        if (resultCode == RESULT_OK && data != null) {
            String dataString = data.getDataString();
            if (dataString != null) {
                results = new Uri[]{Uri.parse(dataString)};
            } else if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                results = new Uri[count];
                for (int i = 0; i < count; i++) {
                    results[i] = data.getClipData().getItemAt(i).getUri();
                }
            }
        }

        fileChooserCallback.onReceiveValue(results);
        fileChooserCallback = null;
    }

    
    private void notifyJsImagePicked(final String path) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript("window.onImagePicked('" + escapeJs(path) + "');", null);
            }
        });
    }

    private void notifyJsImageError(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript("window.onImagePickError('" + escapeJs(message) + "');", null);
            }
        });
    }

    private static String escapeJs(String raw) {
        if (raw == null) return "";
        return raw.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "");
    }
}
