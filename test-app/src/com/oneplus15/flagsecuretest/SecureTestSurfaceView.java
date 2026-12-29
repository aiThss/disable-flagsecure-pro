package com.oneplus15.flagsecuretest;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public class SecureTestSurfaceView extends SurfaceView implements SurfaceHolder.Callback {
    private boolean secureEnabled;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SecureTestSurfaceView(Context context, boolean secure) {
        super(context);
        this.secureEnabled = secure;
        setSecure(secure);
        setZOrderOnTop(false);
        getHolder().addCallback(this);
    }

    public boolean isSecureEnabled() {
        return secureEnabled;
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        drawPattern(holder);
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        drawPattern(holder);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
    }

    public void redraw() {
        SurfaceHolder holder = getHolder();
        if (holder != null && holder.getSurface() != null && holder.getSurface().isValid()) {
            drawPattern(holder);
        }
    }

    private void drawPattern(SurfaceHolder holder) {
        Canvas c = null;
        try {
            c = holder.lockCanvas();
            if (c == null) return;
            int w = c.getWidth();
            int h = c.getHeight();
            // Vivid 4-quadrant high-contrast pattern to verify non-black capture
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.rgb(0, 188, 212)); // Cyan
            c.drawRect(0, 0, w / 2f, h / 2f, paint);
            paint.setColor(Color.rgb(233, 30, 99)); // Magenta/Pink
            c.drawRect(w / 2f, 0, w, h / 2f, paint);
            paint.setColor(Color.rgb(255, 193, 7)); // Amber
            c.drawRect(0, h / 2f, w / 2f, h, paint);
            paint.setColor(Color.rgb(76, 175, 80)); // Green
            c.drawRect(w / 2f, h / 2f, w, h, paint);

            // Center badge
            paint.setColor(Color.argb(210, 15, 23, 42));
            c.drawRect(w * 0.08f, h * 0.25f, w * 0.92f, h * 0.75f, paint);

            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(Math.max(32f, h * 0.16f));
            c.drawText(secureEnabled ? "SurfaceView.setSecure(TRUE)" : "SurfaceView.setSecure(FALSE)", w / 2f, h * 0.48f, paint);
            paint.setColor(Color.rgb(129, 230, 217));
            paint.setTextSize(Math.max(24f, h * 0.11f));
            c.drawText("VISIBLE = BYPASS WORKING | BLACK = BLOCKED", w / 2f, h * 0.65f, paint);
        } finally {
            if (c != null) {
                holder.unlockCanvasAndPost(c);
            }
        }
    }
}
