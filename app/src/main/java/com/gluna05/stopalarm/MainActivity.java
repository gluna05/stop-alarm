package com.gluna05.stopalarm;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

/** Main screen: the map to choose the stop, the distance and the start button. */
public class MainActivity extends Activity implements MapEventsReceiver {

	private MapView map;
	private TextView textStatus;
	private TextView textRadius;
	private SeekBar seekRadius;
	private Button button;

	private MyLocationNewOverlay myLocation;
	private Marker marker;
	private Polygon circle;

	private GeoPoint stop = null;
	private SharedPreferences prefs;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// needed to download the map from OpenStreetMap
		Configuration.getInstance().setUserAgentValue(getPackageName());
		setContentView(R.layout.activity_main);

		map = findViewById(R.id.map);
		textStatus = findViewById(R.id.status);
		textRadius = findViewById(R.id.radius_text);
		seekRadius = findViewById(R.id.radius_bar);
		button = findViewById(R.id.button);

		createMap();
		loadLastTrip();

		seekRadius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
				updateScreen();
			}

			@Override
			public void onStartTrackingTouch(SeekBar seekBar) {
			}

			@Override
			public void onStopTrackingTouch(SeekBar seekBar) {
			}
		});

		button.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				if (TripService.running) {
					stopService(new Intent(MainActivity.this, TripService.class));
				} else {
					startTrip();
				}
			}
		});

		if (!hasPermission()) askPermission();
	}

	private void createMap() {
		map.setTileSource(TileSourceFactory.MAPNIK);
		map.setMultiTouchControls(true);
		map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
		map.getController().setZoom(15.0);
		map.getController().setCenter(new GeoPoint(41.3874, 2.1686)); // Barcelona

		circle = new Polygon(map);
		circle.getFillPaint().setColor(Color.argb(50, 37, 125, 224));
		circle.getOutlinePaint().setColor(Color.rgb(37, 125, 224));
		circle.getOutlinePaint().setStrokeWidth(4);
		// without this you can't tap inside the circle
		circle.setOnClickListener(new Polygon.OnClickListener() {
			@Override
			public boolean onClick(Polygon polygon, MapView mapView, GeoPoint point) {
				return false;
			}
		});

		marker = new Marker(map);
		marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
		marker.setInfoWindow(null);

		myLocation = new MyLocationNewOverlay(new GpsMyLocationProvider(this), map);

		map.getOverlays().add(new MapEventsOverlay(this));
		map.getOverlays().add(myLocation);
		map.getOverlays().add(new CopyrightOverlay(this));
	}

	/** Shows the stop of the last trip, so you don't have to look for it every day. */
	private void loadLastTrip() {
		prefs = getSharedPreferences("last_trip", MODE_PRIVATE);
		seekRadius.setProgress(prefs.getInt("radius", 3));

		if (prefs.contains("lat")) {
			double lat = Double.parseDouble(prefs.getString("lat", "0"));
			double lon = Double.parseDouble(prefs.getString("lon", "0"));
			stop = new GeoPoint(lat, lon);
			map.getController().setCenter(stop);
		}
	}

	private void saveTrip() {
		SharedPreferences.Editor editor = prefs.edit();
		editor.putString("lat", String.valueOf(stop.getLatitude()));
		editor.putString("lon", String.valueOf(stop.getLongitude()));
		editor.putInt("radius", seekRadius.getProgress());
		editor.apply();
	}

	/** Distance in meters, from 200 to 2000. */
	private int getRadius() {
		return 200 + seekRadius.getProgress() * 100;
	}

	@Override
	public boolean singleTapConfirmedHelper(GeoPoint point) {
		if (TripService.running) return false;
		stop = point;
		updateScreen();
		return true;
	}

	@Override
	public boolean longPressHelper(GeoPoint point) {
		return false;
	}

	private void startTrip() {
		if (!hasPermission()) {
			Toast.makeText(this, R.string.need_location, Toast.LENGTH_LONG).show();
			askPermission();
			return;
		}

		LocationManager locationManager = getSystemService(LocationManager.class);
		if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
			Toast.makeText(this, R.string.turn_on_gps, Toast.LENGTH_LONG).show();
			startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
			return;
		}

		saveTrip();

		Intent intent = new Intent(this, TripService.class);
		intent.putExtra("lat", stop.getLatitude());
		intent.putExtra("lon", stop.getLongitude());
		intent.putExtra("radius", getRadius());
		startForegroundService(intent);
	}

	private boolean hasPermission() {
		return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
	}

	private void askPermission() {
		String[] permissions = {
			Manifest.permission.ACCESS_FINE_LOCATION,
			Manifest.permission.ACCESS_COARSE_LOCATION,
			Manifest.permission.POST_NOTIFICATIONS
		};
		requestPermissions(permissions, 1);
	}

	private void updateScreen() {
		map.getOverlays().remove(circle);
		map.getOverlays().remove(marker);

		if (stop != null) {
			circle.setPoints(Polygon.pointsAsCircle(stop, getRadius()));
			marker.setPosition(stop);
			map.getOverlays().add(circle);
			map.getOverlays().add(marker);
		}
		map.invalidate();

		textRadius.setText(getString(R.string.wake_me_at, getRadius()));

		if (TripService.running) {
			textStatus.setText(TripService.message);
			button.setText(R.string.stop);
			button.setEnabled(true);
			seekRadius.setEnabled(false);
		} else {
			button.setText(R.string.start);
			seekRadius.setEnabled(true);

			if (stop == null) {
				textStatus.setText(R.string.choose_stop);
				button.setEnabled(false);
			} else {
				textStatus.setText(R.string.ready);
				button.setEnabled(true);
			}
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		map.onResume();
		if (hasPermission()) myLocation.enableMyLocation();

		TripService.onChange = new Runnable() {
			@Override
			public void run() {
				updateScreen();
			}
		};
		updateScreen();
	}

	@Override
	protected void onPause() {
		super.onPause();
		TripService.onChange = null;
		myLocation.disableMyLocation();
		map.onPause();
	}
}
