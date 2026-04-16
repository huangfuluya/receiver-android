/*
 * Open Drone ID on Open Street Map(OSM) Example.
 *
 * SPDX-License-Identifier: Apache-2.0
 *
 * Writeing: GANCHI
 * TWITTER: @_ganchi
 * https://ganchi.rdy.jp/
 * Produced by Mac@Multiprotocol
 */

package org.opendroneid.android.app;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import org.opendroneid.android.R;
import org.opendroneid.android.data.AircraftObject;
import org.opendroneid.android.data.LocationData;
import org.opendroneid.android.data.SystemData;
import org.opendroneid.android.data.Util;
import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.compass.CompassOverlay;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.IMyLocationConsumer;
import org.osmdroid.views.overlay.mylocation.IMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

public class AircraftOsMapView extends Fragment {
    private static final double P_DEFAULT_LATITUDE = 39.9042;   // Beijing
    private static final double P_DEFAULT_LONGITUDE = 116.4074; // Beijing
    private static final double P_DEFAULT_ZOOM = 5.0;
    private static final double PI = Math.PI;
    private static final double GCJ02_A = 6378245.0;
    private static final double GCJ02_EE = 0.00669342162296594323;

    private static final OnlineTileSourceBase GAODE_TILE_SOURCE = new OnlineTileSourceBase(
            "GAODE",
            3,
            20,
            256,
            ".png",
            new String[] {
                    "https://webrd01.is.autonavi.com/appmaptile?",
                    "https://webrd02.is.autonavi.com/appmaptile?",
                    "https://webrd03.is.autonavi.com/appmaptile?",
                    "https://webrd04.is.autonavi.com/appmaptile?"
            }) {
        @Override
        public String getTileURLString(long pMapTileIndex) {
            return getBaseUrl() +
                    "x=" + MapTileIndex.getX(pMapTileIndex) +
                    "&y=" + MapTileIndex.getY(pMapTileIndex) +
                    "&z=" + MapTileIndex.getZoom(pMapTileIndex) +
                    "&lang=zh_cn&size=1&scale=1&style=7";
        }
    };

    private static final String TAG = "AircraftOsvMapView";
    private Context context;
    private MapView osvMap;
    private AircraftViewModel model;
    private final HashMap<AircraftObject, MapObserver> aircraftObservers = new HashMap<>();

    private final Util.DiffObserver<AircraftObject> allAircraftObserver = new Util.DiffObserver<AircraftObject>() {
        @Override
        public void onAdded(Collection<AircraftObject> added) {
            for (AircraftObject aircraftObject : added) {
                trackAircraft(aircraftObject);
            }
        }

        @Override
        public void onRemoved(Collection<AircraftObject> removed) {
            for (AircraftObject aircraftObject : removed) {
                stopTrackingAircraft(aircraftObject);
            }
        }
    };

    private void trackAircraft(AircraftObject aircraftObject) {
        MapObserver observer = new MapObserver(aircraftObject);
        aircraftObservers.put(aircraftObject, observer);
    }

    private void stopTrackingAircraft(AircraftObject aircraftObject) {
        MapObserver observer = aircraftObservers.remove(aircraftObject);
        if (observer == null) return;
        observer.stop();
    }

    private void setupModel() {
        model = new ViewModelProvider(requireActivity()).get(AircraftViewModel.class);
        model.getAllAircraft().observe(getViewLifecycleOwner(), allAircraftObserver);
        model.getActiveAircraft().observe(getViewLifecycleOwner(), new Observer<AircraftObject>() {
            MapObserver last = null;

            @Override
            public void onChanged(@Nullable AircraftObject object) {
                if (object == null || object.getLocation() == null || osvMap == null) {
                    return;
                }
                MapObserver observer = aircraftObservers.get(object);
                if (observer == null) {
                    return;
                }
                GeoPoint gp = toGaodeGeoPoint(object.getLocation().getLatitude(), object.getLocation().getLongitude());
                Log.i(TAG, "centering on " + object + " at " + gp);
                if (last != null && last.marker != null) {
                    last.marker.setAlpha(0.5f);
                    if (last.markerPilot != null) {
                        last.markerPilot.setAlpha(0.5f);
                    }
                }
                if (observer.marker != null) {
                    observer.marker.setAlpha(1.0f);
                }
                if (observer.markerPilot != null) {
                    observer.markerPilot.setAlpha(1.0f);
                }
                last = observer;
                // center map position
                IMapController mapController = osvMap.getController();
                mapController.animateTo(gp);
            }
        });
    }

    @Override
    @NonNull
    public View onCreateView(@NonNull LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        Log.d(TAG, "onCreateView()");
        return layoutInflater.inflate(R.layout.fragment_osm, viewGroup, false);
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume()");
        if (osvMap != null) {
            osvMap.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause()");
        if (osvMap != null) {
            osvMap.onPause();
        }
    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated()");
        context = requireContext().getApplicationContext();
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context));
        Configuration.getInstance().setUserAgentValue(context.getPackageName());
        File osmdroidBasePath = new File(context.getCacheDir(), "osmdroid");
        File osmdroidTileCache = new File(osmdroidBasePath, "tiles");
        Configuration.getInstance().setOsmdroidBasePath(osmdroidBasePath);
        Configuration.getInstance().setOsmdroidTileCache(osmdroidTileCache);

