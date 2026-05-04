package com.example.lab3_hw.network;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.google.gson.Gson;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Helper class to bypass Cloudflare using WebView
 * WebView can execute JavaScript and handle Cloudflare challenges automatically
 */
public class CloudflareBypassHelper {
    private static final String TAG = "CloudflareBypass";
    
    private final Context context;
    private final Gson gson = new Gson();
    
    public CloudflareBypassHelper(Context context) {
        this.context = context;
    }

    /**
     * Fetch JSON from Pixabay API using WebView (bypasses Cloudflare)
     * @param url Full API URL with query params
     * @return JSON response as String
     */
    public String fetchJsonWithWebView(String url) throws Exception {
        Log.d(TAG, "Fetching from: " + url);
        
        // Countdown latch to wait for WebView response
        CountDownLatch latch = new CountDownLatch(1);
        String[] responseHolder = new String[1];
        Exception[] errorHolder = new Exception[1];
        
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                WebView webView = new WebView(context);
                
                // Enable JavaScript (required for Cloudflare)
                webView.getSettings().setJavaScriptEnabled(true);
                webView.getSettings().setDomStorageEnabled(true);
                webView.getSettings().setUserAgentString(
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                );
                
                webView.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String url) {
                        super.onPageFinished(view, url);
                        Log.d(TAG, "Page loaded, extracting JSON...");
                        
                        // Execute JavaScript to fetch via XHR
                        String jsCode = "javascript:(function() {" +
                            "  fetch('" + url + "')" +
                            "  .then(r => r.json())" +
                            "  .then(data => {" +
                            "    window.jsonResponse = JSON.stringify(data);" +
                            "  })" +
                            "  .catch(e => {" +
                            "    window.jsonError = e.message;" +
                            "  })" +
                            "})()";
                        
                        view.evaluateJavascript(jsCode, result -> {
                            Log.d(TAG, "JavaScript executed");
                            
                            // Wait 2 seconds for fetch to complete
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                view.evaluateJavascript(
                                    "javascript:window.jsonResponse || window.jsonError || 'null'",
                                    response -> {
                                        Log.d(TAG, "Response received: " + response);
                                        responseHolder[0] = response;
                                        latch.countDown();
                                    }
                                );
                            }, 2000);
                        });
                    }
                });
                
                // Load any page first (to trigger Cloudflare challenge)
                webView.loadUrl("https://pixabay.com/");
                
            } catch (Exception e) {
                Log.e(TAG, "Error in WebView: " + e.getMessage());
                errorHolder[0] = e;
                latch.countDown();
            }
        });
        
        // Wait max 15 seconds for response
        if (!latch.await(15, TimeUnit.SECONDS)) {
            throw new Exception("WebView timeout");
        }
        
        if (errorHolder[0] != null) {
            throw errorHolder[0];
        }
        
        String response = responseHolder[0];
        if (response == null || response.isEmpty() || "null".equals(response)) {
            throw new Exception("No response from WebView");
        }
        
        // Remove quotes if response is quoted JSON string
        if (response.startsWith("\"") && response.endsWith("\"")) {
            response = response.substring(1, response.length() - 1);
            // Unescape JSON
            response = response.replace("\\\"", "\"");
        }
        
        Log.d(TAG, "✅ Got JSON response (length: " + response.length() + ")");
        return response;
    }

    /**
     * Simpler alternative: Load API URL and wait for Cloudflare challenge to complete
     * Then extract JSON from the response
     */
    public String fetchJsonSimple(String url) throws Exception {
        Log.d(TAG, "Simple fetch from: " + url);
        
        CountDownLatch latch = new CountDownLatch(1);
        String[] responseHolder = new String[1];
        boolean[] pageLoaded = new boolean[1];
        
        new Handler(Looper.getMainLooper()).post(() -> {
            WebView webView = new WebView(context);
            webView.getSettings().setJavaScriptEnabled(true);
            webView.getSettings().setDomStorageEnabled(true);
            webView.getSettings().setUserAgentString(
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            );
            
            webView.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    super.onPageFinished(view, url);
                    
                    if (!pageLoaded[0]) {
                        pageLoaded[0] = true;
                        Log.d(TAG, "Page finished, checking if JSON or challenge...");
                        
                        // Wait a bit for Cloudflare challenge to complete
                        new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            // Try to get page as JSON (using documentElement to get full content)
                            view.evaluateJavascript(
                                "javascript:(function() { return document.documentElement.outerHTML; })()",
                                result -> {
                                    Log.d(TAG, "Got page content (length: " + (result != null ? result.length() : 0) + ")");
                                    
                                    if (result != null) {
                                        // Remove quotes if wrapped
                                        String content = result;
                                        if (content.startsWith("\"") && content.endsWith("\"")) {
                                            content = content.substring(1, content.length() - 1);
                                            content = content.replace("\\\"", "\"").replace("\\n", "\n");
                                        }
                                        
                                        // Check if we got JSON (starts with {)
                                        if (content.trim().startsWith("{")) {
                                            Log.d(TAG, "✅ Got JSON content");
                                            responseHolder[0] = content.trim();
                                            latch.countDown();
                                        } else if (content.contains("\"total\":")) {
                                            // JSON is somewhere in the HTML, extract it
                                            Log.d(TAG, "Found JSON in page, extracting...");
                                            int start = content.indexOf("{");
                                            int end = content.lastIndexOf("}") + 1;
                                            if (start != -1 && end > start) {
                                                String json = content.substring(start, end);
                                                responseHolder[0] = json;
                                                latch.countDown();
                                            } else {
                                                responseHolder[0] = content;
                                                latch.countDown();
                                            }
                                        } else {
                                            // Might still be on challenge page
                                            Log.d(TAG, "Still on challenge page, returning content");
                                            responseHolder[0] = content;
                                            latch.countDown();
                                        }
                                    } else {
                                        latch.countDown();
                                    }
                                }
                            );
                        }, 1500);  // Wait 1.5s for challenge to complete
                    }
                }
            });
            
            webView.loadUrl(url);
        });
        
        if (!latch.await(15, TimeUnit.SECONDS)) {
            throw new Exception("WebView timeout");
        }
        
        String response = responseHolder[0];
        if (response == null || response.isEmpty()) {
            throw new Exception("No response from WebView");
        }
        
        Log.d(TAG, "✅ Got content (length: " + response.length() + ")");
        return response;
    }
}
