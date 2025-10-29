package com.example.healthassistant.data.model.search;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class SerpApiResponse {
    @SerializedName("organic_results")
    public List<OrganicResult> organicResults;
}
