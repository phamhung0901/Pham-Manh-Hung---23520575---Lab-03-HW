package com.example.lab3_hw.paging;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.paging.ListenableFuturePagingSource;
import androidx.paging.PagingState;

import android.util.Log;

import com.example.lab3_hw.api.PixabayApi;
import com.example.lab3_hw.model.ImageItem;
import com.example.lab3_hw.model.PixabayResponse;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.SettableFuture;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ImagePagingSource extends ListenableFuturePagingSource<Integer, ImageItem> {
    private static final String TAG = "ImagePagingSource";

    private final PixabayApi api;
    private final String apiKey;
    private final String query;

    public ImagePagingSource(PixabayApi api, String apiKey, String query) {
        this.api = api;
        this.apiKey = apiKey;
        this.query = query;
    }

    @NonNull
    @Override
    public ListenableFuture<LoadResult<Integer, ImageItem>> loadFuture(@NonNull LoadParams<Integer> params) {
        // Start at page 1 if key is null
        Integer page = params.getKey() != null ? params.getKey() : 1;

        // Use SettableFuture to return the load result asynchronously
        SettableFuture<LoadResult<Integer, ImageItem>> future = SettableFuture.create();

        api.getImages(apiKey, query, page, params.getLoadSize()).enqueue(new Callback<PixabayResponse>() {
            @Override
            public void onResponse(Call<PixabayResponse> call, Response<PixabayResponse> response) {
                Log.d(TAG, "API Response: " + response.code() + " for page " + page + " query " + query);
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        List<ImageItem> images = response.body().getImages();
                        if (images == null) images = Collections.emptyList();
                        Log.d(TAG, "✓ Success! Got " + images.size() + " images from page " + page);
                        
                        for (int i = 0; i < images.size(); i++) {
                            ImageItem img = images.get(i);
                            Log.d(TAG, "  Image " + i + ": ID=" + img.getId() + ", URL=" + (img.getImageUrl() != null ? "OK" : "NULL"));
                        }

                        future.set(new LoadResult.Page<>(
                                images,
                                page == 1 ? null : page - 1, // Previous Key
                                images.isEmpty() ? null : page + 1 // Next Key
                        ));
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing response body: " + e.getMessage(), e);
                        future.set(new LoadResult.Error<>(e));
                    }
                } else {
                    try {
                        String errorBody = response.errorBody() != null ? response.errorBody().string() : "Empty error body";
                        String errorMsg = "API Error " + response.code() + ": " + errorBody.substring(0, Math.min(200, errorBody.length()));
                        Log.e(TAG, errorMsg);
                        future.set(new LoadResult.Error<>(new IOException(errorMsg)));
                    } catch (Exception e) {
                        Log.e(TAG, "Failed to parse error: " + e.getMessage(), e);
                        future.set(new LoadResult.Error<>(new IOException("API Error: " + response.code())));
                    }
                }
            }

            @Override
            public void onFailure(Call<PixabayResponse> call, Throwable t) {
                Log.e(TAG, "Network failure: " + t.getMessage(), t);
                future.set(new LoadResult.Error<>(t));
            }
        });

        return future;
    }

    @Nullable
    @Override
    public Integer getRefreshKey(@NonNull PagingState<Integer, ImageItem> state) {
        Integer anchorPosition = state.getAnchorPosition();
        if (anchorPosition == null) return null;

        LoadResult.Page<Integer, ImageItem> anchorPage = state.closestPageToPosition(anchorPosition);
        if (anchorPage == null) return null;

        if (anchorPage.getPrevKey() != null) {
            return anchorPage.getPrevKey() + 1;
        } else if (anchorPage.getNextKey() != null) {
            return anchorPage.getNextKey() - 1;
        }
        return null;
    }
}