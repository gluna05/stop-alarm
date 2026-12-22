package com.gluna05.stopalarm;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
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
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.util.ArrayList;
import java.util.List;

/** Main screen: the map to choose the stop, the distance and the start button. */
public class MainActivity extends Activity implements MapEventsReceiver {

	private MapView map;
	private TextView textStatus;
	private TextView textRadius;
	private SeekBar seekRadius;
	private Button button;
	private Button buttonLines;
	private Button buttonFavourites;

	private MyLocationNewOverlay myLocation;
	private Marker marker;
	private Polygon circle;
	private Polyline route;
	private List<Marker> routeStops = new ArrayList<>();

	private GeoPoint stop = null;
	private String stopName = ""; // empty if the stop was chosen on the map
	private SharedPreferences prefs;
	private Favourites favourites;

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
		buttonLines = findViewById(R.id.button_lines);
		buttonFavourites = findViewById(R.id.button_favourites);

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

		buttonLines.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				startActivityForResult(new Intent(MainActivity.this, LinesActivity.class), 1);
			}
		});

		buttonFavourites.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				showFavourites();
			}
		});

		if (!hasPermission()) askPermission();
	}

	/** Receives the stop chosen in LinesActivity. */
	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		if (resultCode != RESULT_OK) return;

		drawRoute(data.getStringArrayExtra("names"), data.getDoubleArrayExtra("lats"), data.getDoubleArrayExtra("lons"));
		chooseStop(new Stop(data.getStringExtra("name"), data.getDoubleExtra("lat", 0), data.getDoubleExtra("lon", 0)));
		map.getController().setCenter(stop);
	}

	private void chooseStop(Stop newStop) {
		stop = new GeoPoint(newStop.getLat(), newStop.getLon());
		stopName = newStop.getName();
		updateScreen();
	}

	private void removeRoute() {
		map.getOverlays().remove(route);
		map.getOverlays().removeAll(routeStops);
		routeStops.clear();
	}

	/** Draws the line of the bus. The stops can be tapped to choose them. */
	private void drawRoute(String[] names, double[] lats, double[] lons) {
		removeRoute();

		List<GeoPoint> points = new ArrayList<>();
		for (int i = 0; i < names.length; i++) {
			final Stop routeStop = new Stop(names[i], lats[i], lons[i]);
			GeoPoint point = new GeoPoint(lats[i], lons[i]);
			points.add(point);

			Marker m = new Marker(map);
			m.setPosition(point);
			m.setIcon(getDrawable(R.drawable.ic_stop));
			m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
			m.setInfoWindow(null);
			m.setOnMarkerClickListener(new Marker.OnMarkerClickListener() {
				@Override
				public boolean onMarkerClick(Marker marker, MapView mapView) {
					if (!TripService.running) chooseStop(routeStop);
					return true;
				}
			});
			routeStops.add(m);
		}

		route.setPoints(points);
		map.getOverlays().add(route);
		map.getOverlays().addAll(routeStops);
	}

	/** List of favourite stops, with a button to save or delete the current one. */
	private void showFavourites() {
		final List<Stop> stops = favourites.getStops();
		String[] names = new String[stops.size()];
		for (int i = 0; i < names.length; i++) {
			names[i] = stops.get(i).getName();
		}

		AlertDialog.Builder builder = new AlertDialog.Builder(this);
		if (stops.isEmpty()) {
			builder.setTitle(R.string.no_favourites);
		} else {
			builder.setTitle(R.string.favourites);
		}
		builder.setItems(names, new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int position) {
				removeRoute();
				chooseStop(stops.get(position));
				map.getController().setCenter(stop);
			}
		});
		builder.setNegativeButton(R.string.close, null);

		// the points of the map don't have a name, so they can't be saved
		if (stop != null && !stopName.isEmpty()) {
			final Stop current = new Stop(stopName, stop.getLatitude(), stop.getLongitude());
			final boolean saved = favourites.contains(current);
			int text = R.string.save_stop;
			if (saved) text = R.string.delete_stop;

			builder.setPositiveButton(text, new DialogInterface.OnClickListener() {
				@Override
				public void onClick(DialogInterface dialog, int which) {
					if (saved) {
						favourites.remove(current);
					} else {
						favourites.add(current);
					}
					prefs.edit().putString("favourites", favourites.toText()).apply();
				}
			});
		}
		builder.show();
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

		route = new Polyline(map);
		route.getOutlinePaint().setColor(Color.rgb(15, 74, 150));
		route.getOutlinePaint().setStrokeWidth(10);
		route.setInfoWindow(null);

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
		favourites = new Favourites(prefs.getString("favourites", ""));

		if (prefs.contains("lat")) {
			double lat = Double.parseDouble(prefs.getString("lat", "0"));
			double lon = Double.parseDouble(prefs.getString("lon", "0"));
			stop = new GeoPoint(lat, lon);
			stopName = prefs.getString("name", "");
			map.getController().setCenter(stop);
		}
	}

	private void saveTrip() {
		SharedPreferences.Editor editor = prefs.edit();
		editor.putString("lat", String.valueOf(stop.getLatitude()));
		editor.putString("lon", String.valueOf(stop.getLongitude()));
		editor.putString("name", stopName);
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
		stopName = "";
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
			buttonLines.setEnabled(false);
			buttonFavourites.setEnabled(false);
			seekRadius.setEnabled(false);
		} else {
			button.setText(R.string.start);
			buttonLines.setEnabled(true);
			buttonFavourites.setEnabled(true);
			seekRadius.setEnabled(true);

			if (stop == null) {
				textStatus.setText(R.string.choose_stop);
				button.setEnabled(false);
			} else {
				if (stopName.isEmpty()) {
					textStatus.setText(R.string.ready);
				} else {
					textStatus.setText(stopName);
				}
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
