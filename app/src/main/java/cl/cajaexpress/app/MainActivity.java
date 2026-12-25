package cl.cajaexpress.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.content.ActivityNotFoundException;
import android.print.PrintManager;
import android.print.PrintDocumentAdapter;
import android.print.PrintAttributes;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.widget.FrameLayout;
import java.io.OutputStream;
import android.os.Build;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import com.journeyapps.barcodescanner.CaptureActivity;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {
    private static final int CAMERA_REQUEST = 41;
    private WebView webView;
    private FrameLayout rootLayout;
    private PermissionRequest pendingPermission;
    private WebViewAssetLoader assetLoader;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(android.graphics.Color.rgb(86, 35, 130));
        getWindow().setNavigationBarColor(android.graphics.Color.rgb(45, 25, 60));

        assetLoader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
            .build();

        rootLayout = new FrameLayout(this);
        webView = new WebView(this);
        rootLayout.addView(webView, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(rootLayout);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setDatabaseEnabled(true);
        webView.getSettings().setMediaPlaybackRequiresUserGesture(false);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !request.getUrl().getHost().equals("appassets.androidplatform.net");
            }
        });
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface public void scanBarcode() { runOnUiThread(() -> { IntentIntegrator integrator = new IntentIntegrator(MainActivity.this); integrator.setCaptureActivity(CaptureActivity.class); integrator.setDesiredBarcodeFormats(IntentIntegrator.ONE_D_CODE_TYPES); integrator.setPrompt("Enfoca el código de barras"); integrator.setBeepEnabled(true); integrator.setOrientationLocked(false); integrator.initiateScan(); }); }
            @JavascriptInterface public void printReceipt() {
                runOnUiThread(() -> {
                    PrintManager printManager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                    if (printManager == null || webView == null) {
                        Toast.makeText(MainActivity.this, "No se pudo iniciar la impresión.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    PrintDocumentAdapter adapter = webView.createPrintDocumentAdapter("Boleta LIA SUPERMARKET");
                    PrintAttributes attributes = new PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.UNKNOWN_PORTRAIT)
                        .setResolution(new PrintAttributes.Resolution("lia", "LIA Printer", 203, 203))
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build();
                    printManager.print("Boleta LIA SUPERMARKET", adapter, attributes);
                });
            }
            @JavascriptInterface public void shareReceiptImage(String receiptHtml) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "LIA: preparando imagen de la boleta…", Toast.LENGTH_SHORT).show();
                    if (receiptHtml == null || receiptHtml.trim().isEmpty()) {
                        Toast.makeText(MainActivity.this, "La boleta está vacía. Vuelve a la venta e inténtalo otra vez.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    final WebView imageView = new WebView(MainActivity.this);
                    float density = getResources().getDisplayMetrics().density;
                    int renderWidthPx = Math.round(384 * density);
                    FrameLayout.LayoutParams imageParams = new FrameLayout.LayoutParams(renderWidthPx, Math.round(12000 * density));
                    imageParams.leftMargin = -5000;
                    rootLayout.addView(imageView, imageParams);
                    imageView.setBackgroundColor(android.graphics.Color.WHITE);
                    imageView.setLayerType(android.view.View.LAYER_TYPE_SOFTWARE, null);
                    imageView.getSettings().setJavaScriptEnabled(true);
                    imageView.getSettings().setDomStorageEnabled(false);
                    imageView.setWebViewClient(new WebViewClient() {
                        @Override public void onPageFinished(WebView view, String url) {
                            view.postDelayed(() -> view.evaluateJavascript(
                                "(function(){var e=document.querySelector('.receipt');if(!e)return document.body.scrollHeight;return Math.ceil(e.getBoundingClientRect().height+ e.getBoundingClientRect().top + 8);})()",
                                result -> {
                                    Bitmap bitmap = null;
                                    try {
                                        int width = 384;
                                        float density = getResources().getDisplayMetrics().density;
                                        int height = 900;
                                        try { height = (int)Math.ceil(Double.parseDouble(result.replace("\\\"","").trim())); } catch (Exception ignored) {}
                                        height = Math.max(220, Math.min(height, 1800));
                                        int widthPx = Math.round(width * density);
                                        int heightPx = Math.round(height * density);
                                        view.measure(
                                            android.view.View.MeasureSpec.makeMeasureSpec(widthPx, android.view.View.MeasureSpec.EXACTLY),
                                            android.view.View.MeasureSpec.makeMeasureSpec(heightPx, android.view.View.MeasureSpec.EXACTLY)
                                        );
                                        view.layout(0, 0, widthPx, heightPx);
                                        bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                                        Canvas canvas = new Canvas(bitmap);
                                        canvas.drawColor(android.graphics.Color.WHITE);
                                        canvas.scale(1f / density, 1f / density);
                                        view.draw(canvas);

                                        ContentValues values = new ContentValues();
                                        String fileName = "Boleta_LIA_" + System.currentTimeMillis() + ".png";
                                        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                                        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                                        if (Build.VERSION.SDK_INT >= 29) {
                                            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LIA_SUPERMARKET");
                                            values.put(MediaStore.Images.Media.IS_PENDING, 1);
                                        }
                                        Uri imageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                                        if (imageUri == null) throw new Exception("Android no pudo crear la imagen.");
                                        try (OutputStream stream = getContentResolver().openOutputStream(imageUri)) {
                                            if (stream == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new Exception("No se pudo guardar el PNG.");
                                            stream.flush();
                                        }
                                        if (Build.VERSION.SDK_INT >= 29) {
                                            ContentValues ready = new ContentValues();
                                            ready.put(MediaStore.Images.Media.IS_PENDING, 0);
                                            getContentResolver().update(imageUri, ready, null, null);
                                        }
                                        Intent send = new Intent(Intent.ACTION_SEND);
                                        send.setType("image/png");
                                        send.putExtra(Intent.EXTRA_STREAM, imageUri);
                                        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                        Toast.makeText(MainActivity.this, "Boleta guardada: " + height + " px de alto", Toast.LENGTH_LONG).show();
                                        startActivity(Intent.createChooser(send, "Imprimir boleta con Funny Print"));
                                    } catch (Exception e) {
                                        Toast.makeText(MainActivity.this, "Error al guardar boleta: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                    } finally {
                                        if (bitmap != null) bitmap.recycle();
                                        rootLayout.removeView(view);
                                        view.destroy();
                                    }
                                }
                            ), 500);
                        }
                    });
                    String html = "<!doctype html><html><head><meta name='viewport' content='width=device-width, initial-scale=1'><style>html,body{margin:0;padding:0;background:#fff;width:384px;max-width:384px}body{width:384px;max-width:384px;overflow:hidden}.receipt{display:block;width:384px;max-width:384px;box-sizing:border-box;padding:8px 10px;color:#000;background:#fff;font:15px/1.35 monospace;white-space:normal;overflow-wrap:anywhere;border:0}.receipt h1{text-align:center;font:bold 21px monospace;margin:0 0 8px}.receipt-logo{display:block;width:190px;max-width:190px;max-height:72px;object-fit:contain;margin:0 auto 8px}.receipt-brand{text-align:center}.center{text-align:center}.rule{border-top:1px dashed #000;margin:5px 0}table{width:100%;border-collapse:collapse;font:10px monospace;min-width:0}td,th{padding:2px 0;border:0;text-align:left}.right{text-align:right}.total{font-weight:bold;font-size:14px}.fake-barcode{height:32px;width:100%;margin:10px auto 3px;background:repeating-linear-gradient(90deg,#111 0 2px,#fff 2px 4px,#111 4px 5px,#fff 5px 8px,#111 8px 11px,#fff 11px 13px,#111 13px 14px,#fff 14px 18px)}.barcode-number{text-align:center;font:12px monospace;letter-spacing:2px}</style></head><body>" + receiptHtml + "</body></html>";
                    imageView.loadDataWithBaseURL("https://appassets.androidplatform.net/", html, "text/html", "UTF-8", null);
                });
            }
            @JavascriptInterface public void printRawBt(String receiptText) {
                runOnUiThread(() -> {
                    try {
                        String encoded = Uri.encode(receiptText);
                        Uri uri = Uri.parse("intent:" + encoded + "#Intent;scheme=rawbt;package=ru.a402d.rawbtprinter;end;");
                        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                        startActivity(intent);
                    } catch (ActivityNotFoundException e) {
                        Toast.makeText(MainActivity.this, "No está instalada RawBT. Instálala y configura la LX-D02.", Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "No se pudo enviar la boleta a RawBT: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "CajaNative");
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    boolean asksCamera = false;
                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) asksCamera = true;
                    }
                    if (!asksCamera || ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(request.getResources());
                    } else {
                        pendingPermission = request;
                        ActivityCompat.requestPermissions(MainActivity.this, new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST);
                    }
                });
            }
        });
        if (savedInstanceState != null) webView.restoreState(savedInstanceState);
        else webView.loadUrl("https://appassets.androidplatform.net/assets/index.html");
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) { IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data); if (result != null) { if (result.getContents() != null && webView != null) { String code = org.json.JSONObject.quote(result.getContents()); webView.evaluateJavascript("window.onNativeBarcodeScanned && window.onNativeBarcodeScanned(" + code + ")", null); } return; } super.onActivityResult(requestCode, resultCode, data); }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST && pendingPermission != null) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) pendingPermission.grant(pendingPermission.getResources());
            else {
                pendingPermission.deny();
                Toast.makeText(this, "Permite el acceso a la cámara para escanear productos.", Toast.LENGTH_LONG).show();
            }
            pendingPermission = null;
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle outState) {
        if (webView != null) webView.saveState(outState);
        super.onSaveInstanceState(outState);
    }
}
