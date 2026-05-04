package com.example.lab3_hw.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import com.google.gson.annotations.SerializedName;

@Entity(tableName = "image_cache")
public class ImageItem {
    @PrimaryKey
    @SerializedName("id")
    private long id;

    @SerializedName("webformatURL")
    private String imageUrl;

    @SerializedName("tags")
    private String tags;

    // Field for ML Labels (Stored in Room)
    private String mlLabels;

    // GSON requires no-arg constructor
    public ImageItem() {
    }

    public ImageItem(long id, String imageUrl, String tags) {
        this.id = id;
        this.imageUrl = imageUrl;
        this.tags = tags;
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getMlLabels() { return mlLabels; }
    public void setMlLabels(String mlLabels) { this.mlLabels = mlLabels; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ImageItem imageItem = (ImageItem) o;
        return id == imageItem.id;
    }
}
