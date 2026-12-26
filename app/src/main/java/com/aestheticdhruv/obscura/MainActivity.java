package com.aestheticdhruv.obscura;

import android.app.Activity;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONTokener;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.LinkedHashSet;

public class MainActivity extends Activity {

    private WebView webView;
    private EditText urlInput;
    private TextView status;
    private TextView output;
    private ImageView preview;

    private static final int BG = Color.rgb(11, 15, 20);
    private static final int PANEL = Color.rgb(22, 30, 40);
    private static final int ACCENT = Color.rgb(45, 212, 191);
    private static final int TEXT = Color.rgb(230, 237, 243);
    private static final int MUTED = Color.rgb(148, 163, 184);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WebView.enableSlowWholeDocumentDraw();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        int pad = dp(14);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Obscura");
        title.setTextColor(TEXT);
        title.setTextSize(26);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Fetch a page, extract its text and links, or save a screenshot.");
        subtitle.setTextColor(MUTED);
        subtitle.setTextSize(13);
        root.addView(subtitle);

        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setPadding(0, dp(12), 0, dp(8));

        urlInput = new EditText(this);
        urlInput.setText("https://example.com");
        urlInput.setHint("Enter a URL");
        urlInput.setHintTextColor(MUTED);
        urlInput.setTextColor(TEXT);
        urlInput.setBackgroundColor(PANEL);
        urlInput.setSingleLine(true);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        urlRow.addView(urlInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button fetch = makeButton("Fetch");
        fetch.setOnClickListener(v -> loadUrl());
        LinearLayout.LayoutParams fetchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fetchParams.leftMargin = dp(8);
        urlRow.addView(fetch, fetchParams);
        root.addView(urlRow);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button textBtn = makeButton("Text");
        textBtn.setOnClickListener(v -> extractText());
        Button linksBtn = makeButton("Links");
        linksBtn.setOnClickListener(v -> extractLinks());
        Button shotBtn = makeButton("Screenshot");
        shotBtn.setOnClickListener(v -> takeScreenshot());
        actions.addView(textBtn, weighted());
        actions.addView(linksBtn, weighted());
        actions.addView(shotBtn, weighted());
        root.addView(actions);

        status = new TextView(this);
        status.setText("Ready");
        status.setTextColor(ACCENT);
        status.setTextSize(13);
        status.setPadding(0, dp(10), 0, dp(6));
        root.addView(status);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                status.setText("Loading " + url);
                urlInput.setText(url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                String pageTitle = view.getTitle();
                status.setText("Loaded: " + (pageTitle == null ? url : pageTitle));
                urlInput.setText(url);
            }
        });
        root.addView(webView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 2f));

        preview = new ImageView(this);
        preview.setVisibility(View.GONE);
        preview.setAdjustViewBounds(true);
        preview.setPadding(0, dp(8), 0, 0);
        root.addView(preview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(160)));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(PANEL);
        output = new TextView(this);
        output.setText("Extracted text or links will appear here.");
        output.setTextColor(TEXT);
        output.setTextSize(14);
        output.setTextIsSelectable(true);
        output.setPadding(dp(12), dp(12), dp(12), dp(12));
        scroll.addView(output);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollParams.topMargin = dp(10);
        root.addView(scroll, scrollParams);

        setContentView(root);
        loadUrl();
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(BG);
        button.setBackgroundColor(ACCENT);
        button.setAllCaps(false);
        return button;
    }

    private LinearLayout.LayoutParams weighted() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.rightMargin = dp(6);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void loadUrl() {
        String url = urlInput.getText().toString().trim();
        if (url.isEmpty()) {
            Toast.makeText(this, "Enter a URL first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
            urlInput.setText(url);
        }
        preview.setVisibility(View.GONE);
        webView.loadUrl(url);
    }

    private String decodeJsResult(String value) {
        if (value == null || "null".equals(value)) {
            return "";
        }
        try {
            Object decoded = new JSONTokener(value).nextValue();
            return decoded == null ? "" : decoded.toString();
        } catch (Exception e) {
            return value;
        }
    }

    private void extractText() {
        status.setText("Extracting text...");
        webView.evaluateJavascript(
                "(function(){return document.body ? document.body.innerText : '';})()",
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        String text = decodeJsResult(value).trim();
                        output.setText(text.isEmpty() ? "No text found on this page." : text);
                        status.setText("Text extracted (" + text.length() + " characters)");
                    }
                });
    }

    private void extractLinks() {
        status.setText("Extracting links...");
        String script = "(function(){var seen={};var out=[];"
                + "var anchors=document.querySelectorAll('a[href]');"
                + "for(var i=0;i<anchors.length;i++){var href=anchors[i].href;"
                + "if(href && !seen[href]){seen[href]=true;out.push(href);}}"
                + "return out.join('\\n');})()";
        webView.evaluateJavascript(script, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String value) {
                String raw = decodeJsResult(value).trim();
                LinkedHashSet<String> unique = new LinkedHashSet<>();
                if (!raw.isEmpty()) {
                    for (String line : raw.split("\\n")) {
                        if (!line.trim().isEmpty()) {
                            unique.add(line.trim());
                        }
                    }
                }
                if (unique.isEmpty()) {
                    output.setText("No links found on this page.");
                    status.setText("No links found");
                } else {
                    StringBuilder builder = new StringBuilder();
                    for (String link : unique) {
                        builder.append(link).append("\n");
                    }
                    output.setText(builder.toString().trim());
                    status.setText(unique.size() + " links found");
                }
            }
        });
    }

    private void takeScreenshot() {
        int width = webView.getWidth();
        int height = webView.getHeight();
        if (width <= 0 || height <= 0) {
            Toast.makeText(this, "Page is not ready yet", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        webView.draw(canvas);
        preview.setImageBitmap(bitmap);
        preview.setVisibility(View.VISIBLE);
        String name = "obscura-" + System.currentTimeMillis() + ".png";
        try {
            String savedTo = saveBitmap(bitmap, name);
            output.setText("Screenshot saved to " + savedTo);
            status.setText("Screenshot saved");
            Toast.makeText(this, "Screenshot saved", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            output.setText("Screenshot preview shown, but saving failed: " + e.getMessage());
            status.setText("Screenshot save failed");
        }
    }

    private String saveBitmap(Bitmap bitmap, String name) throws Exception {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/Obscura");
            Uri uri = getContentResolver().insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IllegalStateException("Could not create image file");
            }
            try (OutputStream stream = getContentResolver().openOutputStream(uri)) {
                if (stream == null) {
                    throw new IllegalStateException("Could not open image file");
                }
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            }
            return "Pictures/Obscura/" + name;
        }
        File dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (dir == null) {
            throw new IllegalStateException("No storage available");
        }
        File file = new File(dir, name);
        try (OutputStream stream = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        }
        return file.getAbsolutePath();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
