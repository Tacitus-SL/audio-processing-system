package audiosystem.channel;

import audiosystem.pin.DataPin;
import java.util.ArrayList;

public class ObservableChannel extends Channel {

    private ArrayList<DataPin> subscribers = new ArrayList<>();
    private volatile byte[] lastData;

    public ObservableChannel(int bufferSize) {
        super(bufferSize);
    }

    public void subscribe(DataPin pin) {
        if (!subscribers.contains(pin)) {
            subscribers.add(pin);
        }
    }

    public void unsubscribe(DataPin pin) {
        subscribers.remove(pin);
    }

    @Override
    public void addAudioData(byte[] data) throws InterruptedException {
        this.lastData = data;
        super.addAudioData(data);
        for (DataPin pin : subscribers) {
            pin.notifyDataAvailable();
        }
    }

    public byte[] getLastData() {
        return lastData;
    }

    public void notifyDataAvailable() {
        for (DataPin pin : subscribers) {
            pin.notifyDataAvailable();
        }
    }
}
