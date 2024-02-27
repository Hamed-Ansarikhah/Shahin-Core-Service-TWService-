// IECUServiceInterface.aidl
package com.hooshafzar.uart;

import com.hooshafzar.uart.IECUServiceCallbackInterface;

interface IECUServiceInterface {
    void registerCallback(IECUServiceCallbackInterface callback);
    void unregisterCallback(IECUServiceCallbackInterface callback);
}