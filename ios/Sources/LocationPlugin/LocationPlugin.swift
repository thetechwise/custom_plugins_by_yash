import Foundation
import Capacitor
import CoreLocation

/**
 * Please read the Capacitor iOS Plugin Development Guide
 * here: https://capacitorjs.com/docs/plugins/ios
 */
@objc(LocationPlugin)
public class LocationPlugin: CAPPlugin, CAPBridgedPlugin, CLLocationManagerDelegate {
    public let identifier = "LocationPlugin"
    public let jsName = "Location"
    public let pluginMethods: [CAPPluginMethod] = [
        CAPPluginMethod(name: "getCurrentPosition", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "startTracking", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "stopTracking", returnType: CAPPluginReturnPromise)
    ]
    private let manager = CLLocationManager()
    private var pendingAuthorizationCall: CAPPluginCall?
    private var pendingAuthorizationAction: String?
    private var pendingCurrentPositionCall: CAPPluginCall?
    private var pendingBackgroundRequest = false
    private var isTracking = false

    public override func load() {
        manager.delegate = self
        manager.activityType = .otherNavigation
    }

    @objc func getCurrentPosition(_ call: CAPPluginCall) {
        guard ensurePermission(for: call, action: "getCurrentPosition") else {
            return
        }

        pendingCurrentPositionCall = call
        manager.requestLocation()
    }

    @objc func startTracking(_ call: CAPPluginCall) {
        let background = call.getBool("background") ?? false

        guard ensurePermission(for: call, action: "startTracking", background: background) else {
            return
        }

        let enableHighAccuracy = call.getBool("enableHighAccuracy") ?? true
        manager.desiredAccuracy = enableHighAccuracy ? kCLLocationAccuracyBest : kCLLocationAccuracyHundredMeters

        if let distanceFilter = call.getDouble("distanceFilter") {
            manager.distanceFilter = distanceFilter
        } else {
            manager.distanceFilter = kCLDistanceFilterNone
        }

        manager.pausesLocationUpdatesAutomatically = false
        if #available(iOS 9.0, *) {
            manager.allowsBackgroundLocationUpdates = background
        }

        isTracking = true
        manager.startUpdatingLocation()
        call.resolve()
    }

    @objc func stopTracking(_ call: CAPPluginCall) {
        isTracking = false
        manager.stopUpdatingLocation()
        if #available(iOS 9.0, *) {
            manager.allowsBackgroundLocationUpdates = false
        }
        call.resolve()
    }

    public func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        guard let call = pendingAuthorizationCall, let action = pendingAuthorizationAction else {
            return
        }

        switch manager.authorizationStatus {
        case .authorizedAlways, .authorizedWhenInUse:
            pendingAuthorizationCall = nil
            pendingAuthorizationAction = nil
            if action == "getCurrentPosition" {
                getCurrentPosition(call)
            } else if action == "startTracking" {
                startTracking(call)
            }
        case .denied, .restricted:
            pendingAuthorizationCall = nil
            pendingAuthorizationAction = nil
            call.reject("Location permission was denied.")
        case .notDetermined:
            break
        @unknown default:
            pendingAuthorizationCall = nil
            pendingAuthorizationAction = nil
            call.reject("Unknown location authorization status.")
        }
    }

    public func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let location = locations.last else {
            return
        }

        let payload = toPosition(location)

        if let pendingCall = pendingCurrentPositionCall {
            pendingCurrentPositionCall = nil
            pendingCall.resolve(payload)
        }

        if isTracking {
            notifyListeners("locationUpdated", data: payload)
        }
    }

    public func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        if let pendingCall = pendingCurrentPositionCall {
            pendingCurrentPositionCall = nil
            pendingCall.reject(error.localizedDescription)
        }
    }

    private func ensurePermission(for call: CAPPluginCall, action: String, background: Bool = false) -> Bool {
        if action == "startTracking" {
            pendingBackgroundRequest = background
        }

        switch manager.authorizationStatus {
        case .authorizedAlways:
            return true
        case .authorizedWhenInUse:
            if action == "startTracking" && pendingBackgroundRequest {
                pendingAuthorizationCall = call
                pendingAuthorizationAction = action
                manager.requestAlwaysAuthorization()
                return false
            }
            return true
        case .notDetermined:
            pendingAuthorizationCall = call
            pendingAuthorizationAction = action
            if action == "startTracking" && pendingBackgroundRequest {
                manager.requestAlwaysAuthorization()
            } else {
                manager.requestWhenInUseAuthorization()
            }
            return false
        case .denied, .restricted:
            call.reject("Location permission was denied.")
            return false
        @unknown default:
            call.reject("Unknown location authorization status.")
            return false
        }
    }

    private func toPosition(_ location: CLLocation) -> [String: Any] {
        var altitude: Double?
        if location.verticalAccuracy >= 0 {
            altitude = location.altitude
        }

        var heading: Double?
        if location.course >= 0 {
            heading = location.course
        }

        var speed: Double?
        if location.speed >= 0 {
            speed = location.speed
        }

        return [
            "latitude": location.coordinate.latitude,
            "longitude": location.coordinate.longitude,
            "accuracy": location.horizontalAccuracy,
            "altitude": altitude as Any,
            "heading": heading as Any,
            "speed": speed as Any,
            "timestamp": Int(location.timestamp.timeIntervalSince1970 * 1000)
        ]
    }
}
