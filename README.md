[![Review Assignment Due Date](https://classroom.github.com/assets/deadline-readme-button-22041afd0340ce965d47ae6ef1cefeee28c7c493a6346c4f15d667ab976d596c.svg)](https://classroom.github.com/a/6vw5SsB_)

# Audio Processing System

A streaming audio processing system in Java utilizing an object-oriented approach and various design patterns. This project was developed as part of an academic assignment (OOP Assignment).

## Features
- **Multithreaded Pipeline:** Architecture based on Sources, Processors, and Sinks connected via thread-safe Channels.
- **Support for various I/O:**
    - WAV file reading and writing (16-bit PCM).
    - Generation of mathematically pure sine waves.
    - Real-time audio capture from the microphone.
    - Playback through system speakers.
- **Digital Signal Processing (DSP) Chain:**
    - **Volume Control:** Amplitude scaling with clipping protection.
    - **Noise Gate:** Suppressing noise below a specific threshold.
    - **Echo:** Delay effect with configurable feedback and delay time.
    - **Distortion:** Non-linear signal distortion.
    - **Mono to Stereo:** Conversion of mono signals to pseudo-stereo.
- **Visualization:** Real-time waveform display via JavaFX UI.
- **Serialization:** Ability to save and load effect chain configurations as JSON files.

## Technologies
- **Java 11+**
- **Maven** (build and dependency management)
- **Spring Boot** (application infrastructure and context management)
- **JavaFX** (Graphical User Interface)
- **JUnit 5** (testing)

## Architecture and Patterns
- **Strategy:** Used for implementing various audio processing algorithms.
- **Composite:** `ProcessorChain` allows combining multiple strategies into a single chain.
- **Builder:** `AudioPipeline.Builder` provides a convenient and safe configuration for the complex pipeline.
- **Observer:** Used for feeding data to `AudioWaveformView` without disrupting the main data flow.
- **Interface Segregation:** Use of the `AudioStream` interface to abstract sources and consumers.

## Getting Started
To build and run the application, ensure you have Maven installed.

### Run GUI
```bash
cd AudioSystem
mvn javafx:run
```

### Run Tests
```bash
cd AudioSystem
mvn test
```

### Console Demonstration
```bash
cd AudioSystem
mvn exec:java -Dexec.mainClass="audiosystem.AudioSystemApplication" -Dexec.args="--demo"
```