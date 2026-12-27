package com.panoti.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseDetection;
import com.google.mlkit.vision.pose.PoseDetector;
import com.google.mlkit.vision.pose.PoseLandmark;
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FitnessChallengeActivity extends AppCompatActivity {
    public static final String EXTRA_POWER_UP = "panoti_power_up";
    private static final int CAMERA_REQUEST = 701;
    private static final int TARGET_REPS = 5;
    private static final String TAG = "PanotiFitness";

    private PreviewView previewView;
    private TextView countView;
    private TextView statusView;
    private TextView instructionView;
    private TextView finishButton;
    private TextView squatButton;
    private TextView pushupButton;
    private PoseDetector poseDetector;
    private ExecutorService cameraExecutor;
    private String exercise = "SQUAT";
    private int reps = 0;
    private boolean reachedBottom = false;
    private volatile boolean processing = false;
    private long lastRepAt = 0L;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    @androidx.camera.core.ExperimentalGetImage
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF090B12);
        getWindow().setNavigationBarColor(0xFF090B12);
        cameraExecutor = Executors.newSingleThreadExecutor();
        PoseDetectorOptions options = new PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
                .build();
        poseDetector = PoseDetection.getClient(options);
        buildScreen();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST);
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF090B12);
        root.setPadding(dp(18), dp(16), dp(18), dp(18));

        TextView back = label("CAMPUS QUAD", 11, 0xFFC8FF45, true);Icons.start(back, R.drawable.ic_arrow_back, 0xFFC8FF45, 16);
        root.addView(back);
        back.setOnClickListener(v -> finish());

        TextView title = label("POWER-UP LAB", 28, Color.WHITE, true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(16);
        root.addView(title, titleParams);
        instructionView = label("Complete 5 clean reps to earn an in-game advantage.", 12, 0xFF929BAD, false);
        LinearLayout.LayoutParams instructionParams = new LinearLayout.LayoutParams(-1, -2);
        instructionParams.topMargin = dp(4);
        root.addView(instructionView, instructionParams);

        LinearLayout modes = new LinearLayout(this);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams modesParams = new LinearLayout.LayoutParams(-1, dp(44));
        modesParams.topMargin = dp(16);
        root.addView(modes, modesParams);
        squatButton = label("SQUATS", 11, Color.BLACK, true);
        pushupButton = label("PUSH-UPS", 11, Color.WHITE, true);
        squatButton.setGravity(Gravity.CENTER);
        pushupButton.setGravity(Gravity.CENTER);
        modes.addView(squatButton, new LinearLayout.LayoutParams(0, -1, 1));
        modes.addView(pushupButton, new LinearLayout.LayoutParams(0, -1, 1));
        squatButton.setOnClickListener(v -> setExercise("SQUAT"));
        pushupButton.setOnClickListener(v -> setExercise("PUSHUP"));

        FrameLayout cameraFrame = new FrameLayout(this);
        cameraFrame.setBackgroundColor(0xFF171E2B);
        LinearLayout.LayoutParams cameraParams = new LinearLayout.LayoutParams(-1, 0, 1);
        cameraParams.topMargin = dp(14);
        cameraParams.bottomMargin = dp(14);
        root.addView(cameraFrame, cameraParams);
        previewView = new PreviewView(this);
        previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        cameraFrame.addView(previewView, new FrameLayout.LayoutParams(-1, -1));
        TextView cameraHint = label("KEEP YOUR FULL BODY IN FRAME", 10, Color.WHITE, true);
        cameraHint.setGravity(Gravity.CENTER);
        cameraHint.setBackgroundColor(0x88090B12);
        FrameLayout.LayoutParams hintParams = new FrameLayout.LayoutParams(-1, dp(36), Gravity.BOTTOM);
        cameraFrame.addView(cameraHint, hintParams);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(stats);
        LinearLayout countPanel = new LinearLayout(this);
        countPanel.setOrientation(LinearLayout.VERTICAL);
        countPanel.setBackground(round(0xFF171E2B, 18));
        countPanel.setPadding(dp(16), dp(10), dp(16), dp(10));
        stats.addView(countPanel, new LinearLayout.LayoutParams(0, dp(76), 1));
        countView = label("0 / 5", 25, 0xFFC8FF45, true);
        countPanel.addView(countView);
        statusView = label("WAITING FOR POSE", 9, 0xFF929BAD, true);
        countPanel.addView(statusView);
        finishButton = label("CLAIM POWER-UP", 11, Color.BLACK, true);
        finishButton.setGravity(Gravity.CENTER);
        finishButton.setBackground(round(0xFFC8FF45, 14));
        finishButton.setAlpha(0.4f);
        LinearLayout.LayoutParams finishParams = new LinearLayout.LayoutParams(0, dp(76), 1);
        finishParams.leftMargin = dp(10);
        stats.addView(finishButton, finishParams);
        finishButton.setOnClickListener(v -> claimPowerUp());

        TextView safety = label("Use a clear, safe space. Stop if you feel pain or dizziness.", 10, 0xFF929BAD, false);
        safety.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams safetyParams = new LinearLayout.LayoutParams(-1, -2);
        safetyParams.topMargin = dp(12);
        root.addView(safety, safetyParams);
        setContentView(root);
        updateModeButtons();
    }

    private TextView label(String value, int size, int tint, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(tint);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private android.graphics.drawable.GradientDrawable round(int color, int radius) {
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private void setExercise(String value) {
        exercise = value;
        reps = 0;
        reachedBottom = false;
        lastRepAt = 0L;
        updateCounter();
        updateModeButtons();
        statusView.setText("GET INTO POSITION");
    }

    private void updateModeButtons() {
        squatButton.setBackground(round("SQUAT".equals(exercise) ? 0xFFC8FF45 : 0xFF171E2B, 12));
        squatButton.setTextColor("SQUAT".equals(exercise) ? Color.BLACK : Color.WHITE);
        pushupButton.setBackground(round("PUSHUP".equals(exercise) ? 0xFFC8FF45 : 0xFF171E2B, 12));
        pushupButton.setTextColor("PUSHUP".equals(exercise) ? Color.BLACK : Color.WHITE);
    }

    @androidx.camera.core.ExperimentalGetImage
    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(cameraExecutor, imageProxy -> {
                    if (processing) {
                        imageProxy.close();
                        return;
                    }
                    android.media.Image mediaImage = imageProxy.getImage();
                    if (mediaImage == null) {
                        imageProxy.close();
                        return;
                    }
                    processing = true;
                    InputImage input = InputImage.fromMediaImage(mediaImage,
                            imageProxy.getImageInfo().getRotationDegrees());
                    poseDetector.process(input)
                            .addOnSuccessListener(this, this::evaluatePose)
                            .addOnFailureListener(this, error ->
                                    Log.w(TAG, "Pose detection frame failed", error))
                            .addOnCompleteListener(task -> {
                                processing = false;
                                imageProxy.close();
                            });
                });
                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis);
                statusView.setText("CAMERA READY · STEP INTO FRAME");
            } catch (Exception error) {
                Log.e(TAG, "Unable to start camera", error);
                statusView.setText("CAMERA UNAVAILABLE");
                Toast.makeText(this, "Could not start the camera. Check camera permission.", Toast.LENGTH_LONG).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void evaluatePose(Pose pose) {
        PoseLandmark a;
        PoseLandmark b;
        PoseLandmark c;
        if ("SQUAT".equals(exercise)) {
            a = visible(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP);
            b = visible(pose, PoseLandmark.LEFT_KNEE, PoseLandmark.RIGHT_KNEE);
            c = visible(pose, PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE);
        } else {
            a = visible(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER);
            b = visible(pose, PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW);
            c = visible(pose, PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST);
        }
        if (a == null || b == null || c == null) {
            statusView.setText("MOVE BACK · SHOW YOUR FULL BODY");
            return;
        }
        double angle = angle(a, b, c);
        double low = "SQUAT".equals(exercise) ? 105.0 : 95.0;
        double high = "SQUAT".equals(exercise) ? 155.0 : 155.0;
        if (angle < low) {
            reachedBottom = true;
            statusView.setText("GOOD FORM · COME BACK UP");
        } else if (angle > high) {
            if (reachedBottom && System.currentTimeMillis() - lastRepAt > 650L) {
                reps++;
                lastRepAt = System.currentTimeMillis();
                reachedBottom = false;
                updateCounter();
            }
            statusView.setText(reps >= TARGET_REPS ? "CHALLENGE COMPLETE" : "NICE · LOWER WITH CONTROL");
        }
    }

    private PoseLandmark visible(Pose pose, int first, int second) {
        PoseLandmark point = pose.getPoseLandmark(first);
        if (point != null && point.getInFrameLikelihood() >= 0.55f) return point;
        point = pose.getPoseLandmark(second);
        return point != null && point.getInFrameLikelihood() >= 0.55f ? point : null;
    }

    private double angle(PoseLandmark first, PoseLandmark middle, PoseLandmark last) {
        double radians = Math.atan2(last.getPosition().y - middle.getPosition().y,
                last.getPosition().x - middle.getPosition().x)
                - Math.atan2(first.getPosition().y - middle.getPosition().y,
                first.getPosition().x - middle.getPosition().x);
        double degrees = Math.abs(Math.toDegrees(radians));
        return degrees > 180.0 ? 360.0 - degrees : degrees;
    }

    private void updateCounter() {
        countView.setText(reps + " / " + TARGET_REPS);
        if (reps >= TARGET_REPS) {
            finishButton.setAlpha(1f);
            finishButton.setText("CLAIM POWER-UP");
            statusView.setText("CHALLENGE COMPLETE");
        } else {
            finishButton.setAlpha(0.4f);
        }
    }

    private void claimPowerUp() {
        if (reps < TARGET_REPS) {
            Toast.makeText(this, "Complete all 5 reps first.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent result = new Intent();
        result.putExtra(EXTRA_POWER_UP, "SQUAT".equals(exercise) ? "TURBO_ROLL" : "SHIELD");
        setResult(RESULT_OK, result);
        finish();
    }

    @Override
    @androidx.camera.core.ExperimentalGetImage
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                statusView.setText("CAMERA PERMISSION REQUIRED");
                Toast.makeText(this, "Allow camera access to count exercise reps.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (poseDetector != null) poseDetector.close();
    }
}
