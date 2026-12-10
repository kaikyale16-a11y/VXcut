package com.vexa.vxcut;

import android.app.DownloadManager;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.WebView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import com.getcapacitor.BridgeActivity;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.URLConnection;
import org.json.JSONObject;

/**
 * VXcut — MainActivity.
 *
 * O editor baixa arquivos (vídeo exportado, projeto .vxcut.json, LUT .cube)
 * clicando em links blob: dentro do WebView. O DownloadManager do Android
 * não sabe baixar URLs blob:, então interceptamos o download, lemos o blob
 * via JavaScript (fetch + FileReader) e salvamos na pasta Downloads com
 * MediaStore (ou FileOutputStream em aparelhos antigos).
 */
public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        WebView webView = getBridge().getWebView();
        webView.addJavascriptInterface(new BlobSaver(), "VXcutBlobSaver");
        webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) -> {
            String fileName = URLUtil.guessFileName(url, contentDisposition, mimetype);
            if (url.startsWith("blob:")) {
                // Lê o blob no JavaScript e entrega o conteúdo em base64 ao Java.
                String js = "(function(){fetch(" + JSONObject.quote(url) + ")"
                        + ".then(function(r){return r.blob();})"
                        + ".then(function(b){var fr=new FileReader();"
                        + "fr.onload=function(){window.VXcutBlobSaver.save(fr.result,"
                        + JSONObject.quote(fileName) + ");};"
                        + "fr.onerror=function(){window.VXcutBlobSaver.error('nao consegui ler o arquivo');};"
                        + "fr.readAsDataURL(b);})"
                        + ".catch(function(e){window.VXcutBlobSaver.error(String(e));});})();";
                webView.post(() -> webView.evaluateJavascript(js, null));
            } else {
                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                request.setMimeType(mimetype);
                request.addRequestHeader("User-Agent", userAgent);
                request.setTitle(fileName);
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
                DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                if (dm != null) dm.enqueue(request);
            }
        });
    }

    private class BlobSaver {
        @JavascriptInterface
        public void save(String dataUrl, String fileName) {
            try {
                int comma = dataUrl.indexOf(',');
                String base64 = comma >= 0 ? dataUrl.substring(comma + 1) : dataUrl;
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                String savedPath;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                    String mime = URLConnection.guessContentTypeFromName(fileName);
                    if (mime != null) values.put(MediaStore.Downloads.MIME_TYPE, mime);
                    values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                    if (uri == null) throw new IllegalStateException("nao consegui criar o arquivo");
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        if (out == null) throw new IllegalStateException("nao consegui abrir o arquivo");
                        out.write(bytes);
                    }
                    savedPath = "Downloads/" + fileName;
                } else {
                    File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    if (!dir.exists()) dir.mkdirs();
                    File file = new File(dir, fileName);
                    try (FileOutputStream out = new FileOutputStream(file)) {
                        out.write(bytes);
                    }
                    savedPath = file.getAbsolutePath();
                }
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "Salvo em " + savedPath, Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "Falha ao salvar: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }

        @JavascriptInterface
        public void error(String msg) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this,
                    "Falha no download: " + msg, Toast.LENGTH_LONG).show());
        }
    }
}
