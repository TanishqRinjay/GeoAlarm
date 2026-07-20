#import <Capacitor/Capacitor.h>

CAP_PLUGIN(GeoAlarmPlugin, "GeoAlarm",
    CAP_PLUGIN_METHOD(armLocation, CAPPluginReturnPromise);
    CAP_PLUGIN_METHOD(disarmLocation, CAPPluginReturnPromise);
    CAP_PLUGIN_METHOD(disarmAll, CAPPluginReturnPromise);
    CAP_PLUGIN_METHOD(getArmedLocations, CAPPluginReturnPromise);
    CAP_PLUGIN_METHOD(dismissAlarm, CAPPluginReturnPromise);
    CAP_PLUGIN_METHOD(requestForegroundPermission, CAPPluginReturnPromise);
    CAP_PLUGIN_METHOD(requestBackgroundPermission, CAPPluginReturnPromise);
    CAP_PLUGIN_METHOD(checkPermissionStatus, CAPPluginReturnPromise);
)
