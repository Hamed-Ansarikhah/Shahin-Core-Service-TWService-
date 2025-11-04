package com.tw.service.data.model;

public class RearSensorState {
    private int bsdConfigMode;
    private int sensorEnableStatus;
    private int rearLeftSensorState;
    private int rearRightSensorState;
    private int warningFrequency;
    private int rearLeftSensorDistanceMeasurement;
    private int rearRightSensorDistanceMeasurement;

    public RearSensorState() {
    }

    public RearSensorState(int bsdConfigMode, int sensorEnableStatus, int rearLeftSensorState, int rearRightSensorState, int warningFrequency, int rearLeftSensorDistanceMeasurement, int rearRightSensorDistanceMeasurement) {
        this.bsdConfigMode = bsdConfigMode;
        this.sensorEnableStatus = sensorEnableStatus;
        this.rearLeftSensorState = rearLeftSensorState;
        this.rearRightSensorState = rearRightSensorState;
        this.warningFrequency = warningFrequency;
        this.rearLeftSensorDistanceMeasurement = rearLeftSensorDistanceMeasurement;
        this.rearRightSensorDistanceMeasurement = rearRightSensorDistanceMeasurement;
    }

    public int getBsdConfigMode() {
        return bsdConfigMode;
    }

    public void setBsdConfigMode(int bsdConfigMode) {
        this.bsdConfigMode = bsdConfigMode;
    }

    public int getSensorEnableStatus() {
        //=======================Mr Shahid zadeh changes====================
//        return sensorEnableStatus;
        return 1;
    }

    public void setSensorEnableStatus(int sensorEnableStatus) {
        this.sensorEnableStatus = sensorEnableStatus;
    }

    public int getRearLeftSensorState() {
        return rearLeftSensorState;
    }

    public void setRearLeftSensorState(int rearLeftSensorState) {
        this.rearLeftSensorState = rearLeftSensorState;
    }

    public int getRearRightSensorState() {
        return rearRightSensorState;
    }

    public void setRearRightSensorState(int rearRightSensorState) {
        this.rearRightSensorState = rearRightSensorState;
    }

    public int getWarningFrequency() {
        return warningFrequency;
    }

    public void setWarningFrequency(int warningFrequency) {
        this.warningFrequency = warningFrequency;
    }

    public int getRearLeftSensorDistanceMeasurement() {
        return rearLeftSensorDistanceMeasurement;
    }

    public void setRearLeftSensorDistanceMeasurement(int rearLeftSensorDistanceMeasurement) {
        this.rearLeftSensorDistanceMeasurement = rearLeftSensorDistanceMeasurement;
    }

    public int getRearRightSensorDistanceMeasurement() {
        return rearRightSensorDistanceMeasurement;
    }

    public void setRearRightSensorDistanceMeasurement(int rearRightSensorDistanceMeasurement) {
        this.rearRightSensorDistanceMeasurement = rearRightSensorDistanceMeasurement;
    }
}
