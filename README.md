# com-codebyash-location

Tracking

## Install

```bash
npm install com-codebyash-location
npx cap sync
```

## Setup

- iOS: Add `NSLocationWhenInUseUsageDescription` to your app `Info.plist`.
- iOS (background tracking): Add `NSLocationAlwaysAndWhenInUseUsageDescription` and enable `UIBackgroundModes` with `location` in your app `Info.plist`.
- Android: Runtime location permission is requested by the plugin when needed.
- Android (background tracking): the plugin uses a foreground service and persistent notification when `startTracking({ background: true })` is used.

## Quick Usage

```ts
import { Location } from 'com-codebyash-location';

const current = await Location.getCurrentPosition({
	enableHighAccuracy: true,
	timeout: 10000,
});

const listener = await Location.addListener('locationUpdated', (position) => {
	console.log('Tracked position:', position);
});

await Location.startTracking({
	enableHighAccuracy: true,
	distanceFilter: 5,
});

// Stop whenever needed
await Location.stopTracking();
await listener.remove();
```

## API

<docgen-index>

* [`getCurrentPosition(...)`](#getcurrentposition)
* [`startTracking(...)`](#starttracking)
* [`stopTracking()`](#stoptracking)
* [`addListener('locationUpdated', ...)`](#addlistenerlocationupdated-)
* [`removeAllListeners()`](#removealllisteners)
* [Interfaces](#interfaces)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### getCurrentPosition(...)

```typescript
getCurrentPosition(options?: PositionOptions | undefined) => Promise<LocationPosition>
```

| Param         | Type                                                        |
| ------------- | ----------------------------------------------------------- |
| **`options`** | <code><a href="#positionoptions">PositionOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#locationposition">LocationPosition</a>&gt;</code>

--------------------


### startTracking(...)

```typescript
startTracking(options?: StartTrackingOptions | undefined) => Promise<void>
```

| Param         | Type                                                                  |
| ------------- | --------------------------------------------------------------------- |
| **`options`** | <code><a href="#starttrackingoptions">StartTrackingOptions</a></code> |

--------------------


### stopTracking()

```typescript
stopTracking() => Promise<void>
```

--------------------


### addListener('locationUpdated', ...)

```typescript
addListener(eventName: 'locationUpdated', listenerFunc: (position: LocationPosition) => void) => Promise<PluginListenerHandle>
```

| Param              | Type                                                                                 |
| ------------------ | ------------------------------------------------------------------------------------ |
| **`eventName`**    | <code>'locationUpdated'</code>                                                       |
| **`listenerFunc`** | <code>(position: <a href="#locationposition">LocationPosition</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### removeAllListeners()

```typescript
removeAllListeners() => Promise<void>
```

--------------------


### Interfaces


#### LocationPosition

| Prop            | Type                        |
| --------------- | --------------------------- |
| **`latitude`**  | <code>number</code>         |
| **`longitude`** | <code>number</code>         |
| **`accuracy`**  | <code>number</code>         |
| **`altitude`**  | <code>number \| null</code> |
| **`heading`**   | <code>number \| null</code> |
| **`speed`**     | <code>number \| null</code> |
| **`timestamp`** | <code>number</code>         |


#### PositionOptions

| Prop                     | Type                 |
| ------------------------ | -------------------- |
| **`enableHighAccuracy`** | <code>boolean</code> |
| **`timeout`**            | <code>number</code>  |


#### StartTrackingOptions

| Prop                    | Type                 |
| ----------------------- | -------------------- |
| **`distanceFilter`**    | <code>number</code>  |
| **`interval`**          | <code>number</code>  |
| **`background`**        | <code>boolean</code> |
| **`notificationTitle`** | <code>string</code>  |
| **`notificationText`**  | <code>string</code>  |


#### PluginListenerHandle

| Prop         | Type                                      |
| ------------ | ----------------------------------------- |
| **`remove`** | <code>() =&gt; Promise&lt;void&gt;</code> |

</docgen-api>
