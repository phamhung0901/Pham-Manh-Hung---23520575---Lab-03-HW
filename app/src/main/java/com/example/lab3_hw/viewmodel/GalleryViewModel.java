package com.example.lab3_hw.viewmodel;

import android.app.Application;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.paging.Pager;
import androidx.paging.PagingConfig;
import androidx.paging.PagingData;
import androidx.paging.PagingLiveData;

import com.example.lab3_hw.api.PixabayApi;
import com.example.lab3_hw.model.ImageItem;
import com.example.lab3_hw.network.CloudflareInterceptor;
import com.example.lab3_hw.paging.ImagePagingSource;

import kotlin.jvm.functions.Function0;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GalleryViewModel extends AndroidViewModel {
    private final PixabayApi api;
    private final String API_KEY = "55710811-348a0cf816823ffcbb8de3cc4";
    private final LiveData<PagingData<ImageItem>> pagingDataLiveData;
    private static final String TAG = "GalleryViewModel";

    private final List<okhttp3.Cookie> cookieStore = new ArrayList<>();

    public GalleryViewModel(@NonNull Application application) {
        super(application);

        // ===== STEP 1: HTTP Logging Interceptor for debugging =====
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor(message -> {
            Log.d(TAG, "HTTP: " + message);
        });
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.HEADERS);

        // ===== STEP 2: Custom Header Interceptor (Full Browser Simulation) =====
        okhttp3.Interceptor headerInterceptor = chain -> {
            Request original = chain.request();

            // Add complete browser headers to bypass Cloudflare
            Request newRequest = original.newBuilder()
                    // === Core Browser Headers (User-specified) ===
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9,vi;q=0.8")
                    .header("Connection", "keep-alive")
                    
                    // === Additional Headers for Full Browser Realism ===
                    .header("Accept-Encoding", "identity")
                    .header("Cache-Control", "max-age=0")
                    .header("Pragma", "no-cache")
                    .header("Upgrade-Insecure-Requests", "1")
                    
                    // === Referrer & Origin ===
                    .header("Referer", "https://pixabay.com/")
                    .header("Origin", "https://pixabay.com")
                    
                    // === CORS & Security Headers ===
                    .header("Sec-Fetch-Dest", "empty")
                    .header("Sec-Fetch-Mode", "cors")
                    .header("Sec-Fetch-Site", "same-origin")
                    .header("Sec-Fetch-User", "?1")
                    .header("DNT", "1")
                    .header("X-Requested-With", "XMLHttpRequest")
                    
                    .build();

            Log.d(TAG, "REQUEST: " + newRequest.url());
            Log.d(TAG, "User-Agent: " + newRequest.header("User-Agent"));
            Log.d(TAG, "Accept: " + newRequest.header("Accept"));
            Log.d(TAG, "Connection: " + newRequest.header("Connection"));

            // Execute request with retry logic for Cloudflare 403
            return executeWithRetry(chain, newRequest, 0);
        };

        // ===== STEP 3: Build OkHttpClient with optimizations =====
        OkHttpClient client = new OkHttpClient.Builder()
                // Timeouts
                .connectTimeout(45, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .writeTimeout(45, TimeUnit.SECONDS)
                .callTimeout(60, TimeUnit.SECONDS)
                
                // Connection Pool
                .connectionPool(new okhttp3.ConnectionPool(8, 5, TimeUnit.MINUTES))
                
                // Cookie Jar (for Cloudflare __cf_bm cookie)
                .cookieJar(new okhttp3.CookieJar() {
                    @Override
                    public void saveFromResponse(okhttp3.HttpUrl url, java.util.List<okhttp3.Cookie> cookies) {
                        if (cookies != null) {
                            cookieStore.addAll(cookies);
                            Log.d(TAG, "Saved " + cookies.size() + " cookies");
                        }
                    }

                    @Override
                    public java.util.List<okhttp3.Cookie> loadForRequest(okhttp3.HttpUrl url) {
                        return cookieStore;
                    }
                })
                
                // Interceptors (Order matters!)
                .addInterceptor(loggingInterceptor)      // First: Log everything
                .addInterceptor(headerInterceptor)       // Second: Add headers & retry logic
                .addInterceptor(new CloudflareInterceptor(application))  // Third: Handle Cloudflare 403
                
                // Disable redirects to detect real errors
                .followRedirects(true)
                .followSslRedirects(true)
                
                // Build
                .build();

        // ===== STEP 4: Configure Retrofit =====
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://pixabay.com/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        api = retrofit.create(PixabayApi.class);

        // ===== STEP 5: Optimize Paging Configuration =====
        // More conservative config to avoid triggering Cloudflare spam detection
        PagingConfig pagingConfig = new PagingConfig(
                20,      // pageSize: 20 items per page
                5,       // prefetchDistance: Prefetch 5 items before reaching end
                false,   // enablePlaceholders: Don't show placeholders
                20,      // initialLoadSize: Load 20 items initially (same as pageSize)
                40       // maxSize: Keep at most 2 pages in memory (minmax constraint)
        );

        // ===== STEP 6: Create Pager with optimized config =====
        Pager<Integer, ImageItem> pager = new Pager<>(
                pagingConfig,
                (Function0<ImagePagingSource>) () -> new ImagePagingSource(api, API_KEY, "yellow flowers")
        );

        pagingDataLiveData = PagingLiveData.getLiveData(pager);
        
        Log.d(TAG, "GalleryViewModel initialized with optimized config");
    }

    // ===== Retry Logic for Cloudflare 403 Errors =====
    private Response executeWithRetry(okhttp3.Interceptor.Chain chain, Request request, int attempt) throws IOException {
        try {
            Response response = chain.proceed(request);

            // If 403 Cloudflare challenge, retry with persistent cookies
            if (response.code() == 403 && attempt < 3) {
                Log.w(TAG, "⚠️ Got 403 Cloudflare challenge, retrying... (attempt " + (attempt + 1) + "/3)");
                
                // First attempt: wait 3s, then 5s, then 7s
                long delayMs = 3000 + (2000L * attempt);
                Log.d(TAG, "⏳ Waiting " + delayMs + "ms to bypass Cloudflare challenge...");
                
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                
                response.close();
                
                // Proceed with same request (cookies from response will be persisted)
                return executeWithRetry(chain, request, attempt + 1);
            }

            Log.d(TAG, "✅ Response: " + response.code() + " " + response.message());
            return response;

        } catch (IOException e) {
            Log.e(TAG, "❌ Network error: " + e.getMessage());
            throw e;
        }
    }

    public LiveData<PagingData<ImageItem>> getPagingDataLiveData() {
        return pagingDataLiveData;
    }
}
