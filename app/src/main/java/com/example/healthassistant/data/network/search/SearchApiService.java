package com.example.healthassistant.data.network.search;

import com.example.healthassistant.data.model.search.SerpApiResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface SearchApiService {

    @GET("search.json")
    Call<SerpApiResponse> searchGoogle(
            @Query("q") String query,
            @Query("engine") String engine, // e.g., "google"
            @Query("gl") String country,    // e.g., "cn" for China
            @Query("hl") String language,   // e.g., "zh-cn" for Chinese
            @Query("api_key") String apiKey
    );
}