        osvMap = view.findViewById(R.id.map);
        osvMap.setTileSource(GAODE_TILE_SOURCE);
        osvMap.setTilesScaledToDpi(true);
        osvMap.setUseDataConnection(true);
        osvMap.setMultiTouchControls(true);

        MyLocationNewOverlay myLocationoverlay = new MyLocationNewOverlay(new Gcj02LocationProvider(context), osvMap);
        myLocationoverlay.enableMyLocation();
        myLocationoverlay.disableFollowLocation();
        myLocationoverlay.setDrawAccuracyEnabled(true);
        osvMap.getOverlays().add(myLocationoverlay);

        CompassOverlay compassOverlay = new CompassOverlay(requireContext(), osvMap);
        compassOverlay.enableCompass();
        osvMap.getOverlays().add(compassOverlay);

        IMapController mapController = osvMap.getController();
        mapController.setZoom(P_DEFAULT_ZOOM);
        GeoPoint centerPoint = toGaodeGeoPoint(P_DEFAULT_LATITUDE, P_DEFAULT_LONGITUDE);
        mapController.animateTo(centerPoint);

        setupModel();
    }

    public void setMapSettings() {
        if (getActivity() == null) {
            return;
        }
        if (ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
    }

    // The app renders on Gaode tiles (GCJ-02 based). Incoming RID coordinates are WGS-84/CGCS2000,
    // so convert before plotting to keep overlays aligned with the map.
    private static GeoPoint toGaodeGeoPoint(double latitude, double longitude) {
        if (isOutOfChina(latitude, longitude)) {
            return new GeoPoint(latitude, longitude);
        }

        double dLat = transformLat(longitude - 105.0, latitude - 35.0);
        double dLon = transformLon(longitude - 105.0, latitude - 35.0);
        double radLat = latitude / 180.0 * PI;
        double magic = Math.sin(radLat);
        magic = 1 - GCJ02_EE * magic * magic;
        double sqrtMagic = Math.sqrt(magic);
        dLat = (dLat * 180.0) / ((GCJ02_A * (1 - GCJ02_EE)) / (magic * sqrtMagic) * PI);
        dLon = (dLon * 180.0) / (GCJ02_A / sqrtMagic * Math.cos(radLat) * PI);

        return new GeoPoint(latitude + dLat, longitude + dLon);
    }

    private static boolean isOutOfChina(double latitude, double longitude) {
        return longitude < 72.004 || longitude > 137.8347 || latitude < 0.8293 || latitude > 55.8271;
    }

    private static Location toGaodeLocation(@Nullable Location location) {
        if (location == null) {
            return null;
        }
        Location converted = new Location(location);
        GeoPoint geoPoint = toGaodeGeoPoint(location.getLatitude(), location.getLongitude());
        converted.setLatitude(geoPoint.getLatitude());
        converted.setLongitude(geoPoint.getLongitude());
        return converted;
    }

    private static class Gcj02LocationProvider implements IMyLocationProvider {
        private final IMyLocationProvider delegate;

        Gcj02LocationProvider(@NonNull Context context) {
            delegate = new GpsMyLocationProvider(context);
        }

        @Override
        public boolean startLocationProvider(IMyLocationConsumer myLocationConsumer) {
            return delegate.startLocationProvider((location, source) -> {
                if (myLocationConsumer != null) {
                    myLocationConsumer.onLocationChanged(toGaodeLocation(location), Gcj02LocationProvider.this);
                }
            });
        }

        @Override
        public void stopLocationProvider() {
            delegate.stopLocationProvider();
        }

        @Override
        public Location getLastKnownLocation() {
            return toGaodeLocation(delegate.getLastKnownLocation());
        }

        @Override
        public void destroy() {
            delegate.destroy();
        }
    }

    private static double transformLat(double x, double y) {
        double ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x));
        ret += (20.0 * Math.sin(6.0 * x * PI) + 20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        ret += (20.0 * Math.sin(y * PI) + 40.0 * Math.sin(y / 3.0 * PI)) * 2.0 / 3.0;
        ret += (160.0 * Math.sin(y / 12.0 * PI) + 320.0 * Math.sin(y * PI / 30.0)) * 2.0 / 3.0;
        return ret;
    }

    private static double transformLon(double x, double y) {
        double ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x));
        ret += (20.0 * Math.sin(6.0 * x * PI) + 20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        ret += (20.0 * Math.sin(x * PI) + 40.0 * Math.sin(x / 3.0 * PI)) * 2.0 / 3.0;
        ret += (150.0 * Math.sin(x / 12.0 * PI) + 300.0 * Math.sin(x / 30.0 * PI)) * 2.0 / 3.0;
        return ret;
    }

    class MapObserver implements Observer<LocationData> {
        private Marker markerPilot;
        private Object makerPilotTag;
        private Marker marker;
        private Object makerTag;
        private final List<GeoPoint> polylineData;
        private Polyline polyline;
        private final AircraftObject aircraft;

        MapObserver(AircraftObject active) {
            aircraft = active;
            aircraft.location.observe(AircraftOsMapView.this, this);
            aircraft.system.observe(AircraftOsMapView.this, systemObserver);
            polylineData = new ArrayList<>();
        }

        void stop() {
            aircraft.location.removeObserver(this);
            aircraft.system.removeObserver(systemObserver);
            if (marker != null) {
                osvMap.getOverlays().remove(marker);
                marker = null;
            }
            if (markerPilot != null) {
                osvMap.getOverlays().remove(markerPilot);
                markerPilot = null;
            }
            if (polylineData != null) {
                polylineData.clear();
            }
            if (polyline != null) {
                osvMap.getOverlays().remove(polyline);
                polyline = null;
            }
        }

        private final Observer<SystemData> systemObserver = new Observer<SystemData>() {
            @Override
            public void onChanged(@Nullable SystemData ignore) {
                SystemData sys = aircraft.getSystem();
                if (sys == null || osvMap == null) {
                    return;
                }
                if (sys.getOperatorLatitude() == 0.0 && sys.getOperatorLongitude() == 0.0) {
                    return;
                }
                GeoPoint geoPoint = toGaodeGeoPoint(sys.getOperatorLatitude(), sys.getOperatorLongitude());
                if (markerPilot == null) {
                    String id = "ID missing";
                    if (aircraft.getIdentification1() != null) {
                        id = aircraft.getIdentification1().getUasIdAsString();
                    }
                    markerPilot = new Marker(osvMap);
                    markerPilot.setIcon(context.getDrawable(R.drawable.ic_pilot));
                    markerPilot.setPosition(geoPoint);
                    markerPilot.setTitle(sys.getOperatorLocationType().toString() + "\n" + id);
                    if (markerPilot != null) {
                        makerPilotTag = new Pair<>(aircraft, this);
                    }
                    Objects.requireNonNull(markerPilot).setOnMarkerClickListener(new Marker.OnMarkerClickListener() {
                        @Override
                        public boolean onMarkerClick(Marker marker, MapView mapView) {
                            if (marker != null) {
                                Toast.makeText(context, marker.getTitle(), Toast.LENGTH_SHORT).show();
                            }
                            if (makerPilotTag instanceof AircraftObject) {
                                model.setActiveAircraft((AircraftObject) makerPilotTag);
                                return true;
                            }
                            return false;
                        }
                    });
                    osvMap.getOverlays().add(markerPilot);
                }
                if (markerPilot != null) {
                    markerPilot.setPosition(geoPoint);
                }
            }
        };

        @Override
        public void onChanged(@Nullable LocationData ignore) {
            boolean zoom = false;
            LocationData loc = aircraft.getLocation();
            if (loc == null || osvMap == null || polylineData == null) {
                return;
            }
            if (loc.getLatitude() == 0.0 && loc.getLongitude() == 0.0) {
                return;
            }
            GeoPoint geoPoint = toGaodeGeoPoint(loc.getLatitude(), loc.getLongitude());
            // make marker
            if (marker == null) {
                String id = "ID missing";
                if (aircraft.getIdentification1() != null) {
                    id = aircraft.getIdentification1().getUasIdAsString();
                }
                marker = new Marker(osvMap);
                marker.setPosition(geoPoint);
                marker.setTitle("aircraft\n" + id);
                if (marker != null) {
                    makerTag = aircraft;
                }
                Objects.requireNonNull(marker).setOnMarkerClickListener(new Marker.OnMarkerClickListener() {
                    @Override
                    public boolean onMarkerClick(Marker marker, MapView mapView) {
                        if (marker != null) {
                            Toast.makeText(context, marker.getTitle(), Toast.LENGTH_SHORT).show();
                        }
                        if (makerTag instanceof AircraftObject) {
                            model.setActiveAircraft((AircraftObject) makerTag);
                            return true;
                        }
                        return false;
                    }
                });
                osvMap.getOverlays().add(marker);
                zoom = true;
            }

            // make marker line
            if (polyline != null) {
                osvMap.getOverlays().remove(polyline);
                polyline = null;
            }
            polyline = new Polyline();
            polylineData.add(geoPoint);
            polyline.setPoints(polylineData);
            polyline.getOutlinePaint().setColor(Color.RED);
            osvMap.getOverlays().add(polyline);
            osvMap.invalidate();

            // move map position
            marker.setPosition(geoPoint);
            if (zoom) {
                // moveCamera
                IMapController mapController = osvMap.getController();
                mapController.setZoom(17.0);
                mapController.animateTo(geoPoint);
            }
        }
    }
}
