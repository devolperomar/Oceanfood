package com.oceanfood.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * غلاف أندرويد لتطبيق أوشين فود.
 * التطبيق نفسه هو نفس الموقع اللي شغال على جيت هاب (index.html) — بيتحمّل هنا جوّه WebView،
 * فالداتا والريل تايم والكاش المحلي كلهم زي ما هم في المتصفح بالظبط.
 */
public class MainActivity extends Activity {

    private static final String START_URL = "https://devolperomar.github.io/Oceanfood/";
    private static final int FILE_REQ = 4001;

    private WebView web;
    private ProgressBar bar;
    private ValueCallback<Uri[]> pendingFiles;
    private String versionName = "1.0.0";
    private int versionCode = 1;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);

        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            versionName = pi.versionName == null ? "1.0.0" : pi.versionName;
            versionCode = Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception ignored) { }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#f4f7f9"));

        web = new WebView(this);
        WebSettings st = web.getSettings();
        st.setJavaScriptEnabled(true);
        st.setDomStorageEnabled(true);
        st.setDatabaseEnabled(true);
        st.setUseWideViewPort(true);
        st.setLoadWithOverviewMode(true);
        st.setMediaPlaybackRequiresUserGesture(false);
        st.setCacheMode(WebSettings.LOAD_DEFAULT);
        st.setJavaScriptCanOpenWindowsAutomatically(false);
        st.setSupportMultipleWindows(false);
        st.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        st.setUserAgentString(st.getUserAgentString() + " OceanFoodApp/" + versionName);

        web.addJavascriptInterface(new Bridge(), "OceanApp");

        bar = new ProgressBar(this);
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.gravity = Gravity.CENTER;

        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(bar, barLp);
        setContentView(root);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return handleUrl(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return handleUrl(req == null || req.getUrl() == null ? null : req.getUrl().toString());
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                if (bar != null) bar.setVisibility(View.GONE);
                injectHelpers();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (pendingFiles != null) {
                    pendingFiles.onReceiveValue(null);
                    pendingFiles = null;
                }
                pendingFiles = cb;
                try {
                    Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    String type = "*/*";
                    String[] types = params == null ? null : params.getAcceptTypes();
                    if (types != null) {
                        for (String t : types) {
                            if (t != null && t.trim().length() > 0) { type = t.trim(); break; }
                        }
                    }
                    i.setType(type);
                    startActivityForResult(Intent.createChooser(i, "اختار ملف"), FILE_REQ);
                    return true;
                } catch (Exception e) {
                    pendingFiles = null;
                    toast("مش قادر أفتح ملفات الجهاز");
                    return false;
                }
            }
        });

        web.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimeType, long contentLength) {
                if (url == null) return;
                if (url.startsWith("blob:") || url.startsWith("data:")) return; // بتتحفظ من الصفحة نفسها
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception e) {
                    toast("مش قادر أفتح رابط التحميل");
                }
            }
        });

        web.loadUrl(START_URL + "?appv=" + Uri.encode(versionName) + "&appbuild=" + versionCode);
    }

    /** الروابط اللي بتطلع برّه التطبيق (واتساب / تليفون / ميل) بتتفتح في تطبيقها. */
    private boolean handleUrl(String url) {
        if (url == null) return false;
        String u = url.trim().toLowerCase();
        boolean external = u.startsWith("tel:") || u.startsWith("mailto:") || u.startsWith("sms:")
                || u.startsWith("whatsapp:") || u.startsWith("intent:") || u.startsWith("market:")
                || u.startsWith("geo:") || u.contains("wa.me/") || u.contains("api.whatsapp.com")
                || u.contains("whatsapp.com/send");
        if (!external) return false;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast("مش قادر أفتح التطبيق ده");
        }
        return true;
    }

    /** بنوصّل زرار الطباعة وحفظ ملفات الإكسل بالجهاز. */
    private void injectHelpers() {
        String js = "(function(){"
                + "if(window.__ofAppHooked){return;}window.__ofAppHooked=true;"
                + "window.print=function(){try{OceanApp.printPage();}catch(e){}};"
                + "document.addEventListener('click',function(e){"
                + "  var a=e.target&&e.target.closest?e.target.closest('a[download]'):null;"
                + "  if(!a||!a.href||a.href.indexOf('blob:')!==0)return;"
                + "  e.preventDefault();e.stopPropagation();"
                + "  var name=a.getAttribute('download')||'file';"
                + "  fetch(a.href).then(function(r){return r.blob();}).then(function(b){"
                + "    var fr=new FileReader();"
                + "    fr.onload=function(){var s=String(fr.result);var i=s.indexOf(',');"
                + "      try{OceanApp.saveBase64(name,b.type||'',s.substring(i+1));}catch(err){}};"
                + "    fr.readAsDataURL(b);"
                + "  }).catch(function(){try{OceanApp.toastMsg('فشل حفظ الملف');}catch(err){}});"
                + "},true);"
                + "})();";
        web.evaluateJavascript(js, null);
    }

    private void doPrint() {
        try {
            PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
            String job = getString(R.string.app_name) + " " + versionName;
            PrintDocumentAdapter adapter = web.createPrintDocumentAdapter(job);
            pm.print(job, adapter, new PrintAttributes.Builder().build());
        } catch (Exception e) {
            toast("الطباعة مش متاحة على الجهاز ده");
        }
    }

    private String saveFile(String name, String mime, String b64) {
        String safe = (name == null || name.trim().length() == 0) ? "file" : name.trim();
        safe = safe.replace("/", "-").replace("\\", "-");
        try {
            byte[] data = Base64.decode(b64, Base64.DEFAULT);
            String m = (mime == null || mime.length() == 0) ? "application/octet-stream" : mime;
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, safe);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, m);
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) throw new Exception("insert failed");
                OutputStream os = getContentResolver().openOutputStream(uri);
                if (os == null) throw new Exception("open failed");
                os.write(data);
                os.close();
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!dir.exists()) dir.mkdirs();
                FileOutputStream fo = new FileOutputStream(new File(dir, safe));
                fo.write(data);
                fo.close();
            }
            return "اتحفظ في مجلد التنزيلات: " + safe;
        } catch (Exception e) {
            try {
                File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (dir != null) {
                    if (!dir.exists()) dir.mkdirs();
                    byte[] data = Base64.decode(b64, Base64.DEFAULT);
                    FileOutputStream fo = new FileOutputStream(new File(dir, safe));
                    fo.write(data);
                    fo.close();
                    return "اتحفظ في: " + dir.getAbsolutePath() + "/" + safe;
                }
            } catch (Exception ignored) { }
            return "فشل حفظ الملف";
        }
    }

    private void toast(final String msg) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    public class Bridge {
        @JavascriptInterface
        public void printPage() {
            runOnUiThread(new Runnable() {
                @Override public void run() { doPrint(); }
            });
        }

        @JavascriptInterface
        public void toastMsg(String msg) {
            toast(msg);
        }

        @JavascriptInterface
        public void saveBase64(final String name, final String mime, final String b64) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    String res = saveFile(name, mime, b64);
                    Toast.makeText(MainActivity.this, res, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILE_REQ) {
            if (pendingFiles != null) {
                Uri[] result = null;
                if (resultCode == Activity.RESULT_OK && data != null) {
                    result = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
                }
                pendingFiles.onReceiveValue(result);
                pendingFiles = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.setWebChromeClient(null);
            web.destroy();
        }
        super.onDestroy();
    }
}
