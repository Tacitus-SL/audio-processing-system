package audiosystem.pipeline;

public interface Pipeline {
    void start();

    void stop();

    boolean isRunning();

    void setOnFinished(Runnable callback);
}
