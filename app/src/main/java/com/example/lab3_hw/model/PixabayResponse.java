package com.example.lab3_hw.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class PixabayResponse {
    @SerializedName("hits")
    private List<ImageItem> images;
    public List<ImageItem> getImages() { return images; }
}
