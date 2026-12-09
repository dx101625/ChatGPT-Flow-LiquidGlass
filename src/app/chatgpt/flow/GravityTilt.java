package app.chatgpt.flow;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;

/**
 * Optional, zero-permission gravity sensor listener that drives 360-degree specular rim highlights
 * when the user tilts the phone, with deadzone filtering so stationary devices use zero GPU frames.
 */
final class GravityTilt implements SensorEventListener {
    static final String PREF_KEY = "sensor_tilt";

    private SensorManager manager;
    private boolean registered;
    private boolean initialized;
    private float baseX, baseY;
    private float tiltX, tiltY;
    private long motionUntil;
    private Runnable onTiltChanged;

    void setCallback(Runnable callback) {
        this.onTiltChanged = callback;
    }

    void update(Context context, boolean enable) {
        if (!enable || context == null) {
            stop();
            return;
        }
        if (registered) return;
        try {
            SensorManager sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
            if (sm == null) return;
            Sensor sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY);
            if (sensor == null) sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (sensor == null) return;
            initialized = false;
            registered = sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME);
            if (registered) manager = sm;
        } catch (RuntimeException ignored) {
            registered = false;
        }
    }

    void stop() {
        if (registered && manager != null) {
            try {
                manager.unregisterListener(this);
            } catch (RuntimeException ignored) {
            }
        }
        registered = false;
        initialized = false;
        tiltX = 0f;
        tiltY = 0f;
        motionUntil = 0L;
    }

    boolean isActive() {
        return registered;
    }

    boolean animating(long nowUptimeMs) {
        return registered && nowUptimeMs < motionUntil;
    }

    float tiltX() {
        return registered ? tiltX : 0f;
    }

    float tiltY() {
        return registered ? tiltY : 0f;
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length < 2) return;
        float gx = event.values[0] / 9.81f;
        float gy = event.values[1] / 9.81f;
        if (!initialized) {
            baseX = gx;
            baseY = gy;
            initialized = true;
            return;
        }
        // Very slowly adapt baseline to prolonged grip changes while keeping tilt response crisp and sustained.
        baseX += (gx - baseX) * 0.003f;
        baseY += (gy - baseY) * 0.003f;
        float targetX = Math.max(-1f, Math.min(1f, (gx - baseX) * 3.4f));
        float targetY = Math.max(-1f, Math.min(1f, (gy - baseY) * 3.4f));
        float nextX = tiltX + (targetX - tiltX) * 0.34f;
        float nextY = tiltY + (targetY - tiltY) * 0.34f;
        float delta = (float) Math.hypot(nextX - tiltX, nextY - tiltY);
        if (delta > 0.010f) {
            tiltX = nextX;
            tiltY = nextY;
            motionUntil = SystemClock.uptimeMillis() + 220;
            if (onTiltChanged != null) onTiltChanged.run();
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
