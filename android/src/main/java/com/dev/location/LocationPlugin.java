package com.dev.location;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.location.Criteria;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import org.json.JSONException;
import org.json.JSONObject;

import androidx.core.content.ContextCompat;

@CapacitorPlugin(
    name = "Location",
    permissions = {
        @Permission(
            alias = "location",
            strings = {
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            }
        )
    }
)
public class LocationPlugin extends Plugin {

    private LocationManager locationManager;
    private LocationListener trackingListener;
    private BroadcastReceiver backgroundReceiver;

    @Override
    public void load() {
        super.load();
        registerBackgroundReceiver();
    }

    @PluginMethod
    public void getCurrentPosition(PluginCall call) {
        if (!hasRequiredPermissions()) {
            requestPermissionForAlias("location", call, "getCurrentPositionPermissionCallback");
            return;
        }

        android.location.Location location = getBestLastKnownLocation();
        if (location == null) {
            call.reject("Unable to retrieve current location. Ensure location services are enabled.");
            return;
        }

        call.resolve(toPosition(location));
    }

    @PluginMethod
    public void startTracking(PluginCall call) {
        if (!hasRequiredPermissions()) {
            requestPermissionForAlias("location", call, "startTrackingPermissionCallback");
            return;
        }

        boolean background = call.getBoolean("background", false);
        if (background) {
            startBackgroundTracking(call);
            return;
        }

        LocationManager manager = getLocationManager();
        String provider = getBestProvider(call.getBoolean("enableHighAccuracy", true));
        if (provider == null) {
            call.reject("No location provider available.");
            return;
        }

        if (trackingListener != null) {
            manager.removeUpdates(trackingListener);
            trackingListener = null;
        }

        final float distanceFilter = call.getFloat("distanceFilter", 0f);

        trackingListener = new LocationListener() {
            @Override
            public void onLocationChanged(android.location.Location location) {
                notifyListeners("locationUpdated", toPosition(location));
            }

            @Override
            public void onProviderDisabled(String provider) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }
        };

        manager.requestLocationUpdates(provider, 1000L, distanceFilter, trackingListener, Looper.getMainLooper());
        call.resolve();
    }

    @PluginMethod
    public void stopTracking(PluginCall call) {
        Intent serviceIntent = new Intent(getContext(), BackgroundLocationService.class);
        getContext().stopService(serviceIntent);

        if (trackingListener != null) {
            getLocationManager().removeUpdates(trackingListener);
            trackingListener = null;
        }
        call.resolve();
    }

    @Override
    protected void handleOnDestroy() {
        getContext().stopService(new Intent(getContext(), BackgroundLocationService.class));

        if (trackingListener != null) {
            getLocationManager().removeUpdates(trackingListener);
            trackingListener = null;
        }

        if (backgroundReceiver != null) {
            getContext().unregisterReceiver(backgroundReceiver);
            backgroundReceiver = null;
        }

        super.handleOnDestroy();
    }

    @PermissionCallback
    private void getCurrentPositionPermissionCallback(PluginCall call) {
        if (!hasRequiredPermissions()) {
            call.reject("Location permission was denied.");
            return;
        }
        getCurrentPosition(call);
    }

    @PermissionCallback
    private void startTrackingPermissionCallback(PluginCall call) {
        if (!hasRequiredPermissions()) {
            call.reject("Location permission was denied.");
            return;
        }
        startTracking(call);
    }

    private LocationManager getLocationManager() {
        if (locationManager == null) {
            locationManager = (LocationManager) getContext().getSystemService(android.content.Context.LOCATION_SERVICE);
        }
        return locationManager;
    }

    private String getBestProvider(boolean highAccuracy) {
        LocationManager manager = getLocationManager();
        Criteria criteria = new Criteria();
        criteria.setAccuracy(highAccuracy ? Criteria.ACCURACY_FINE : Criteria.ACCURACY_COARSE);
        criteria.setCostAllowed(false);

        String provider = manager.getBestProvider(criteria, true);
        if (provider != null) {
            return provider;
        }

        if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER;
        }

        if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER;
        }

        return null;
    }

    private android.location.Location getBestLastKnownLocation() {
        LocationManager manager = getLocationManager();
        android.location.Location best = null;

        for (String provider : manager.getProviders(true)) {
            android.location.Location candidate = manager.getLastKnownLocation(provider);
            if (candidate == null) {
                continue;
            }

            if (best == null) {
                best = candidate;
                continue;
            }

            if (candidate.getTime() > best.getTime()) {
                best = candidate;
                continue;
            }

            if (candidate.getAccuracy() < best.getAccuracy()) {
                best = candidate;
            }
        }

        return best;
    }

    private JSObject toPosition(android.location.Location location) {
        JSObject ret = new JSObject();
        ret.put("latitude", location.getLatitude());
        ret.put("longitude", location.getLongitude());
        ret.put("accuracy", location.getAccuracy());
        ret.put("altitude", location.hasAltitude() ? location.getAltitude() : null);
        ret.put("heading", location.hasBearing() ? location.getBearing() : null);
        ret.put("speed", location.hasSpeed() ? location.getSpeed() : null);

        long timestamp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? location.getTime()
            : System.currentTimeMillis();
        ret.put("timestamp", timestamp);

        return ret;
    }

    private void startBackgroundTracking(PluginCall call) {
        Intent serviceIntent = new Intent(getContext(), BackgroundLocationService.class);
        serviceIntent.putExtra(
            BackgroundLocationService.EXTRA_ENABLE_HIGH_ACCURACY,
            call.getBoolean("enableHighAccuracy", true)
        );
        serviceIntent.putExtra(
            BackgroundLocationService.EXTRA_DISTANCE_FILTER,
            call.getFloat("distanceFilter", 0f)
        );
        serviceIntent.putExtra(
            BackgroundLocationService.EXTRA_INTERVAL,
            (long) call.getInt("interval", 1000)
        );
        serviceIntent.putExtra(
            BackgroundLocationService.EXTRA_NOTIFICATION_TITLE,
            call.getString("notificationTitle", "Location tracking active")
        );
        serviceIntent.putExtra(
            BackgroundLocationService.EXTRA_NOTIFICATION_TEXT,
            call.getString("notificationText", "Tracking your location in background")
        );

        ContextCompat.startForegroundService(getContext(), serviceIntent);
        call.resolve();
    }

    private void registerBackgroundReceiver() {
        backgroundReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (!BackgroundLocationService.ACTION_LOCATION_UPDATE.equals(intent.getAction())) {
                    return;
                }

                String payload = intent.getStringExtra("data");
                if (payload == null || payload.isEmpty()) {
                    return;
                }

                try {
                    JSObject jsObject = new JSObject(new JSONObject(payload));
                    notifyListeners("locationUpdated", jsObject);
                } catch (JSONException ignored) {
                }
            }
        };

        IntentFilter filter = new IntentFilter(BackgroundLocationService.ACTION_LOCATION_UPDATE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getContext().registerReceiver(backgroundReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            getContext().registerReceiver(backgroundReceiver, filter);
        }
    }
}
