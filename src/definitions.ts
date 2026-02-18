import type { PluginListenerHandle } from '@capacitor/core';

export interface PositionOptions {
  enableHighAccuracy?: boolean;
  timeout?: number;
}

export interface StartTrackingOptions extends PositionOptions {
  distanceFilter?: number;
  interval?: number;
  background?: boolean;
  notificationTitle?: string;
  notificationText?: string;
}

export interface LocationPosition {
  latitude: number;
  longitude: number;
  accuracy: number;
  altitude: number | null;
  heading: number | null;
  speed: number | null;
  timestamp: number;
}

export interface LocationPlugin {
  getCurrentPosition(options?: PositionOptions): Promise<LocationPosition>;
  startTracking(options?: StartTrackingOptions): Promise<void>;
  stopTracking(): Promise<void>;
  addListener(
    eventName: 'locationUpdated',
    listenerFunc: (position: LocationPosition) => void,
  ): Promise<PluginListenerHandle>;
  removeAllListeners(): Promise<void>;
}
