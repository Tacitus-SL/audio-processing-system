package audiosystem.audiostream;
import java.io.Closeable;
import java.io.IOException;

public interface AudioStream extends Closeable {

    byte[] read() throws IOException;

    void write(byte[] data) throws IOException;

    @Override
    void close() throws IOException;
}
