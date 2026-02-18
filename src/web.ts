import { WebPlugin } from '@capacitor/core';

import type { LocationPlugin, LocationPosition, PositionOptions, StartTrackingOptions } from './definitions';

export class LocationWeb extends WebPlugin implements LocationPlugin {
  private watchId: number | null = null;

  async getCurrentPosition(options?: PositionOptions): Promise<LocationPosition> {
    if (!navigator?.geolocation) {
      throw this.unavailable('Geolocation API is not available on this device.');
    }

    return new Promise((resolve, reject) => {
      navigator.geolocation.getCurrentPosition(
        (position) => resolve(this.toLocationPosition(position)),
        (error) => reject(new Error(error.message)),
        {
          enableHighAccuracy: options?.enableHighAccuracy ?? true,
          timeout: options?.timeout ?? 10000,
        },
      );
    });
  }

  async startTracking(options?: StartTrackingOptions): Promise<void> {
    if (!navigator?.geolocation) {
      throw this.unavailable('Geolocation API is not available on this device.');
    }

    if (this.watchId !== null) {
      navigator.geolocation.clearWatch(this.watchId);
      this.watchId = null;
    }

    this.watchId = navigator.geolocation.watchPosition(
      (position) => {
        const payload = this.toLocationPosition(position);
        void this.notifyListeners('locationUpdated', payload);
      },
      () => {
        return;
      },
      {
        enableHighAccuracy: options?.enableHighAccuracy ?? true,
        timeout: options?.timeout ?? 10000,
        maximumAge: 0,
      },
    );
  }

  async stopTracking(): Promise<void> {
    if (this.watchId !== null) {
      navigator.geolocation.clearWatch(this.watchId);
      this.watchId = null;
    }
  }

  private toLocationPosition(position: GeolocationPosition): LocationPosition {
    return {
      latitude: position.coords.latitude,
      longitude: position.coords.longitude,
      accuracy: position.coords.accuracy,
      altitude: position.coords.altitude,
      heading: position.coords.heading,
      speed: position.coords.speed,
      timestamp: position.timestamp,
    };
  }
}
