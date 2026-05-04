package com.example.lab3_hw.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.lab3_hw.model.ImageItem;

@Dao
public interface ImageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertImage(ImageItem item);

    @Query("SELECT * FROM image_cache WHERE id = :imageId")
    ImageItem getImageById(long imageId);

    @Query("SELECT * FROM image_cache WHERE id = :imageId")
    LiveData<ImageItem> getImageByIdLiveData(long imageId);
}
