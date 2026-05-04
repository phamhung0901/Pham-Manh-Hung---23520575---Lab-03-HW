package com.example.lab3_hw.ml;

import android.content.Context;
import android.graphics.Bitmap;
import androidx.annotation.NonNull;
import com.example.lab3_hw.db.AppDatabase;
import com.example.lab3_hw.model.ImageItem;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import java.util.ArrayList;
import java.util.List;

public class ImageAnalyzer {
    private final ImageLabeler labeler;
    private final AppDatabase db;

    public ImageAnalyzer(Context context) {
        labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
        db = AppDatabase.getDatabase(context);
    }

    public interface OnAnalysisFinishedListener {
        void onFinished(String resultTags);
    }

    public void analyzeImage(Bitmap bitmap, final OnAnalysisFinishedListener listener) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        labeler.process(image)
                .addOnSuccessListener(new OnSuccessListener<List<ImageLabel>>() {
                    @Override
                    public void onSuccess(List<ImageLabel> labels) {
                        List<String> resultLabels = new ArrayList<>();
                        for (int i = 0; i < Math.min(3, labels.size()); i++) {
                            resultLabels.add(labels.get(i).getText());
                        }
                        
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < resultLabels.size(); i++) {
                            sb.append(resultLabels.get(i));
                            if (i < resultLabels.size() - 1) sb.append(", ");
                        }
                        final String finalLabels = sb.toString();

                        if (listener != null) {
                            listener.onFinished(finalLabels);
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        if (listener != null) {
                            listener.onFinished("Analysis Failed");
                        }
                    }
                });
    }
}
