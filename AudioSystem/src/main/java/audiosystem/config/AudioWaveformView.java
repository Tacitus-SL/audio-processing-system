package audiosystem.config;

import audiosystem.channel.ObservableChannel;
import audiosystem.pin.DataPin;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class AudioWaveformView extends Canvas implements DataPin {

    private static final Color COLOR_BG        = Color.web("#0d0d1a");
    private static final Color COLOR_GRID      = Color.web("#1a1a3a");
    private static final Color COLOR_CENTER    = Color.web("#2a2a4a");
    private static final Color COLOR_WAVE_TOP  = Color.web("#22d3ee");
    private static final Color COLOR_WAVE_BOT  = Color.web("#7c3aed");
    private static final Color COLOR_IDLE_LINE = Color.web("#334155");
    private static final Color COLOR_LABEL     = Color.web("#475569");

    private ObservableChannel channel;
    private final AnimationTimer timer;
    private long lastDrawTime = 0;
    private static final long MIN_FRAME_INTERVAL = 66_666_667L;

    private static final int HISTORY_SAMPLES = 4096;
    private final short[] history = new short[HISTORY_SAMPLES];
    private int writePos = 0;
    private boolean hasData = false;
    private final Object lock = new Object();

    public AudioWaveformView(double width, double height, ObservableChannel channel) {
        super(width, height);
        setChannel(channel);

        this.timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (now - lastDrawTime >= MIN_FRAME_INTERVAL) {
                    draw();
                    lastDrawTime = now;
                }
            }
        };
        this.timer.start();
    }

    public void setChannel(ObservableChannel newChannel) {
        if (this.channel != null) {
            this.channel.unsubscribe(this);
        }
        this.channel = newChannel;
        if (this.channel != null) {
            this.channel.subscribe(this);
        }
    }

    public void stop() {
        timer.stop();
        if (channel != null) {
            channel.unsubscribe(this);
        }
    }

    @Override
    public void notifyDataAvailable() {
        byte[] data = channel.getLastData();
        if (data == null || data.length < 2) return;

        int numSamples = data.length / 2;
        short[] incoming = new short[numSamples];
        ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(incoming);

        synchronized (lock) {
            for (short s : incoming) {
                history[writePos] = s;
                writePos = (writePos + 1) % HISTORY_SAMPLES;
            }
            hasData = true;
        }
    }

    @Override
    public boolean isResizable() {
        return true;
    }

    @Override
    public double prefWidth(double height) {
        return getWidth();
    }

    @Override
    public double prefHeight(double width) {
        return getHeight();
    }

    private void draw() {
        GraphicsContext gc = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) return;

        double centerY = h / 2.0;

        gc.setFill(COLOR_BG);
        gc.fillRect(0, 0, w, h);

        gc.setStroke(COLOR_GRID);
        gc.setLineWidth(0.5);
        int hLines = 6;
        for (int i = 1; i < hLines; i++) {
            double y = h * i / hLines;
            gc.strokeLine(0, y, w, y);
        }

        int vLines = 10;
        for (int i = 1; i < vLines; i++) {
            double x = w * i / vLines;
            gc.strokeLine(x, 0, x, h);
        }

        gc.setStroke(COLOR_CENTER);
        gc.setLineWidth(1.0);
        gc.strokeLine(0, centerY, w, centerY);

        gc.setFill(COLOR_LABEL);
        gc.setFont(javafx.scene.text.Font.font("Monospace", 9));
        gc.fillText("+1.0", 4, 12);
        gc.fillText(" 0.0", 4, centerY - 2);
        gc.fillText("-1.0", 4, h - 4);

        short[] snapshot;
        boolean hasSnapshot;
        synchronized (lock) {
            hasSnapshot = hasData;
            snapshot = new short[HISTORY_SAMPLES];
            for (int i = 0; i < HISTORY_SAMPLES; i++) {
                snapshot[i] = history[(writePos + i) % HISTORY_SAMPLES];
            }
        }

        if (!hasSnapshot) {
            return;
        }

        int drawSamples = (int) w;
        int step = Math.max(1, HISTORY_SAMPLES / drawSamples);

        LinearGradient gradient = new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, COLOR_WAVE_TOP),
                new Stop(1.0, COLOR_WAVE_BOT));

        gc.setStroke(gradient);
        gc.setLineWidth(1.5);
        gc.beginPath();

        double amplitudeScale = (h * 0.45) / 32768.0;

        for (int i = 0; i < drawSamples; i++) {
            int sampleIdx = (int) ((long) i * HISTORY_SAMPLES / drawSamples);
            double x = i;
            double y = centerY - snapshot[sampleIdx] * amplitudeScale;
            if (i == 0) gc.moveTo(x, y);
            else gc.lineTo(x, y);
        }
        gc.stroke();

        gc.setGlobalAlpha(0.08);
        gc.setFill(COLOR_WAVE_TOP);
        gc.beginPath();
        gc.moveTo(0, centerY);
        for (int i = 0; i < drawSamples; i++) {
            int sampleIdx = (int) ((long) i * HISTORY_SAMPLES / drawSamples);
            gc.lineTo(i, centerY - snapshot[sampleIdx] * amplitudeScale);
        }
        gc.lineTo(w, centerY);
        gc.closePath();
        gc.fill();
        gc.setGlobalAlpha(1.0);
    }
}
