package com.ksp.akontaabu;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int REQ_SAVE_BACKUP = 1001;
    private static final int REQ_OPEN_BACKUP = 1002;

    private WebView webView;
    private String pendingBackupJson = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.setFitsSystemWindows(true);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.requestFocus(View.FOCUS_DOWN);

        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.addJavascriptInterface(new BackupBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                if (consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                    Toast.makeText(MainActivity.this,
                        "JS Error: " + consoleMessage.message(),
                        Toast.LENGTH_LONG).show();
                }
                return true;
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    public class BackupBridge {
        @JavascriptInterface
        public void saveBackupFile(String fileName, String jsonContent) {
            pendingBackupJson = jsonContent != null ? jsonContent : "[]";
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE,
                (fileName != null && !fileName.isEmpty()) ? fileName : "adwuma_akontaabu_backup.json");
            startActivityForResult(intent, REQ_SAVE_BACKUP);
        }

        @JavascriptInterface
        public void openBackupFile() {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            String[] mimeTypes = {"application/json", "text/plain", "application/octet-stream"};
            intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
            startActivityForResult(intent, REQ_OPEN_BACKUP);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }

        Uri uri = data.getData();

        if (requestCode == REQ_SAVE_BACKUP) {
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                if (out != null) {
                    out.write(pendingBackupJson.getBytes(StandardCharsets.UTF_8));
                    out.flush();
                    pendingBackupJson = "";
                    runOnUiThread(() -> webView.evaluateJavascript(
                        "if(window.onNativeBackupSaved) window.onNativeBackupSaved(true, 'Backup file saved successfully!');",
                        null));
                }
            } catch (Exception e) {
                final String err = e.getMessage() != null ? e.getMessage() : "Write failed";
                runOnUiThread(() -> Toast.makeText(this, "Save error: " + err, Toast.LENGTH_LONG).show());
            }
        } else if (requestCode == REQ_OPEN_BACKUP) {
            try (InputStream in = getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                if (in != null) {
                    byte[] chunk = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = in.read(chunk)) != -1) {
                        buffer.write(chunk, 0, bytesRead);
                    }
                    String b64 = Base64.encodeToString(buffer.toByteArray(), Base64.NO_WRAP);
                    runOnUiThread(() -> webView.evaluateJavascript(
                        "if(window.onNativeBackupLoaded) window.onNativeBackupLoaded('" + b64 + "');",
                        null));
                }
            } catch (Exception e) {
                final String err = e.getMessage() != null ? e.getMessage() : "Read failed";
                runOnUiThread(() -> Toast.makeText(this, "Restore error: " + err, Toast.LENGTH_LONG).show());
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
            }
