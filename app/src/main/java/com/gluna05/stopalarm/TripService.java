package com.gluna05.stopalarm;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** Service that follows the trip with the screen off and plays the alarm. */
public class TripService extends Service implements LocationListener {

	private static final int GPS_TIMEOUT = 5 * 60 * 1000;

	// MainActivity reads these to update the screen
	static boolean running = false;
	static String message = "";
	static Runnable onChange = null;

	private LocationManager locationManager;
	private NotificationManager notificationManager;
	private PowerManager.WakeLock wakeLock;
	private MediaPlayer player;
	private Vibrator vibrator;

	private Location stop = new Location("stop");
	private int radius;
	private int waitTime;
	private boolean ringing = false;

	// if we lose the GPS it is better to wake up
	private Handler handler = new Handler(Looper.getMainLooper());
	private Runnable gpsLost = new Runnable() {
		@Override
		public void run() {
			ring(getString(R.string.gps_lost));
		}
	};

	@Override
	public void onCreate() {
		locationManager = getSystemService(LocationManager.class);
		notificationManager = getSystemService(NotificationManager.class);
		vibrator = getSystemService(Vibrator.class);

		PowerManager powerManager = getSystemService(PowerManager.class);
		wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "stopalarm:trip");

		NotificationChannel trip = new NotificationChannel("trip", getString(R.string.channel_trip), NotificationManager.IMPORTANCE_LOW);
		notificationManager.createNotificationChannel(trip);

		NotificationChannel alarm = new NotificationChannel("alarm", getString(R.string.channel_alarm), NotificationManager.IMPORTANCE_HIGH);
		alarm.setSound(null, null);
		notificationManager.createNotificationChannel(alarm);
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		// button "Stop" of the notification
		if (intent == null || "stop".equals(intent.getAction())) {
			stopSelf();
			return START_NOT_STICKY;
		}

		stop.setLatitude(intent.getDoubleExtra("lat", 0));
		stop.setLongitude(intent.getDoubleExtra("lon", 0));
		radius = intent.getIntExtra("radius", 500);

		running = true;
		message = getString(R.string.searching_gps);
		startForeground(1, createNotification("trip"), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);

		wakeLock.acquire(6 * 60 * 60 * 1000);
		handler.postDelayed(gpsLost, GPS_TIMEOUT);
		requestLocation(3);
		updateScreen();
		return START_NOT_STICKY;
	}

	/** Asks for the location every few seconds. The permission is checked in MainActivity. */
	@SuppressLint("MissingPermission")
	private void requestLocation(int seconds) {
		waitTime = seconds;
		locationManager.removeUpdates(this);
		locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, seconds * 1000, 0, this);
	}

	@Override
	public void onLocationChanged(Location location) {
		if (ringing) return;
		if (location.getAccuracy() > 200) return;

		handler.removeCallbacks(gpsLost);
		handler.postDelayed(gpsLost, GPS_TIMEOUT);

		float distance = location.distanceTo(stop);

		if (Trip.hasArrived(distance, radius)) {
			ring(getString(R.string.arriving));
			return;
		}

		int newWaitTime = Trip.waitTime(distance, radius);
		if (newWaitTime != waitTime) {
			requestLocation(newWaitTime);
		}

		message = getString(R.string.distance_left, distance / 1000);
		notificationManager.notify(1, createNotification("trip"));
		updateScreen();
	}

	@Override
	public void onProviderEnabled(String provider) {
	}

	@Override
	public void onProviderDisabled(String provider) {
		ring(getString(R.string.gps_lost));
	}

	/** Plays the alarm until the user stops it. */
	private void ring(String text) {
		if (ringing) return;
		ringing = true;
		message = text;

		locationManager.removeUpdates(this);
		handler.removeCallbacks(gpsLost);

		// the alarm volume could be very low
		AudioManager audioManager = getSystemService(AudioManager.class);
		int volume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) * 3 / 4;
		if (audioManager.getStreamVolume(AudioManager.STREAM_ALARM) < volume) {
			audioManager.setStreamVolume(AudioManager.STREAM_ALARM, volume, 0);
		}

		AudioAttributes attributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
		player = MediaPlayer.create(this, R.raw.alarm, attributes, audioManager.generateAudioSessionId());
		if (player != null) {
			player.setLooping(true);
			player.start();
		}

		long[] pattern = {0, 600, 400};
		vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), attributes);

		startForeground(2, createNotification("alarm"), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
		updateScreen();
	}

	private Notification createNotification(String channel) {
		Intent openIntent = new Intent(this, MainActivity.class);
		PendingIntent open = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE);

		Intent stopIntent = new Intent(this, TripService.class);
		stopIntent.setAction("stop");
		PendingIntent stopTrip = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE);

		Notification.Builder builder = new Notification.Builder(this, channel);
		builder.setSmallIcon(R.drawable.ic_bell);
		builder.setContentTitle(getString(R.string.app_name));
		builder.setContentText(message);
		builder.setContentIntent(open);
		builder.setOngoing(true);
		builder.setVisibility(Notification.VISIBILITY_PUBLIC);
		builder.addAction(new Notification.Action.Builder(null, getString(R.string.stop), stopTrip).build());

		if (channel.equals("alarm")) {
			builder.setCategory(Notification.CATEGORY_ALARM);
		}
		return builder.build();
	}

	private void updateScreen() {
		if (onChange != null) onChange.run();
	}

	@Override
	public void onDestroy() {
		handler.removeCallbacks(gpsLost);
		locationManager.removeUpdates(this);
		vibrator.cancel();
		if (player != null) player.release();
		if (wakeLock.isHeld()) wakeLock.release();

		running = false;
		message = "";
		updateScreen();
	}

	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}
}
