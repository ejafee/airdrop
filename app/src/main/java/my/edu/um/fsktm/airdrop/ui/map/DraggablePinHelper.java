package my.edu.um.fsktm.airdrop.ui.map;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

public final class DraggablePinHelper {

    // Tells the other screen where the pin now is
    public interface OnPinMovedListener {
        void onPinMoved(double latitude, double longitude);
    }

    // "static" = can be used without creating a DraggablePinHelper first
    public static Marker enableDraggablePin(MapView map, double startLat, double startLng,
                                            OnPinMovedListener listener) {
        Marker pin = new Marker(map);
        pin.setPosition(new GeoPoint(startLat, startLng));
        pin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM); // pin tip marks the spot
        pin.setDraggable(true);                                    // long-press, then drag

        // Way 1: drag the pin
        pin.setOnMarkerDragListener(new Marker.OnMarkerDragListener() {
            @Override public void onMarkerDragStart(Marker marker) { }
            @Override public void onMarkerDrag(Marker marker) { }
            @Override public void onMarkerDragEnd(Marker marker) {
                listener.onPinMoved(marker.getPosition().getLatitude(),
                        marker.getPosition().getLongitude());
            }
        });

        // Way 2: tap anywhere on the map
        MapEventsOverlay taps = new MapEventsOverlay(new MapEventsReceiver() {
            @Override public boolean singleTapConfirmedHelper(GeoPoint point) {
                pin.setPosition(point);
                map.invalidate();   // redraw
                listener.onPinMoved(point.getLatitude(), point.getLongitude());
                return true;
            }
            @Override public boolean longPressHelper(GeoPoint point) {
                return false;
            }
        });

        map.getOverlays().add(taps);
        map.getOverlays().add(pin);
        map.invalidate();
        return pin;
    }
}