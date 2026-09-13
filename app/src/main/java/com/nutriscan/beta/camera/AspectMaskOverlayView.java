package com.nutriscan.beta.camera;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class AspectMaskOverlayView extends View {

    private float aspectW = 1f;
    private float aspectH = 1f;
    private final Paint dimPaint = new Paint();
    private final Paint borderPaint = new Paint();
    private final RectF cropRect = new RectF();

    public AspectMaskOverlayView(Context context) {
        super(context);
        init();
    }

    public AspectMaskOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        dimPaint.setColor(Color.parseColor("#99000000"));
        dimPaint.setStyle(Paint.Style.FILL);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);
        setWillNotDraw(false);
    }

    public void setAspect(float w, float h) {
        this.aspectW = w;
        this.aspectH = h;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int viewWidth = getWidth();
        int viewHeight = getHeight();
        if (viewWidth == 0 || viewHeight == 0) return;

        float targetRatio = aspectW / aspectH;
        float viewRatio = (float) viewWidth / (float) viewHeight;

        float cropWidth, cropHeight;
        if (targetRatio > viewRatio) {
            cropWidth = viewWidth;
            cropHeight = cropWidth / targetRatio;
        } else {
            cropHeight = viewHeight;
            cropWidth = cropHeight * targetRatio;
        }

        float left = (viewWidth - cropWidth) / 2f;
        float top = (viewHeight - cropHeight) / 2f;
        cropRect.set(left, top, left + cropWidth, top + cropHeight);

        canvas.drawRect(0, 0, viewWidth, cropRect.top, dimPaint);
        canvas.drawRect(0, cropRect.bottom, viewWidth, viewHeight, dimPaint);
        canvas.drawRect(0, cropRect.top, cropRect.left, cropRect.bottom, dimPaint);
        canvas.drawRect(cropRect.right, cropRect.top, viewWidth, cropRect.bottom, dimPaint);

        canvas.drawRect(cropRect, borderPaint);
    }
}
