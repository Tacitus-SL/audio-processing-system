package audiosystem.config;

import audiosystem.channel.ObservableChannel;
import audiosystem.consumer.FileWriterConsumer;
import audiosystem.consumer.SpeakerConsumer;
import audiosystem.pipeline.AudioPipeline;
import audiosystem.pipeline.Pipeline;
import audiosystem.processing.*;
import audiosystem.source.MicrophoneSource;
import audiosystem.source.SineWaveSource;
import audiosystem.source.WAVFileReader;
import audiosystem.util.SystemLogger;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import javax.sound.sampled.AudioFormat;
import java.io.File;
import java.io.IOException;

public class ConfigManagerUI extends Application {

    private static final String COLOR_BG          = "#1e1e2e";
    private static final String COLOR_PANEL       = "#2a2a3d";
    private static final String COLOR_ACCENT      = "#7c3aed";
    private static final String COLOR_ACCENT_HOVER = "#6d28d9";
    private static final String COLOR_GREEN       = "#22c55e";
    private static final String COLOR_RED         = "#ef4444";
    private static final String COLOR_TEXT        = "#e2e8f0";
    private static final String COLOR_TEXT_DIM    = "#94a3b8";
    private static final String COLOR_BORDER      = "#3f3f5c";

    private Pipeline activePipeline;
    private ObservableChannel inputChannel;
    private ObservableChannel outputChannel;
    private AudioWaveformView waveformView;

    private SineWaveSource activeSineSource;
    private GainStrategy activeGainStrategy;
    private VolumeControlStrategy activeVolumeStrategy;
    private NoiseGateStrategy activeNoiseGateStrategy;
    private EchoStrategy activeEchoStrategy;
    private DistortionStrategy activeDistortionStrategy;
    private ReverbStrategy activeReverbStrategy;
    private FrequencyFilterStrategy activeFilterStrategy;

    private TextArea logArea;
    private ComboBox<String> sourceCombo;
    private MicrophoneSource micSource;
    private TextField sourceFilePath;
    private Slider sineFreqSlider;
    private Label sineFreqLabel;
    private Slider gainSlider;
    private Label gainLabel;
    private CheckBox gainCheck;
    private Slider volumeSlider;
    private Label volumeLabel;
    private Slider noiseThresholdSlider;
    private Label noiseLabel;
    private Slider echoDelaySlider;
    private Label echoDelayLabel;
    private Slider echoGainSlider;
    private Label echoGainLabel;
    private Slider distortionGainSlider;
    private Label distortionGainLabel;
    private Slider distortionThresholdSlider;
    private Label distortionThresholdLabel;
    private CheckBox volumeCheck;
    private CheckBox noiseGateCheck;
    private CheckBox echoCheck;
    private CheckBox distortionCheck;
    private CheckBox distortionSoftCheck;
    private CheckBox reverbCheck;
    private Slider reverbRoomSlider;
    private Label reverbRoomLabel;
    private Slider reverbMixSlider;
    private Label reverbMixLabel;

    private CheckBox filterCheck;
    private ComboBox<String> filterModeCombo;
    private Slider filterCutoffSlider;
    private Label filterCutoffLabel;

    private CheckBox monoToStereoCheck;
    private ComboBox<String> sinkCombo;
    private TextField sinkFilePath;
    private Button startButton;
    private Button stopButton;
    private Label statusLabel;
    private HBox fileSourceBox;
    private VBox sineParamsBox;
    private HBox fileSinkBox;

    @Override
    public void start(Stage primaryStage) {
        inputChannel  = new ObservableChannel(50);
        outputChannel = new ObservableChannel(50);

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: " + COLOR_BG + ";");

        VBox configPanel = buildConfigPanel(primaryStage);
        ScrollPane configScroll = new ScrollPane(configPanel);
        configScroll.setFitToWidth(true);
        configScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        configScroll.setStyle("-fx-background: " + COLOR_BG + "; -fx-background-color: " + COLOR_BG + "; -fx-border-color: " + COLOR_BORDER + "; -fx-border-width: 0 1 0 0;");
        configScroll.setPrefWidth(520);
        configScroll.setMinWidth(460);

        VBox rightPanel = buildRightPanel();

        SplitPane splitPane = new SplitPane(configScroll, rightPanel);
        splitPane.setDividerPositions(0.40);
        splitPane.setStyle("-fx-background-color: " + COLOR_BG + "; -fx-padding: 0;");
        SplitPane.setResizableWithParent(configScroll, true);
        SplitPane.setResizableWithParent(rightPanel, true);

        root.setCenter(splitPane);

        HBox topBar = buildTopBar(primaryStage);
        root.setTop(topBar);

        Scene scene = new Scene(root, 1100, 750);
        primaryStage.setTitle("Audio Processing System");
        primaryStage.setMinWidth(850);
        primaryStage.setMinHeight(600);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private HBox buildTopBar(Stage stage) {
        Label title = new Label("Audio Processing System");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 30));
        title.setTextFill(Color.web(COLOR_TEXT));
        title.setMinWidth(Region.USE_PREF_SIZE);

