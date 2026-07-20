package com.geoalarm.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(GeoAlarmPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
