package com.dev.location;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.location.Criteria;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

import com.getcapacitor.JSObject;

public class BackgroundLocationService extends Service {

    public static final String ACTION_LOCATION_UPDATE = "com.dev.location.BACKGROUND_LOCATION_UPDATE";
    public static final String EXTRA_ENABLE_HIGH_ACCURACY = "enableHighAccuracy";
    public static final String EXTRA_DISTANCE_FILTER = "distanceFilter";
    public static final String EXTRA_INTERVAL = "interval";
    public static final String EXTRA_NOTIFICATION_TITLE = "notificationTitle";
    public static final String EXTRA_NOTIFICATION_TEXT = "notificationText";

    private static final String CHANNEL_ID = "location_tracking_channel";
    private static final int NOTIFICATION_ID = 4542;

    private LocationManager locationManager;
    private LocationListener locationListener;

    @Override
    public void onCreate() {
        super.onCreate();
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            return START_STICKY;
        }

        boolean enableHighAccuracy = intent.getBooleanExtra(EXTRA_ENABLE_HIGH_ACCURACY, true);
        float distanceFilter = intent.getFloatExtra(EXTRA_DISTANCE_FILTER, 0f);
        long interval = intent.getLongExtra(EXTRA_INTERVAL, 1000L);
        String notificationTitle = intent.getStringExtra(EXTRA_NOTIFICATION_TITLE);
        String notificationText = intent.getStringExtra(EXTRA_NOTIFICATION_TEXT);

        Notification notification = buildNotification(notificationTitle, notificationText);
        startForeground(NOTIFICATION_ID, notification);

        startLocationUpdates(enableHighAccuracy, distanceFilter, interval);

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (locationListener != null && locationManager != null) {
            locationManager.removeUpdates(locationListener);
            locationListener = null;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startLocationUpdates(boolean highAccuracy, float distanceFilter, long interval) {
        if (locationManager == null) {
            return;
        }

        String provider = getBestProvider(highAccuracy);
        if (provider == null) {
            stopSelf();
            return;
        }

        if (locationListener != null) {
            locationManager.removeUpdates(locationListener);
            locationListener = null;
        }

        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(android.location.Location location) {
                Intent broadcast = new Intent(ACTION_LOCATION_UPDATE);
                broadcast.putExtra("data", toPosition(location).toString());
                sendBroadcast(broadcast);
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

        try {
            locationManager.requestLocationUpdates(provider, interval, distanceFilter, locationListener, Looper.getMainLooper());
        } catch (SecurityException ignored) {
            stopSelf();
        } catch (IllegalArgumentException ignored) {
            stopSelf();
        }
    }

    private String getBestProvider(boolean highAccuracy) {
        Criteria criteria = new Criteria();
        criteria.setAccuracy(highAccuracy ? Criteria.ACCURACY_FINE : Criteria.ACCURACY_COARSE);
        criteria.setCostAllowed(false);

        String provider = locationManager.getBestProvider(criteria, true);
        if (provider != null) {
            return provider;
        }

        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER;
        }

        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER;
        }

        return null;
    }

    private Notification buildNotification(String title, String text) {
        String finalTitle = title == null || title.isEmpty() ? "Location tracking active" : title;
        String finalText = text == null || text.isEmpty() ? "Tracking your location in background" : text;

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Location Tracking",
                NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Shows status of background location tracking");
            notificationManager.createNotificationChannel(channel);
        }

        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(finalTitle)
            .setContentText(finalText)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build();
    }

    private JSObject toPosition(android.location.Location location) {
        JSObject ret = new JSObject();
        ret.put("latitude", location.getLatitude());
        ret.put("longitude", location.getLongitude());
        ret.put("accuracy", location.getAccuracy());
        ret.put("altitude", location.hasAltitude() ? location.getAltitude() : null);
        ret.put("heading", location.hasBearing() ? location.getBearing() : null);
        ret.put("speed", location.hasSpeed() ? location.getSpeed() : null);
        ret.put("timestamp", location.getTime());
        return ret;
    }
}
