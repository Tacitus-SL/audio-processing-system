package audiosystem.channel;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class Channel {

    private BlockingQueue<byte[]> audioDataBuffer;

    private Map<String, BlockingQueue<Object>> subchannels;

    public Channel(int bufferSize) {
        this.audioDataBuffer = new ArrayBlockingQueue<>(bufferSize);
        this.subchannels = new HashMap<>();
    }

    public void addAudioData(byte[] data) throws InterruptedException {
        audioDataBuffer.offer(data, 2, java.util.concurrent.TimeUnit.SECONDS);
    }

    public byte[] takeAudioData() throws InterruptedException {
        return audioDataBuffer.take();
    }

    public void addSubchannel(String key, int bufferSize) {
        subchannels.put(key, new ArrayBlockingQueue<>(bufferSize));
    }

    public void addSubchannelData(String key, Object data) throws InterruptedException {
        BlockingQueue<Object> subchannel = subchannels.get(key);
        if (subchannel == null) {
            throw new IllegalArgumentException("Subchannel with key " + key + " does not exist.");
        }
        subchannel.put(data);
    }

    public Object takeSubchannelData(String key) throws InterruptedException {
        BlockingQueue<Object> subchannel = subchannels.get(key);
        if (subchannel != null) {
            return subchannel.take();
        } else {
            throw new IllegalArgumentException("Subchannel with key " + key + " does not exist.");
        }
    }

    public void forceSignal() {
        audioDataBuffer.clear();
        audioDataBuffer.offer(new byte[0]);
    }
}
