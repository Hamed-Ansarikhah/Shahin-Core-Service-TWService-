// IECUServiceCallbackInterface.aidl
package com.hooshafzar.uart;


interface IECUServiceCallbackInterface {
    void onNewData(String data);
    void onNewDoorState(String data);
    void onNewTireState(String data);
    void onNewTPMSState(String data);
    void onNewEngineSpeed(String data);
    void onNewODOMeter(String data);
    void onNewPowerDistributionState(String data);
    void onNewRearSensorState(String data);
}