        statusLabel = new Label("● Ready");
        statusLabel.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 26));
        statusLabel.setTextFill(Color.web(COLOR_GREEN));
        statusLabel.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button saveBtn = smallButton("Save Config");
        saveBtn.setOnAction(e -> onSaveConfig(stage));

        Button loadBtn = smallButton("Load Config");
        loadBtn.setOnAction(e -> onLoadConfig(stage));

        startButton = new Button("▶  Start");
        startButton.setMinWidth(Region.USE_PREF_SIZE);
        styleButton(startButton, COLOR_GREEN, "#ffffff");
        stopButton = new Button("■  Stop");
        stopButton.setMinWidth(Region.USE_PREF_SIZE);
        styleButton(stopButton, COLOR_RED, "#ffffff");
        stopButton.setDisable(true);

        startButton.setOnAction(e -> onStart());
        stopButton.setOnAction(e -> onStop());

        HBox bar = new HBox(16, title, spacer, saveBtn, loadBtn, statusLabel, startButton, stopButton);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setFillHeight(true);
        bar.setPadding(new Insets(14, 20, 14, 20));
        bar.setStyle("-fx-background-color: " + COLOR_PANEL + "; "
                + "-fx-border-color: " + COLOR_BORDER + "; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private VBox buildConfigPanel(Stage stage) {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(16));
        panel.setFillWidth(true);
        panel.setStyle("-fx-background-color: " + COLOR_BG + ";");

        panel.getChildren().addAll(
                buildSourceSection(stage),
                buildProcessorSection(),
                buildSinkSection(stage)
        );
        return panel;
    }

    private VBox buildSourceSection(Stage stage) {
        VBox section = createSection("Audio Source");

        sourceCombo = styledCombo("WAV File", "Sine Wave Generator", "Microphone");
        sourceCombo.setValue("Sine Wave Generator");

        sourceFilePath = styledTextField("Select WAV file…");
        Button browseBtn = smallButton("Browse");
        browseBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("WAV Files", "*.wav"));
            File f = fc.showOpenDialog(stage);
            if (f != null) sourceFilePath.setText(f.getAbsolutePath());
        });
        fileSourceBox = new HBox(8, sourceFilePath, browseBtn);
        fileSourceBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(sourceFilePath, Priority.ALWAYS);

        sineFreqSlider = styledSlider(100, 2000, 440);
        sineFreqLabel = dimLabel("440 Hz");
        sineFreqSlider.valueProperty().addListener((o, ov, nv) -> {
            sineFreqLabel.setText(nv.intValue() + " Hz");
            if (activeSineSource != null) {
                activeSineSource.setFrequency(nv.doubleValue());
            }
        });
        sineParamsBox = new VBox(4, dimLabel("Frequency"), sineFreqSlider, sineFreqLabel);

        updateSourceVisibility();
        sourceCombo.setOnAction(e -> updateSourceVisibility());

        section.getChildren().addAll(dimLabel("Type"), sourceCombo, fileSourceBox, sineParamsBox);
        return section;
    }

    private void updateSourceVisibility() {
        boolean isWav = "WAV File".equals(sourceCombo.getValue());
        boolean isSine = "Sine Wave Generator".equals(sourceCombo.getValue());

        fileSourceBox.setVisible(isWav);
        fileSourceBox.setManaged(isWav);
        sineParamsBox.setVisible(isSine);
        sineParamsBox.setManaged(isSine);
    }

    private VBox buildProcessorSection() {
        VBox section = createSection("Processors");

        gainCheck = styledCheckBox("Gain (Input Pre-amp)");
        gainCheck.selectedProperty().addListener((o, ov, nv) -> {
            if (activeGainStrategy != null) {
                activeGainStrategy.setGain(nv ? gainSlider.getValue() : 1.0);
            }
        });
        gainSlider = styledSlider(0.1, 5, 1.0);
        gainLabel = dimLabel("1.0×");
        gainSlider.valueProperty().addListener((o, ov, nv) -> {
            gainLabel.setText(String.format("%.1f×", nv.doubleValue()));
            if (activeGainStrategy != null && gainCheck.isSelected()) {
                activeGainStrategy.setGain(nv.doubleValue());
            }
        });
        gainSlider.disableProperty().bind(gainCheck.selectedProperty().not());
        HBox gainRow = sliderRow(gainSlider, gainLabel);

        volumeCheck = styledCheckBox("Volume Control");
        volumeCheck.selectedProperty().addListener((o, ov, nv) -> {
            if (activeVolumeStrategy != null) {
                activeVolumeStrategy.setVolumeFactor(nv ? volumeSlider.getValue() : 1.0);
            }
        });
        volumeSlider = styledSlider(0, 1, 1.0);
        volumeLabel = dimLabel("100%");
        volumeSlider.valueProperty().addListener((o, ov, nv) -> {
            volumeLabel.setText(String.format("%d%%", (int)(nv.doubleValue() * 100)));
            VolumeControlStrategy strategy = activeVolumeStrategy;
            if (strategy != null && volumeCheck.isSelected()) {
                strategy.setVolumeFactor(nv.doubleValue());
            }
        });
        volumeSlider.disableProperty().bind(volumeCheck.selectedProperty().not());
        HBox volRow = sliderRow(volumeSlider, volumeLabel);

        noiseGateCheck = styledCheckBox("Noise Gate");
        noiseGateCheck.selectedProperty().addListener((o, ov, nv) -> {
            if (activeNoiseGateStrategy != null) {
                activeNoiseGateStrategy.setThreshold(nv ? (int) noiseThresholdSlider.getValue() : 0);
            }
        });
        noiseThresholdSlider = styledSlider(0, 5000, 500);
        noiseLabel = dimLabel("500");
        noiseThresholdSlider.valueProperty().addListener((o, ov, nv) -> {
                noiseLabel.setText(String.valueOf(nv.intValue()));
                if (activeNoiseGateStrategy != null && noiseGateCheck.isSelected()) {
                    activeNoiseGateStrategy.setThreshold(nv.intValue());
                }
        });
        noiseThresholdSlider.disableProperty().bind(noiseGateCheck.selectedProperty().not());
        HBox gateRow = sliderRow(noiseThresholdSlider, noiseLabel);

        echoCheck = styledCheckBox("Echo");
        echoCheck.selectedProperty().addListener((o, ov, nv) -> {
            if (activeEchoStrategy != null) {
                activeEchoStrategy.setDecayFactor(nv ? echoGainSlider.getValue() : 0.0);
            }
        });
        echoDelaySlider = styledSlider(50, 1000, 300);
        echoDelayLabel = dimLabel("300 ms");
        echoDelaySlider.valueProperty().addListener((o, ov, nv) -> {
                echoDelayLabel.setText(nv.intValue() + " ms");
                if (activeEchoStrategy != null) {
                    activeEchoStrategy.setDelayMs(nv.intValue());
                }
        });
        echoGainSlider = styledSlider(0, 1, 0.5);
        echoGainLabel = dimLabel("0.50");
        echoGainSlider.valueProperty().addListener((o, ov, nv) -> {
                echoGainLabel.setText(String.format("%.2f", nv.doubleValue()));
                if (activeEchoStrategy != null && echoCheck.isSelected()) {
                    activeEchoStrategy.setDecayFactor(nv.doubleValue());
                }
        });
        echoDelaySlider.disableProperty().bind(echoCheck.selectedProperty().not());
        echoGainSlider.disableProperty().bind(echoCheck.selectedProperty().not());
        HBox delayRow = sliderRow(echoDelaySlider, echoDelayLabel);
        HBox echoGainRow  = sliderRow(echoGainSlider, echoGainLabel);
        VBox echoParams = new VBox(2, dimLabel("Delay"), delayRow, dimLabel("Feedback"), echoGainRow);

        distortionCheck = styledCheckBox("Distortion");
        distortionCheck.selectedProperty().addListener((o, ov, nv) -> {
            if (activeDistortionStrategy != null) {
                activeDistortionStrategy.setGain(nv ? distortionGainSlider.getValue() : 1.0);
                activeDistortionStrategy.setThreshold(nv ? distortionThresholdSlider.getValue() : 1.0);
            }
        });
        distortionGainSlider = styledSlider(1, 10, 5.0);
        distortionGainLabel = dimLabel("5.0×");
        distortionGainSlider.valueProperty().addListener((o, ov, nv) -> {
                distortionGainLabel.setText(String.format("%.1f×", nv.doubleValue()));
                if (activeDistortionStrategy != null && distortionCheck.isSelected()) {
                    activeDistortionStrategy.setGain(nv.doubleValue());
                }
        });
        distortionThresholdSlider = styledSlider(0.1, 1.0, 0.5);
        distortionThresholdLabel = dimLabel("0.50");
        distortionThresholdSlider.valueProperty().addListener((o, ov, nv) -> {
                distortionThresholdLabel.setText(String.format("%.2f", nv.doubleValue()));
                if (activeDistortionStrategy != null && distortionCheck.isSelected()) {
                    activeDistortionStrategy.setThreshold(nv.doubleValue());
                }
        });
        distortionSoftCheck = styledCheckBox("Soft Clipping");
        distortionSoftCheck.selectedProperty().addListener((o, ov, nv) -> {
            if (activeDistortionStrategy != null) {
                activeDistortionStrategy.setSoft(nv);
            }
        });

        distortionGainSlider.disableProperty().bind(distortionCheck.selectedProperty().not());
        distortionThresholdSlider.disableProperty().bind(distortionCheck.selectedProperty().not());
        distortionSoftCheck.disableProperty().bind(distortionCheck.selectedProperty().not());

        HBox distGainRow = sliderRow(distortionGainSlider, distortionGainLabel);
        HBox distThreshRow = sliderRow(distortionThresholdSlider, distortionThresholdLabel);
        VBox distortionParams = new VBox(2, dimLabel("Gain (Intensity)"), distGainRow, dimLabel("Threshold (Clipping)"), distThreshRow, distortionSoftCheck);

        reverbCheck = styledCheckBox("Reverb (Room)");
        reverbCheck.selectedProperty().addListener((o, ov, nv) -> {
            if (activeReverbStrategy != null) {
                activeReverbStrategy.setMix(nv ? reverbMixSlider.getValue() : 0.0);
            }
        });
        reverbRoomSlider = styledSlider(0, 1, 0.5);
        reverbRoomLabel = dimLabel("0.50");
        reverbRoomSlider.valueProperty().addListener((o, ov, nv) -> {
                reverbRoomLabel.setText(String.format("%.2f", nv.doubleValue()));
                if (activeReverbStrategy != null) {
                    activeReverbStrategy.setRoomSize(nv.doubleValue());
                }
        });
        reverbMixSlider = styledSlider(0, 1, 0.4);
        reverbMixLabel = dimLabel("0.40");
        reverbMixSlider.valueProperty().addListener((o, ov, nv) -> {
                reverbMixLabel.setText(String.format("%.2f", nv.doubleValue()));
                if (activeReverbStrategy != null && reverbCheck.isSelected()) {
                    activeReverbStrategy.setMix(nv.doubleValue());
                }
        });

        reverbRoomSlider.disableProperty().bind(reverbCheck.selectedProperty().not());
        reverbMixSlider.disableProperty().bind(reverbCheck.selectedProperty().not());

        HBox reverbRoomRow = sliderRow(reverbRoomSlider, reverbRoomLabel);
        HBox reverbMixRow = sliderRow(reverbMixSlider, reverbMixLabel);
        VBox reverbParams = new VBox(2, dimLabel("Room Size"), reverbRoomRow, dimLabel("Mix (Dry/Wet)"), reverbMixRow);

        filterCheck = styledCheckBox("Frequency Filter");
        filterModeCombo = styledCombo("Low-Pass", "High-Pass");
        filterModeCombo.setValue("Low-Pass");
        filterCutoffSlider = styledSlider(100, 8000, 1000);
        filterCutoffLabel = dimLabel("1000 Hz");

        filterCutoffSlider.valueProperty().addListener((o, ov, nv) -> {
            filterCutoffLabel.setText(nv.intValue() + " Hz");
            if (activeFilterStrategy != null && filterCheck.isSelected()) {
                activeFilterStrategy.setCutoff(nv.doubleValue());
            }
        });

        filterModeCombo.setOnAction(e -> {
            boolean isLowPass = "Low-Pass".equals(filterModeCombo.getValue());
            if (activeFilterStrategy != null) {
                activeFilterStrategy.setMode(
                    isLowPass ? FrequencyFilterStrategy.Mode.LOW_PASS : FrequencyFilterStrategy.Mode.HIGH_PASS
                );
                if (!filterCheck.isSelected()) {
                    activeFilterStrategy.setCutoff(isLowPass ? 20000.0 : 0.0);
                }
            }
        });

        filterCheck.selectedProperty().addListener((o, ov, nv) -> {
            if (activeFilterStrategy != null) {
                if (nv) {
                    activeFilterStrategy.setCutoff(filterCutoffSlider.getValue());
                } else {
                    boolean isLowPass = "Low-Pass".equals(filterModeCombo.getValue());
                    activeFilterStrategy.setCutoff(isLowPass ? 20000.0 : 0.0);
                }
            }
        });

        filterCutoffSlider.disableProperty().bind(filterCheck.selectedProperty().not());
        filterModeCombo.disableProperty().bind(filterCheck.selectedProperty().not());

        VBox filterParams = new VBox(4,
            dimLabel("Mode"), filterModeCombo,
            dimLabel("Cutoff Frequency"), sliderRow(filterCutoffSlider, filterCutoffLabel)
        );

        monoToStereoCheck = styledCheckBox("Mono → Stereo");

        section.getChildren().addAll(
                gainCheck, gainRow,
                separator(),
                volumeCheck, volRow,
                separator(),
                noiseGateCheck, gateRow,
                separator(),
                echoCheck, echoParams,
                separator(),
                reverbCheck, reverbParams,
                separator(),
                distortionCheck, distortionParams,
                separator(),
                filterCheck, filterParams,
                separator(),
                monoToStereoCheck
        );
        return section;
    }

    private VBox buildSinkSection(Stage stage) {
        VBox section = createSection("Audio Output");
        sinkCombo = styledCombo("Speakers", "WAV File");
        sinkCombo.setValue("Speakers");

        sinkFilePath = styledTextField("output.wav");
        sinkFilePath.setText("output.wav");

        Button saveAsBtn = smallButton("Save As");
        saveAsBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Save Processed Audio");
            fc.setInitialFileName("output.wav");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("WAV Files", "*.wav"));
            File f = fc.showSaveDialog(stage);
            if (f != null) sinkFilePath.setText(f.getAbsolutePath());
        });
        fileSinkBox = new HBox(8, sinkFilePath, saveAsBtn);
        fileSinkBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(sinkFilePath, Priority.ALWAYS);

        updateSinkVisibility();
        sinkCombo.setOnAction(e -> updateSinkVisibility());

        section.getChildren().addAll(dimLabel("Type"), sinkCombo, fileSinkBox);
        return section;
    }

    private void updateSinkVisibility() {
        boolean isFile = "WAV File".equals(sinkCombo.getValue());
        fileSinkBox.setVisible(isFile);
        fileSinkBox.setManaged(isFile);
    }

    private VBox buildRightPanel() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(16));
        panel.setStyle("-fx-background-color: " + COLOR_BG + ";");
        VBox.setVgrow(panel, Priority.ALWAYS);
        panel.setMaxHeight(Double.MAX_VALUE);
        panel.setFillWidth(true);

        Label vizTitle = sectionTitle("Real-time Waveform");
        waveformView = new AudioWaveformView(600, 220, outputChannel);
        StackPane waveformContainer = new StackPane(waveformView);
        waveformContainer.setStyle("-fx-background-color: #111122; -fx-background-radius: 8; "
                + "-fx-border-color: " + COLOR_BORDER + "; -fx-border-radius: 8; -fx-border-width: 1;");
        waveformContainer.setPadding(new Insets(4));
        waveformContainer.setMinHeight(200);
        waveformContainer.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(waveformContainer, Priority.ALWAYS);

        waveformView.widthProperty().bind(waveformContainer.widthProperty().subtract(10));
        waveformView.heightProperty().bind(waveformContainer.heightProperty().subtract(10));

        Label logTitle = sectionTitle("System Logs");
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.setStyle("-fx-control-inner-background: #111122; -fx-text-fill: " + COLOR_GREEN + "; "
                + "-fx-font-family: 'Monospace'; -fx-font-size: 20px; "
                + "-fx-border-color: " + COLOR_BORDER + "; -fx-border-radius: 8; -fx-background-radius: 8;");
        VBox.setVgrow(logArea, Priority.ALWAYS);
        logArea.setMaxHeight(Double.MAX_VALUE);
        logArea.setPrefHeight(300);

        SystemLogger.addListener(msg -> Platform.runLater(() -> {
            logArea.appendText(msg + "\n");
            logArea.setScrollTop(Double.MAX_VALUE);
        }));

        panel.getChildren().addAll(vizTitle, waveformContainer, logTitle, logArea);
        return panel;
    }

    private void onStart() {
        try {
            startPipeline();
            startButton.setDisable(true);
            stopButton.setDisable(false);
            statusLabel.setText("● Running");
            statusLabel.setTextFill(Color.web(COLOR_ACCENT));
        } catch (Exception ex) {
            SystemLogger.logError("Failed to start pipeline", ex);
            new Alert(Alert.AlertType.ERROR, "Error: " + ex.getMessage()).showAndWait();
        }
    }

    private void onStop() {
        stopPipeline();
        startButton.setDisable(false);
        stopButton.setDisable(true);
        statusLabel.setText("● Stopped");
        statusLabel.setTextFill(Color.web(COLOR_TEXT_DIM));
    }

    private void startPipeline() throws Exception {
        activeSineSource = null;
        activeGainStrategy = null;
        activeVolumeStrategy = null;
        activeNoiseGateStrategy = null;
        activeEchoStrategy = null;
        activeDistortionStrategy = null;
        activeReverbStrategy = null;
        activeFilterStrategy = null;

        inputChannel  = new ObservableChannel(4);
        outputChannel = new ObservableChannel(4);
        waveformView.setChannel(outputChannel);

        AudioPipeline.Builder builder = AudioPipeline.builder();
        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);

        if ("WAV File".equals(sourceCombo.getValue())) {
            File f = new File(sourceFilePath.getText());
            if (!f.exists()) throw new Exception("Source file not found: " + f.getPath());
            WAVFileReader reader = new WAVFileReader(f);
            builder.source(reader);
            format = reader.getFormat();
        } else if ("Microphone".equals(sourceCombo.getValue())) {
            MicrophoneSource source = new MicrophoneSource(format);
            builder.source(source);
        } else {
            double freq = sineFreqSlider.getValue();
            activeSineSource = new SineWaveSource(freq, 10.0, 0.5);
            builder.source(activeSineSource);
        }
        builder.format(format);
        builder.channel(inputChannel);

        int sampleRate = (int) format.getSampleRate();

        activeGainStrategy = new GainStrategy(gainCheck.isSelected() ? gainSlider.getValue() : 1.0);
        activeVolumeStrategy = new VolumeControlStrategy(volumeCheck.isSelected() ? volumeSlider.getValue() : 1.0);
        activeNoiseGateStrategy = new NoiseGateStrategy(noiseGateCheck.isSelected() ? (int) noiseThresholdSlider.getValue() : 0);
        activeEchoStrategy = new EchoStrategy((int) echoDelaySlider.getValue(), echoCheck.isSelected() ? echoGainSlider.getValue() : 0.0, sampleRate);
        activeReverbStrategy = new ReverbStrategy(reverbRoomSlider.getValue(), reverbCheck.isSelected() ? reverbMixSlider.getValue() : 0.0, sampleRate);
        activeDistortionStrategy = new DistortionStrategy(
            distortionCheck.isSelected() ? distortionGainSlider.getValue() : 1.0,
            distortionCheck.isSelected() ? distortionThresholdSlider.getValue() : 1.0,
            distortionSoftCheck.isSelected()
        );

        activeFilterStrategy = new FrequencyFilterStrategy(
            "Low-Pass".equals(filterModeCombo.getValue())
                ? FrequencyFilterStrategy.Mode.LOW_PASS
                : FrequencyFilterStrategy.Mode.HIGH_PASS,
            filterCheck.isSelected() ? filterCutoffSlider.getValue() : 20000
        );

        ProcessorChain chain = new ProcessorChain();
        chain.add(activeGainStrategy);
        chain.add(activeVolumeStrategy);
        chain.add(activeNoiseGateStrategy);
        chain.add(activeEchoStrategy);
        chain.add(activeReverbStrategy);
        chain.add(activeDistortionStrategy);
        chain.add(activeFilterStrategy);


        if (monoToStereoCheck.isSelected()) chain.add(new MonoToStereoStrategy());

        builder.processor(chain);
        builder.channel(outputChannel);

        if ("Speakers".equals(sinkCombo.getValue())) {
            SpeakerConsumer speaker = new SpeakerConsumer(format);
            builder.sink(speaker);
        } else {
            File f = new File(sinkFilePath.getText());
            FileWriterConsumer writer = new FileWriterConsumer(f, format);
            builder.sink(writer);
        }

        activePipeline = builder.build();
        activePipeline.setOnFinished(() -> Platform.runLater(() -> {
            startButton.setDisable(false);
            stopButton.setDisable(true);
            statusLabel.setText("● Ready");
            statusLabel.setTextFill(Color.web(COLOR_GREEN));
            activePipeline = null;
            SystemLogger.logInfo("Playback finished.");
        }));
        activePipeline.start();
        SystemLogger.logInfo("Pipeline started.");
    }

    private void stopPipeline() {
        if (activePipeline != null) {
            activePipeline.stop();
            activePipeline = null;
            activeSineSource = null;
            activeGainStrategy = null;
            activeVolumeStrategy = null;
            activeNoiseGateStrategy = null;
            activeEchoStrategy = null;
            activeDistortionStrategy = null;
            activeReverbStrategy = null;
            activeFilterStrategy = null;
        }
    }

    private void onSaveConfig(Stage stage) {
        PipelineConfig config = extractConfigFromUI();
        FileChooser fc = new FileChooser();
        fc.setTitle("Save Configuration");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));
        fc.setInitialFileName("audio_config.json");
        File file = fc.showSaveDialog(stage);

        if (file != null) {
            try {
                ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
                mapper.writeValue(file, config);
                SystemLogger.logInfo("Configuration saved to: " + file.getName());
            } catch (IOException e) {
                SystemLogger.logError("Failed to save config", e);
            }
        }
    }

    private void onLoadConfig(Stage stage) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Load Configuration");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));
        File file = fc.showOpenDialog(stage);

        if (file != null) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                PipelineConfig config = mapper.readValue(file, PipelineConfig.class);

                applyConfigToUI(config);

                if (activePipeline != null && activePipeline.isRunning()) {
                    stopPipeline();
                    startPipeline();
                }

                SystemLogger.logInfo("Configuration loaded from: " + file.getName());
            } catch (Exception e) {
                SystemLogger.logError("Failed to load or apply config", e);
            }
        }
    }

    private PipelineConfig extractConfigFromUI() {
        PipelineConfig config = new PipelineConfig();
        config.setSourceType(sourceCombo.getValue());
        config.setSourceFilePath(sourceFilePath.getText());
        config.setSineFrequency(sineFreqSlider.getValue());

        config.setGainEnabled(gainCheck.isSelected());
        config.setGainFactor(gainSlider.getValue());

        config.setVolumeEnabled(volumeCheck.isSelected());
        config.setVolumeFactor(volumeSlider.getValue());

        config.setNoiseGateEnabled(noiseGateCheck.isSelected());
        config.setNoiseThreshold((int) noiseThresholdSlider.getValue());

        config.setEchoEnabled(echoCheck.isSelected());
        config.setEchoDelay((int) echoDelaySlider.getValue());
        config.setEchoGain(echoGainSlider.getValue());

        config.setDistortionEnabled(distortionCheck.isSelected());
        config.setDistortionGain(distortionGainSlider.getValue());
        config.setDistortionThreshold(distortionThresholdSlider.getValue());
        config.setDistortionSoftEnabled(distortionSoftCheck.isSelected());

        config.setReverbEnabled(reverbCheck.isSelected());
        config.setReverbRoomSize(reverbRoomSlider.getValue());
        config.setReverbMix(reverbMixSlider.getValue());

        config.setFilterEnabled(filterCheck.isSelected());
        config.setFilterMode(filterModeCombo.getValue());
        config.setFilterCutoff(filterCutoffSlider.getValue());

        config.setMonoToStereoEnabled(monoToStereoCheck.isSelected());

        config.setSinkType(sinkCombo.getValue());
        config.setSinkFilePath(sinkFilePath.getText());

        return config;
    }

    private void applyConfigToUI(PipelineConfig config) {
        if (config.getSourceType() != null) sourceCombo.setValue(config.getSourceType());
        if (config.getSourceFilePath() != null) sourceFilePath.setText(config.getSourceFilePath());
        sineFreqSlider.setValue(config.getSineFrequency());

        gainCheck.setSelected(config.isGainEnabled());
        gainSlider.setValue(config.getGainFactor());

        volumeCheck.setSelected(config.isVolumeEnabled());
        volumeSlider.setValue(config.getVolumeFactor());

        noiseGateCheck.setSelected(config.isNoiseGateEnabled());
        noiseThresholdSlider.setValue(config.getNoiseThreshold());

        echoCheck.setSelected(config.isEchoEnabled());
        echoDelaySlider.setValue(config.getEchoDelay());
        echoGainSlider.setValue(config.getEchoGain());

        distortionCheck.setSelected(config.isDistortionEnabled());
        distortionGainSlider.setValue(config.getDistortionGain());
        distortionThresholdSlider.setValue(config.getDistortionThreshold());
        distortionSoftCheck.setSelected(config.isDistortionSoftEnabled());

        reverbCheck.setSelected(config.isReverbEnabled());
        reverbRoomSlider.setValue(config.getReverbRoomSize());
        reverbMixSlider.setValue(config.getReverbMix());

        filterCheck.setSelected(config.isFilterEnabled());
        if (config.getFilterMode() != null) filterModeCombo.setValue(config.getFilterMode());
        filterCutoffSlider.setValue(config.getFilterCutoff());

        monoToStereoCheck.setSelected(config.isMonoToStereoEnabled());

        if (config.getSinkType() != null) sinkCombo.setValue(config.getSinkType());
        if (config.getSinkFilePath() != null) sinkFilePath.setText(config.getSinkFilePath());

        updateSourceVisibility();
        updateSinkVisibility();
    }

    private VBox createSection(String title) {
        Label lbl = sectionTitle(title);
        VBox box = new VBox(8);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: " + COLOR_PANEL + "; -fx-background-radius: 10; "
                + "-fx-border-color: " + COLOR_BORDER + "; -fx-border-radius: 10; -fx-border-width: 1;");
        box.getChildren().add(lbl);
        return box;
    }

    private Label sectionTitle(String text) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("Arial", FontWeight.BOLD, 30));
        lbl.setTextFill(Color.web(COLOR_TEXT));
        return lbl;
    }

    private Label dimLabel(String text) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("Arial", 28));
        lbl.setTextFill(Color.web(COLOR_TEXT_DIM));
        return lbl;
    }

    @SafeVarargs
    private final ComboBox<String> styledCombo(String... items) {
        ComboBox<String> combo = new ComboBox<>();
        combo.getItems().addAll(items);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setPrefHeight(45);
        combo.setStyle("-fx-background-color: " + COLOR_PANEL + "; -fx-background-radius: 6; -fx-font-size: 26px; -fx-font-family: 'Arial';");

        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item);
                setStyle("-fx-text-fill: white; -fx-font-size: 26px; -fx-font-family: 'Arial';");
            }
        });

        combo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item);
                if (!empty) {
                    setStyle("-fx-text-fill: white; -fx-background-color: " + COLOR_PANEL + "; -fx-font-size: 26px; -fx-font-family: 'Arial';");
                    setOnMouseEntered(e -> setStyle("-fx-text-fill: white; -fx-background-color: " + COLOR_ACCENT + "; -fx-font-size: 26px; -fx-font-family: 'Arial';"));
                    setOnMouseExited(e -> setStyle("-fx-text-fill: white; -fx-background-color: " + COLOR_PANEL + "; -fx-font-size: 26px; -fx-font-family: 'Arial';"));
                } else {
                    setStyle("-fx-background-color: " + COLOR_PANEL + ";");
                }
            }
        });

        return combo;
    }

    private TextField styledTextField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);

        tf.setEditable(false);

        tf.setStyle(
            "-fx-background-color: " + COLOR_BG + "; " +
            "-fx-text-fill: " + COLOR_TEXT + "; " +
            "-fx-prompt-text-fill: " + COLOR_TEXT_DIM + "; " +
            "-fx-border-color: " + COLOR_BORDER + "; " +
            "-fx-border-radius: 6; " +
            "-fx-background-radius: 6; " +
            "-fx-font-family: 'Arial'; " +
            "-fx-font-size: 26px; " +
            "-fx-padding: 8 12; " +
            "-fx-cursor: default;"
        );
        tf.setPrefHeight(45);

        return tf;
    }

    private Slider styledSlider(double min, double max, double value) {
        Slider s = new Slider(min, max, value);
        s.setShowTickLabels(false);
        s.setShowTickMarks(false);
        s.setMaxWidth(Double.MAX_VALUE);
        return s;
    }

    private CheckBox styledCheckBox(String text) {
        CheckBox cb = new CheckBox(text);
        cb.setTextFill(Color.web(COLOR_TEXT));
        cb.setFont(Font.font("Arial", 28));
        return cb;
    }

    private HBox sliderRow(Slider slider, Label valueLabel) {
        HBox row = new HBox(8, slider, valueLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(slider, Priority.ALWAYS);
        valueLabel.setMinWidth(50);
        return row;
    }

    private Button smallButton(String text) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: " + COLOR_ACCENT + "; -fx-text-fill: white; "
                + "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-family: 'Arial'; -fx-font-size: 26;");
        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: " + COLOR_ACCENT_HOVER + "; -fx-text-fill: white; "
                + "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-family: 'Arial'; -fx-font-size: 26;"));
        btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: " + COLOR_ACCENT + "; -fx-text-fill: white; "
                + "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-family: 'Arial'; -fx-font-size: 26;"));
        return btn;
    }

    private void styleButton(Button btn, String bg, String fg) {
        String base = "-fx-background-color: " + bg + "; -fx-text-fill: " + fg + "; "
                + "-fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 10 28; -fx-cursor: hand; -fx-font-family: 'Arial'; -fx-font-size: 26;";
        btn.setStyle(base);
    }

    private Separator separator() {
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: " + COLOR_BORDER + ";");
        return sep;
    }

    public static void launchUI(String[] args) {
        Application.launch(ConfigManagerUI.class, args);
    }
}