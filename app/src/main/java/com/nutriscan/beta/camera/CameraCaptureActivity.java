package com.nutriscan.beta.camera;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.MeteringRectangle;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Size;
import android.util.SparseIntArray;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.nutriscan.beta.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public class CameraCaptureActivity extends Activity {

    public static final String EXTRA_IMAGE_PATH = "image_path";

    // formula standar dari dokumentasi resmi camera2 buat hitung rotasi jpeg
    private static final SparseIntArray ORIENTATIONS = new SparseIntArray();

    static {
        ORIENTATIONS.append(Surface.ROTATION_0, 90);
        ORIENTATIONS.append(Surface.ROTATION_90, 0);
        ORIENTATIONS.append(Surface.ROTATION_180, 270);
        ORIENTATIONS.append(Surface.ROTATION_270, 180);
    }

    private TextureView textureView;
    private AspectMaskOverlayView aspectMask;
    private View btnClose;
    private View btnShutter;
    private TextView btnRatio1x1;
    private TextView btnRatio16x9;
    private TextView btnFlash;
    private View confirmOverlay;
    private ImageView confirmImage;
    private View btnRetake;
    private View btnConfirm;

    private CameraManager cameraManager;
    private String cameraId;
    private CameraDevice cameraDevice;
    private CameraCaptureSession captureSession;
    private CaptureRequest.Builder previewRequestBuilder;
    private ImageReader imageReader;
    private Size previewSize;
    private int sensorOrientation;

    private HandlerThread backgroundThread;
    private Handler backgroundHandler;

    private float aspectW = 1f;
    private float aspectH = 1f;
    private Bitmap pendingBitmap;

    private boolean flashOn = false;
    private boolean flashAvailable = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_camera_capture);

        textureView = (TextureView) findViewById(R.id.texturePreview);
        aspectMask = (AspectMaskOverlayView) findViewById(R.id.aspectMask);
        btnClose = findViewById(R.id.btnClose);
        btnShutter = findViewById(R.id.btnShutter);
        btnRatio1x1 = (TextView) findViewById(R.id.btnRatio1x1);
        btnRatio16x9 = (TextView) findViewById(R.id.btnRatio16x9);
        btnFlash = (TextView) findViewById(R.id.btnFlash);
        confirmOverlay = findViewById(R.id.confirmOverlay);
        confirmImage = (ImageView) findViewById(R.id.confirmImage);
        btnRetake = findViewById(R.id.btnRetake);
        btnConfirm = findViewById(R.id.btnConfirm);

        aspectMask.setAspect(aspectW, aspectH);

        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setResult(RESULT_CANCELED);
                finish();
            }
        });

        btnRatio1x1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectAspect(1f, 1f);
            }
        });

        btnRatio16x9.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectAspect(9f, 16f);
            }
        });

        btnShutter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                captureStillPicture();
            }
        });

        btnRetake.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pendingBitmap != null) {
                    pendingBitmap.recycle();
                    pendingBitmap = null;
                }
                confirmOverlay.setVisibility(View.GONE);
            }
        });

        btnConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAndReturn();
            }
        });

        btnFlash.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleFlash();
            }
        });

        textureView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    handleTapToFocus(event.getX(), event.getY());
                }
                return true;
            }
        });

        updateRatioButtons();
        updateFlashButtonUi();
    }

    private void toggleFlash() {
        if (!flashAvailable) {
            Toast.makeText(this, "Kamera ini tidak punya flash", Toast.LENGTH_SHORT).show();
            return;
        }
        flashOn = !flashOn;
        updateFlashButtonUi();
        applyFlashToRepeatingRequest();
    }

    private void updateFlashButtonUi() {
        btnFlash.setBackgroundResource(flashOn ? R.drawable.circle_accent : R.drawable.circle_dark);
        btnFlash.setAlpha(flashAvailable ? 1f : 0.4f);
    }

    private void selectAspect(float w, float h) {
        aspectW = w;
        aspectH = h;
        aspectMask.setAspect(w, h);
        updateRatioButtons();
    }

    private void updateRatioButtons() {
        boolean isSquare = aspectW == 1f && aspectH == 1f;
        btnRatio1x1.setBackgroundResource(isSquare ? R.drawable.pill_selected : R.drawable.pill_unselected);
        btnRatio16x9.setBackgroundResource(isSquare ? R.drawable.pill_unselected : R.drawable.pill_selected);
    }

    @Override
    protected void onResume() {
        super.onResume();
        startBackgroundThread();
        if (textureView.isAvailable()) {
            openCamera();
        } else {
            textureView.setSurfaceTextureListener(surfaceTextureListener);
        }
    }

    @Override
    protected void onPause() {
        closeCamera();
        stopBackgroundThread();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (confirmOverlay.getVisibility() == View.VISIBLE) {
            btnRetake.performClick();
            return;
        }
        setResult(RESULT_CANCELED);
        super.onBackPressed();
    }

    private final TextureView.SurfaceTextureListener surfaceTextureListener = new TextureView.SurfaceTextureListener() {
        @Override
        public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
            openCamera();
        }

        @Override
        public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
        }

        @Override
        public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
            return true;
        }

        @Override
        public void onSurfaceTextureUpdated(SurfaceTexture surface) {
        }
    };

    private void startBackgroundThread() {
        backgroundThread = new HandlerThread("CameraBackground");
        backgroundThread.start();
        backgroundHandler = new Handler(backgroundThread.getLooper());
    }

    private void stopBackgroundThread() {
        if (backgroundThread != null) {
            backgroundThread.quitSafely();
            try {
                backgroundThread.join();
            } catch (InterruptedException e) {
                // abaikan, activity lagi ditutup jg
            }
            backgroundThread = null;
            backgroundHandler = null;
        }
    }

    private void openCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Izin kamera belum diberikan", Toast.LENGTH_SHORT).show();
            setResult(RESULT_CANCELED);
            finish();
            return;
        }

        cameraManager = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            cameraId = findBackCameraId();
            if (cameraId == null) {
                Toast.makeText(this, "Kamera belakang tidak ditemukan", Toast.LENGTH_SHORT).show();
                setResult(RESULT_CANCELED);
                finish();
                return;
            }

            CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(cameraId);
            StreamConfigurationMap map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Integer orientationChar = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
            sensorOrientation = orientationChar != null ? orientationChar : 90;

            Boolean flashAvailableChar = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            flashAvailable = flashAvailableChar != null && flashAvailableChar;
            updateFlashButtonUi();

            // resolusi jepretan dipilih setinggi yg didukung device, bukan
            // dipatok ke 1 angka tetap yg belum tentu ada di semua device
            Size captureSize = chooseLargestSize(map.getOutputSizes(ImageFormat.JPEG));
            previewSize = chooseSize(map.getOutputSizes(SurfaceTexture.class));

            imageReader = ImageReader.newInstance(captureSize.getWidth(), captureSize.getHeight(), ImageFormat.JPEG, 2);
            imageReader.setOnImageAvailableListener(onImageAvailableListener, backgroundHandler);

            cameraManager.openCamera(cameraId, cameraStateCallback, backgroundHandler);
        } catch (CameraAccessException e) {
            Toast.makeText(this, "Gagal membuka kamera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            setResult(RESULT_CANCELED);
            finish();
        } catch (SecurityException e) {
            Toast.makeText(this, "Izin kamera ditolak", Toast.LENGTH_SHORT).show();
            setResult(RESULT_CANCELED);
            finish();
        }
    }

    private String findBackCameraId() throws CameraAccessException {
        for (String id : cameraManager.getCameraIdList()) {
            CameraCharacteristics chars = cameraManager.getCameraCharacteristics(id);
            Integer facing = chars.get(CameraCharacteristics.LENS_FACING);
            if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                return id;
            }
        }
        return null;
    }

    // khusus PREVIEW: pilih ukuran yg luasnya paling deket ke ~1280x960, biar
    // preview di TextureView gak berat di device spek rendah. gak dipake buat
    // ukuran hasil jepretan (itu pake chooseLargestSize di bawah)
    private Size chooseSize(Size[] choices) {
        Size best = choices[0];
        int targetArea = 1280 * 960;
        int bestDiff = Integer.MAX_VALUE;
        for (int i = 0; i < choices.length; i++) {
            Size s = choices[i];
            int diff = Math.abs((s.getWidth() * s.getHeight()) - targetArea);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = s;
            }
        }
        return best;
    }

    // khusus JEPRETAN: pilih resolusi tertinggi yg didukung kamera device ini,
    // biar hasil foto gak dipatok rendah padahal kameranya sanggup lebih tinggi
    private Size chooseLargestSize(Size[] choices) {
        Size best = choices[0];
        long bestArea = (long) best.getWidth() * best.getHeight();
        for (int i = 1; i < choices.length; i++) {
            Size s = choices[i];
            long area = (long) s.getWidth() * s.getHeight();
            if (area > bestArea) {
                bestArea = area;
                best = s;
            }
        }
        return best;
    }

    private final CameraDevice.StateCallback cameraStateCallback = new CameraDevice.StateCallback() {
        @Override
        public void onOpened(CameraDevice camera) {
            cameraDevice = camera;
            createPreviewSession();
        }

        @Override
        public void onDisconnected(CameraDevice camera) {
            camera.close();
            cameraDevice = null;
        }

        @Override
        public void onError(CameraDevice camera, int error) {
            camera.close();
            cameraDevice = null;
        }
    };

    private void createPreviewSession() {
        try {
            SurfaceTexture surfaceTexture = textureView.getSurfaceTexture();
            surfaceTexture.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
            Surface previewSurface = new Surface(surfaceTexture);

            previewRequestBuilder = cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            previewRequestBuilder.addTarget(previewSurface);

            List<Surface> surfaces = new ArrayList<Surface>();
            surfaces.add(previewSurface);
            surfaces.add(imageReader.getSurface());

            cameraDevice.createCaptureSession(surfaces, new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(CameraCaptureSession session) {
                    captureSession = session;
                    try {
                        previewRequestBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                        previewRequestBuilder.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO);
                        applyFlashToBuilder(previewRequestBuilder);
                        captureSession.setRepeatingRequest(previewRequestBuilder.build(), null, backgroundHandler);
                    } catch (CameraAccessException e) {
                        // preview gak jalan, biarin user tutup & buka lagi kalau kejadian
                    }
                }

                @Override
                public void onConfigureFailed(CameraCaptureSession session) {
                    Toast.makeText(CameraCaptureActivity.this, "Gagal menyiapkan preview kamera", Toast.LENGTH_SHORT).show();
                }
            }, backgroundHandler);
        } catch (CameraAccessException e) {
            Toast.makeText(this, "Gagal memulai preview: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void captureStillPicture() {
        if (cameraDevice == null || captureSession == null) return;
        try {
            CaptureRequest.Builder stillBuilder = cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            stillBuilder.addTarget(imageReader.getSurface());
            stillBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            stillBuilder.set(CaptureRequest.JPEG_ORIENTATION, computeJpegOrientation());
            applyFlashToBuilder(stillBuilder);

            captureSession.capture(stillBuilder.build(), new CameraCaptureSession.CaptureCallback() {
            }, backgroundHandler);
        } catch (CameraAccessException e) {
            Toast.makeText(this, "Gagal mengambil foto: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private int computeJpegOrientation() {
        int deviceRotation = getWindowManager().getDefaultDisplay().getRotation();
        int deviceDegrees = ORIENTATIONS.get(deviceRotation);
        return (sensorOrientation + deviceDegrees + 270) % 360;
    }

    // dipasang ke preview request & still capture request biar keduanya
    // konsisten pake state flash yg sama (on/off) sesuai pilihan user
    private void applyFlashToBuilder(CaptureRequest.Builder builder) {
        if (!flashAvailable) return;
        builder.set(CaptureRequest.FLASH_MODE, flashOn ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF);
    }

    private void applyFlashToRepeatingRequest() {
        if (cameraDevice == null || captureSession == null || previewRequestBuilder == null) return;
        try {
            applyFlashToBuilder(previewRequestBuilder);
            captureSession.setRepeatingRequest(previewRequestBuilder.build(), afTriggerCallback, backgroundHandler);
        } catch (CameraAccessException e) {
            // preview gak keupdate, gapapa - state flash tetep kepake pas jepret
        }
    }

    // tap di area preview -> minta kamera fokus ke titik itu (kalau device
    // support metering region buat AF)
    private void handleTapToFocus(float x, float y) {
        if (cameraDevice == null || captureSession == null || previewRequestBuilder == null || cameraId == null) return;
        try {
            CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(cameraId);
            Integer maxAfRegions = characteristics.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF);
            if (maxAfRegions == null || maxAfRegions < 1) return;

            Rect sensorArraySize = characteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
            if (sensorArraySize == null) return;

            int viewWidth = textureView.getWidth();
            int viewHeight = textureView.getHeight();
            if (viewWidth == 0 || viewHeight == 0) return;

            int areaSize = Math.min(sensorArraySize.width(), sensorArraySize.height()) / 8;
            if (areaSize < 1) areaSize = 1;

            int centerX = (int) ((x / viewWidth) * sensorArraySize.width());
            int centerY = (int) ((y / viewHeight) * sensorArraySize.height());

            int left = clamp(centerX - areaSize / 2, 0, sensorArraySize.width() - areaSize);
            int top = clamp(centerY - areaSize / 2, 0, sensorArraySize.height() - areaSize);
            MeteringRectangle focusArea = new MeteringRectangle(left, top, areaSize, areaSize, MeteringRectangle.METERING_WEIGHT_MAX - 1);

            previewRequestBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO);
            previewRequestBuilder.set(CaptureRequest.CONTROL_AF_REGIONS, new MeteringRectangle[]{focusArea});
            previewRequestBuilder.set(CaptureRequest.CONTROL_AE_REGIONS, new MeteringRectangle[]{focusArea});
            previewRequestBuilder.set(CaptureRequest.CONTROL_AF_TRIGGER, CameraMetadata.CONTROL_AF_TRIGGER_START);
            applyFlashToBuilder(previewRequestBuilder);

            captureSession.setRepeatingRequest(previewRequestBuilder.build(), afTriggerCallback, backgroundHandler);
        } catch (CameraAccessException e) {
            // tap-to-focus emang cuma nice-to-have, biarin preview lanjut jalan normal
        }
    }

    // abis AF ketrigger dari tap-to-focus & udah lock (fokus atau nggak),
    // balikin lagi ke mode continuous biar preview gak "kebeku" fokusnya selamanya
    private final CameraCaptureSession.CaptureCallback afTriggerCallback = new CameraCaptureSession.CaptureCallback() {
        @Override
        public void onCaptureCompleted(CameraCaptureSession session, CaptureRequest request, TotalCaptureResult result) {
            Integer afState = result.get(CaptureResult.CONTROL_AF_STATE);
            if (afState != null && (afState == CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED
                    || afState == CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED)) {
                resetToContinuousFocus();
            }
        }
    };

    private void resetToContinuousFocus() {
        if (cameraDevice == null || captureSession == null || previewRequestBuilder == null) return;
        try {
            previewRequestBuilder.set(CaptureRequest.CONTROL_AF_TRIGGER, CameraMetadata.CONTROL_AF_TRIGGER_IDLE);
            previewRequestBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            applyFlashToBuilder(previewRequestBuilder);
            captureSession.setRepeatingRequest(previewRequestBuilder.build(), null, backgroundHandler);
        } catch (CameraAccessException e) {
            // abaikan, biar preview lanjut pake state fokus yg lama
        }
    }

    private static int clamp(int value, int min, int max) {
        if (max < min) return min;
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

    private final ImageReader.OnImageAvailableListener onImageAvailableListener = new ImageReader.OnImageAvailableListener() {
        @Override
        public void onImageAvailable(ImageReader reader) {
            Image image = null;
            try {
                image = reader.acquireLatestImage();
                if (image == null) return;

                ByteBuffer buffer = image.getPlanes()[0].getBuffer();
                byte[] bytes = new byte[buffer.remaining()];
                buffer.get(bytes);

                Bitmap fullBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                final Bitmap cropped = cropToAspect(fullBitmap, aspectW, aspectH);
                if (fullBitmap != cropped) {
                    fullBitmap.recycle();
                }

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        showConfirm(cropped);
                    }
                });
            } finally {
                if (image != null) image.close();
            }
        }
    };

    // crop tengah bitmap hasil jepretan biar rasionya sesuai yg dipilih user
    // (rumus sama kayak AspectMaskOverlayView biar konsisten sama preview)
    private Bitmap cropToAspect(Bitmap src, float wRatio, float hRatio) {
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        float targetRatio = wRatio / hRatio;
        float srcRatio = (float) srcW / (float) srcH;

        int cropW, cropH;
        if (targetRatio > srcRatio) {
            cropW = srcW;
            cropH = Math.round(cropW / targetRatio);
        } else {
            cropH = srcH;
            cropW = Math.round(cropH * targetRatio);
        }
        int x = (srcW - cropW) / 2;
        int y = (srcH - cropH) / 2;
        if (cropW <= 0 || cropH <= 0 || x < 0 || y < 0) return src;
        return Bitmap.createBitmap(src, x, y, cropW, cropH);
    }

    private void showConfirm(Bitmap bitmap) {
        pendingBitmap = bitmap;
        confirmImage.setImageBitmap(bitmap);
        confirmOverlay.setVisibility(View.VISIBLE);
    }

    private void confirmAndReturn() {
        if (pendingBitmap == null) return;
        try {
            File dir = new File(getFilesDir(), "scanned_images");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "camera_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream out = new FileOutputStream(file);
            try {
                pendingBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            } finally {
                out.close();
            }

            Intent result = new Intent();
            result.putExtra(EXTRA_IMAGE_PATH, file.getAbsolutePath());
            setResult(RESULT_OK, result);
            finish();
        } catch (IOException e) {
            Toast.makeText(this, "Gagal menyimpan foto: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void closeCamera() {
        if (captureSession != null) {
            captureSession.close();
            captureSession = null;
        }
        if (cameraDevice != null) {
            cameraDevice.close();
            cameraDevice = null;
        }
        if (imageReader != null) {
            imageReader.close();
            imageReader = null;
        }
        if (pendingBitmap != null && (confirmOverlay == null || confirmOverlay.getVisibility() != View.VISIBLE)) {
            pendingBitmap.recycle();
            pendingBitmap = null;
        }
    }
}
