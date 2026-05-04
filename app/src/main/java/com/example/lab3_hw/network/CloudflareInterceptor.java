package com.example.lab3_hw.network;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Response;

/**
 * Interceptor that handles Cloudflare 403 responses by falling back to WebView
 */
public class CloudflareInterceptor implements Interceptor {
    private static final String TAG = "CloudflareInterceptor";
    
    private final Context context;
    private final CloudflareBypassHelper bypassHelper;
    
    public CloudflareInterceptor(Context context) {
        this.context = context;
        this.bypassHelper = new CloudflareBypassHelper(context);
    }
    
    @Override
    public Response intercept(Chain chain) throws IOException {
        okhttp3.Request request = chain.request();
        Response response = chain.proceed(request);
        
        // If we get 403 (Cloudflare challenge), try WebView bypass
        if (response.code() == 403) {
            Log.w(TAG, "Got 403, attempting WebView bypass...");
            
            try {
                String url = request.url().toString();
                String jsonResponse = bypassHelper.fetchJsonSimple(url);
                
                Log.d(TAG, "✅ WebView bypass successful!");
                
                // Create new response with JSON body
                return response.newBuilder()
                        .code(200)
                        .message("OK (via WebView)")
                        .body(okhttp3.ResponseBody.create(
                            okhttp3.MediaType.parse("application/json"),
                            jsonResponse
                        ))
                        .build();
                        
            } catch (Exception e) {
                Log.e(TAG, "WebView bypass failed: " + e.getMessage());
                // Return original 403 response
                return response;
            }
        }
        
        return response;
    }
}
