package com.example.lab3_hw.api;

import com.example.lab3_hw.model.PixabayResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface PixabayApi {
    @GET("api/")
    Call<PixabayResponse> getImages(
            @Query("key") String apiKey,
            @Query("q") String query,
            @Query("page") int page,
            @Query("per_page") int perPage
    );
}