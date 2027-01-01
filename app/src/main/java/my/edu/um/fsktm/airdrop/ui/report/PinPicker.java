package my.edu.um.fsktm.airdrop.ui.report;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import androidx.core.content.ContextCompat;
import my.edu.um.fsktm.airdrop.R;
import org.osmdroid.api.IGeoPoint;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

/** The small map on the Report screen. Drag the pin, or tap the map, to correct GPS drift. */
final class PinPicker {

    interface OnPinMoved {
        void onPinMoved(double latitude, double longitude);
    }

    private static final double START_ZOOM = 18.5;
    private static final double CAMPUS_ZOOM = 16;

    private final MapView map;
    private final DraggablePin pin;
    private final OnPinMoved listener;
    private OnPinMoved dragPreviewListener;

    /** osmdroid reads its settings while a MapView is created, so call this before inflating the layout. */
    static void configure(Context context) {
        Context app = context.getApplicationContext();
        Configuration.getInstance().load(app, app.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(app.getPackageName()); // the tile server asks who we are
    }

    @SuppressLint("ClickableViewAccessibility") // the listener only stops the form from scrolling
    PinPicker(MapView map, double latitude, double longitude, OnPinMoved listener) {
        this.map = map;
        this.listener = listener;
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setTilesScaledToDpi(true);
        map.setMultiTouchControls(true);
        map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        map.setMinZoomLevel(CAMPUS_ZOOM);
        map.setScrollableAreaLimitDouble(
                new BoundingBox(CampusArea.NORTH, CampusArea.EAST, CampusArea.SOUTH, CampusArea.WEST));
        map.getController().setZoom(START_ZOOM);
        map.setOnTouchListener((view, event) -> {
            view.getParent().requestDisallowInterceptTouchEvent(true);
            return false;
        });

        pin = new DraggablePin(map);
        map.getOverlays().add(new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint point) {
                pin.moveTo(point);
                pin.reportPosition();
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint point) {
                return false;
            }
        }));
        map.getOverlays().add(new CopyrightOverlay(map.getContext())); // OpenStreetMap's licence asks for this
        map.getOverlays().add(pin);
        moveTo(latitude, longitude);
    }

    /** Optional callback fired continuously while dragging so UI can show live coordinates. */
    void setOnPinDraggingListener(OnPinMoved dragPreviewListener) {
        this.dragPreviewListener = dragPreviewListener;
    }

    /** Moves the pin and the map without telling the listener, for example after a GPS fix. */
    void moveTo(double latitude, double longitude) {
        GeoPoint point = new GeoPoint(latitude, longitude);
        pin.moveTo(point);
        map.getController().setCenter(point);
    }

    /** osmdroid's own marker only drags after a long press. This one follows the finger at once. */
    private final class DraggablePin extends Marker {

        private final float touchRadius;
        private boolean dragging;
        private float grabX;
        private float grabY;

        DraggablePin(MapView map) {
            super(map);
            Context context = map.getContext();
            touchRadius = 32 * context.getResources().getDisplayMetrics().density;
            setIcon(drawPin(context));
            setAnchor(ANCHOR_CENTER, ANCHOR_BOTTOM); // the tip marks the spot
            setInfoWindow(null);
        }

        void moveTo(IGeoPoint point) {
            setPosition(new GeoPoint(point.getLatitude(), point.getLongitude()));
            map.invalidate();
        }

        void reportPosition() {
            listener.onPinMoved(getPosition().getLatitude(), getPosition().getLongitude());
        }

        @Override
        public boolean onTouchEvent(MotionEvent event, MapView mapView) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    Point tip = mapView.getProjection().toPixels(getPosition(), null);
                    grabX = tip.x - event.getX();
                    grabY = tip.y - event.getY();
                    float headY = tip.y - getIcon().getIntrinsicHeight() / 2f;
                    dragging = Math.hypot(grabX, headY - event.getY()) <= touchRadius;
                    if (dragging) reportPosition(); // from here on a late GPS fix may not pull the pin away
                    return dragging;
                case MotionEvent.ACTION_MOVE:
                    if (dragging) {
                        // Keep the tip on the visible map, and keep the gap to the finger so it does not jump.
                        int x = (int) Math.max(0, Math.min(mapView.getWidth(), event.getX() + grabX));
                        int y = (int) Math.max(0, Math.min(mapView.getHeight(), event.getY() + grabY));
                        moveTo(mapView.getProjection().fromPixels(x, y));
                        if (dragPreviewListener != null) {
                            IGeoPoint pos = getPosition();
                            dragPreviewListener.onPinMoved(pos.getLatitude(), pos.getLongitude());
                        }
                    }
                    return dragging;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (!dragging) return false;
                    dragging = false;
                    reportPosition();
                    return true;
                default:
                    return dragging;
            }
        }
    }

    private static Drawable drawPin(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        float radius = 17 * dp;
        float height = 46 * dp;
        Bitmap bitmap = Bitmap.createBitmap((int) (radius * 2), (int) height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(ContextCompat.getColor(context, R.color.primary_blue));
        Path tip = new Path();
        tip.moveTo(radius * 0.2f, radius * 1.55f);
        tip.lineTo(radius * 1.8f, radius * 1.55f);
        tip.lineTo(radius, height);
        tip.close();
        canvas.drawPath(tip, paint);
        canvas.drawCircle(radius, radius, radius, paint);

        paint.setColor(ContextCompat.getColor(context, R.color.surface_white));
        canvas.drawCircle(radius, radius, radius * 0.4f, paint);
        return new BitmapDrawable(context.getResources(), bitmap);
    }
}
