package audiosystem.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PipelineConfig {

    private String sourceType;
    private String sourceFilePath;
    private double sineFrequency;

    private boolean gainEnabled;
    private boolean volumeEnabled;
    private boolean noiseGateEnabled;
    private boolean echoEnabled;
    private boolean distortionEnabled;
    private boolean distortionSoftEnabled;
    private boolean reverbEnabled;
    private boolean filterEnabled;
    private boolean monoToStereoEnabled;

    private double gainFactor;
    private double volumeFactor;
    private int noiseThreshold;
    private int echoDelay;
    private double echoGain;
    private double distortionGain;
    private double distortionThreshold;
    private double reverbRoomSize;
    private double reverbMix;

    private String filterMode;
    private double filterCutoff;

    private String sinkType;
    private String sinkFilePath;

    public PipelineConfig() {}

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getSourceFilePath() { return sourceFilePath; }
    public void setSourceFilePath(String sourceFilePath) { this.sourceFilePath = sourceFilePath; }

    public double getSineFrequency() { return sineFrequency; }
    public void setSineFrequency(double sineFrequency) { this.sineFrequency = sineFrequency; }

    public boolean isGainEnabled() { return gainEnabled; }
    public void setGainEnabled(boolean gainEnabled) { this.gainEnabled = gainEnabled; }

    public boolean isVolumeEnabled() { return volumeEnabled; }
    public void setVolumeEnabled(boolean volumeEnabled) { this.volumeEnabled = volumeEnabled; }

    public boolean isNoiseGateEnabled() { return noiseGateEnabled; }
    public void setNoiseGateEnabled(boolean noiseGateEnabled) { this.noiseGateEnabled = noiseGateEnabled; }

    public boolean isEchoEnabled() { return echoEnabled; }
    public void setEchoEnabled(boolean echoEnabled) { this.echoEnabled = echoEnabled; }

    public boolean isDistortionEnabled() { return distortionEnabled; }
    public void setDistortionEnabled(boolean distortionEnabled) { this.distortionEnabled = distortionEnabled; }

    public boolean isDistortionSoftEnabled() { return distortionSoftEnabled; }
    public void setDistortionSoftEnabled(boolean distortionSoftEnabled) { this.distortionSoftEnabled = distortionSoftEnabled; }

    public boolean isReverbEnabled() { return reverbEnabled; }
    public void setReverbEnabled(boolean reverbEnabled) { this.reverbEnabled = reverbEnabled; }

    public boolean isFilterEnabled() { return filterEnabled; }
    public void setFilterEnabled(boolean filterEnabled) { this.filterEnabled = filterEnabled; }

    public boolean isMonoToStereoEnabled() { return monoToStereoEnabled; }
    public void setMonoToStereoEnabled(boolean monoToStereoEnabled) { this.monoToStereoEnabled = monoToStereoEnabled; }

    public double getGainFactor() { return gainFactor; }
    public void setGainFactor(double gainFactor) { this.gainFactor = gainFactor; }

    public double getVolumeFactor() { return volumeFactor; }
    public void setVolumeFactor(double volumeFactor) { this.volumeFactor = volumeFactor; }

    public int getNoiseThreshold() { return noiseThreshold; }
    public void setNoiseThreshold(int noiseThreshold) { this.noiseThreshold = noiseThreshold; }

    public int getEchoDelay() { return echoDelay; }
    public void setEchoDelay(int echoDelay) { this.echoDelay = echoDelay; }

    public double getEchoGain() { return echoGain; }
    public void setEchoGain(double echoGain) { this.echoGain = echoGain; }

    public double getDistortionGain() { return distortionGain; }
    public void setDistortionGain(double distortionGain) { this.distortionGain = distortionGain; }

    public double getDistortionThreshold() { return distortionThreshold; }
    public void setDistortionThreshold(double distortionThreshold) { this.distortionThreshold = distortionThreshold; }

    public double getReverbRoomSize() { return reverbRoomSize; }
    public void setReverbRoomSize(double reverbRoomSize) { this.reverbRoomSize = reverbRoomSize; }

    public double getReverbMix() { return reverbMix; }
    public void setReverbMix(double reverbMix) { this.reverbMix = reverbMix; }

    public String getFilterMode() { return filterMode; }
    public void setFilterMode(String filterMode) { this.filterMode = filterMode; }

    public double getFilterCutoff() { return filterCutoff; }

    public void setFilterCutoff(double filterCutoff) { this.filterCutoff = filterCutoff; }
    public String getSinkType() { return sinkType; }
    public void setSinkType(String sinkType) { this.sinkType = sinkType; }

    public String getSinkFilePath() { return sinkFilePath; }
    public void setSinkFilePath(String sinkFilePath) { this.sinkFilePath = sinkFilePath; }
}