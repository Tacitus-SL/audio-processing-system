[![Review Assignment Due Date](https://classroom.github.com/assets/deadline-readme-button-22041afd0340ce965d47ae6ef1cefeee28c7c493a6346c4f15d667ab976d596c.svg)](https://classroom.github.com/a/6vw5SsB_)

# Audio Processing System

A streaming audio processing system in Java utilizing an object-oriented approach and various design patterns.

## Features

- **Multithreaded Pipeline:** Architecture based on Sources, Processors, and Sinks connected via thread-safe Channels.
- **Support for various I/O:**
  - WAV file reading and writing (16-bit PCM) with accurate duration tracking.
  - Generation of mathematically pure sine waves.
  - Real-time audio capture from the microphone.
  - Playback through system speakers.
- **Digital Signal Processing (DSP) Chain:**
  - **Gain:** Input pre-amplification with configurable factor.
  - **Volume Control:** Amplitude scaling with clipping protection.
  - **Noise Gate:** Suppressing noise below a configurable threshold.
  - **Echo:** Delay effect with configurable feedback and delay time.
  - **Reverb:** Room simulation with configurable room size and dry/wet mix.
  - **Distortion:** Non-linear signal distortion with hard and soft clipping modes.
  - **Frequency Filter:** Low-pass and high-pass filtering with configurable cutoff.
  - **Mono to Stereo:** Conversion of mono signals to pseudo-stereo.
- **Real-time Visualization:** Waveform display with scrolling history via JavaFX Canvas.
- **Live Parameter Control:** All DSP parameters can be adjusted while the pipeline is running.
- **Configuration Serialization:** Save and load complete effect chain configurations as JSON files.

## Technologies

- **Java 11+**
- **Maven** (build and dependency management)
- **Spring Boot** (application infrastructure and context management)
- **JavaFX** (Graphical User Interface)
- **Jackson** (JSON serialization)
- **JUnit 5** (testing)

## Project Structure

```
src/main/java/audiosystem/
├── audiostream/        # AudioStream interface (sources and consumers)
├── channel/            # Thread-safe Channel and ObservableChannel (Observer)
├── config/             # JavaFX UI, waveform view, pipeline config model
├── consumer/           # FileWriterConsumer, SpeakerConsumer
├── converter/          # Converter interface, SpeechToTextConverter
├── pin/                # DataPin, AudioProcessorPin (observer hooks)
├── pipeline/           # AudioPipeline (Builder pattern), Pipeline interface
├── processing/         # Strategy implementations + ProcessorChain (Composite)
├── source/             # WAVFileReader, SineWaveSource, MicrophoneSource
└── util/               # SystemLogger, WAVUtils
```

## Architecture and Design Patterns

| Pattern | Usage |
|---|---|
| **Strategy** | Each DSP effect (`GainStrategy`, `EchoStrategy`, etc.) implements `AudioProcessingStrategy` |
| **Composite** | `ProcessorChain` combines multiple strategies into a single processing unit |
| **Builder** | `AudioPipeline.Builder` provides safe and fluent pipeline configuration |
| **Observer** | `ObservableChannel` notifies `DataPin` subscribers (e.g. waveform view) without disrupting the main data flow |
| **Interface Segregation** | `AudioStream` abstracts both sources and consumers behind a unified interface |

## Getting Started

Ensure you have **Java 11+** and **Maven** installed.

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

## Tests

Unit and integration tests are located in `src/test/java/audiosystem/` and cover:

- `ChannelTest` — thread-safe data passing through channels
- `AudioPipelineIntegrationTest` — end-to-end pipeline execution
- `GainStrategyTest`, `VolumeControlStrategyTest`, `NoiseGateStrategyTest`
- `EchoStrategyTest`, `ReverbStrategyTest`
- `DistortionStrategyTest`, `MonoToStereoStrategyTest`
- `ProcessorChainTest`, `FrequencyFilterStrategyTest`