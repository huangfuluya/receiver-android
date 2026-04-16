/*
 * Copyright (C) 2019 Intel Corporation
 *
 * SPDX-License-Identifier: Apache-2.0
 *
 */
package org.opendroneid.android.app;

import android.content.res.Resources;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import org.opendroneid.android.R;
import org.opendroneid.android.data.Identification;
import org.opendroneid.android.data.MessageData;

public class DeviceDetailFragment extends DialogFragment {

    private static final String UAS_PREFIX = "UAS";

    private TextView uniqueProductId;
    private TextView registrationMark;
    private TextView operationCategory;
    private TextView uaClass;
    private TextView status;
    private TextView groundStationPositionType;
    private TextView coordinateSystemType;
    private TextView groundStationLat;
    private TextView groundStationLon;
    private TextView groundStationAlt;
    private TextView uomLat;
    private TextView uomLon;
    private TextView trackDeg;
    private TextView groundSpeed;
    private TextView verticalSpeed;
    private TextView relativeAlt;
    private TextView uomGeoAlt;
    private TextView uomBaroAlt;
    private TextView hAccClass;
    private TextView vAccClass;
    private TextView sAccClass;
    private TextView tsAccClass;
    private TextView unixTimeMs;

    private Identification lastIdentification1;
    private Identification lastIdentification2;

    static DeviceDetailFragment newInstance() {
        return new DeviceDetailFragment();
    }

    private boolean isGbUomIdentification(Identification identification) {
        return identification != null
                && identification.getIdType() == Identification.IdTypeEnum.Serial_Number
                && !identification.getUasIdAsString().isEmpty();
    }

    private void renderUniqueProductId() {
        Identification selected = null;
        if (isGbUomIdentification(lastIdentification1)) {
            selected = lastIdentification1;
        } else if (isGbUomIdentification(lastIdentification2)) {
            selected = lastIdentification2;
        }

        if (selected == null) {
            uniqueProductId.setText(getString(R.string.unknown));
            return;
        }
        uniqueProductId.setText(selected.getUasIdAsString());
        updateUnixTimeMs(selected);
    }

    private void updateUnixTimeMs(MessageData messageData) {
        if (messageData == null) {
            return;
        }
        Long sourceUnixTimeMs = messageData.getSourceUnixTimeMs();
        if (sourceUnixTimeMs != null && sourceUnixTimeMs > 0) {
            unixTimeMs.setText(String.valueOf(sourceUnixTimeMs));
        } else {
            unixTimeMs.setText(String.valueOf(messageData.getUnixTimeMs()));
        }
    }

    private String formatRegistrationMark(String rawRegistrationMark) {
        if (rawRegistrationMark == null) {
            return getString(R.string.unknown);
        }

        String normalized = rawRegistrationMark.trim();
        if (normalized.isEmpty()) {
            return getString(R.string.unknown);
        }

        if (normalized.regionMatches(true, 0, UAS_PREFIX, 0, UAS_PREFIX.length())) {
            return normalized;
        }

        return UAS_PREFIX + normalized;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() == null) {
            return;
        }

        DetailViewModel model = new ViewModelProvider(getActivity()).get(DetailViewModel.class);

        model.identification1.observe(getViewLifecycleOwner(), identification -> {
            if (identification == null) {
                return;
            }
            lastIdentification1 = identification;
            renderUniqueProductId();
        });

        model.identification2.observe(getViewLifecycleOwner(), identification -> {
            if (identification == null) {
                return;
            }
            lastIdentification2 = identification;
            renderUniqueProductId();
        });

        model.operatorid.observe(getViewLifecycleOwner(), operatorIdData -> {
            if (operatorIdData == null) {
                return;
            }
            String value = operatorIdData.getOperatorIdAsString();
            registrationMark.setText(formatRegistrationMark(value));
            updateUnixTimeMs(operatorIdData);
        });

        model.system.observe(getViewLifecycleOwner(), systemData -> {
            if (systemData == null) {
                return;
            }
            Resources res = getResources();

            operationCategory.setText(systemData.getOperationCategoryDisplayString());
            uaClass.setText(systemData.getUaClassDisplayString());
            groundStationPositionType.setText(systemData.getGroundStationPositionTypeDisplayString(res));
            coordinateSystemType.setText(systemData.getCoordinateSystemDisplayString(res));
            groundStationLat.setText(systemData.getOperatorLatitudeAsString(res));
            groundStationLon.setText(systemData.getOperatorLongitudeAsString(res));
            groundStationAlt.setText(systemData.getOperatorAltitudeGeoAsString(res));
            updateUnixTimeMs(systemData);
        });

        model.location.observe(getViewLifecycleOwner(), locationData -> {
            if (locationData == null) {
                return;
            }
            Resources res = getResources();

            status.setText(locationData.getStatusDisplayString(res));
            uomLat.setText(locationData.getLatitudeAsString(res));
            uomLon.setText(locationData.getLongitudeAsString(res));
            trackDeg.setText(locationData.getDirectionAsString(res));
            groundSpeed.setText(locationData.getSpeedHorizontalAsString(res));
            verticalSpeed.setText(locationData.getSpeedVerticalAsString(res));
            relativeAlt.setText(locationData.getHeightAsString(res));
            uomGeoAlt.setText(locationData.getAltitudeGeodeticAsString(res));
            uomBaroAlt.setText(locationData.getAltitudePressureAsString(res));
            hAccClass.setText(locationData.getHorizontalAccuracyAsString(res));
            vAccClass.setText(locationData.getVerticalAccuracyAsString(locationData.getVerticalAccuracy(), res));
            sAccClass.setText(locationData.getSpeedAccuracyAsString(res));
            tsAccClass.setText(locationData.getTimeAccuracyAsString(res));
            updateUnixTimeMs(locationData);
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.aircraft_details, container, false);

        uniqueProductId = view.findViewById(R.id.uomUniqueProductId);
        registrationMark = view.findViewById(R.id.uomRegistrationMark);
        operationCategory = view.findViewById(R.id.uomOperationCategory);
        uaClass = view.findViewById(R.id.uomUaClass);
        status = view.findViewById(R.id.uomStatus);
        groundStationPositionType = view.findViewById(R.id.uomGroundStationPositionType);
        coordinateSystemType = view.findViewById(R.id.uomCoordinateSystemType);
        groundStationLat = view.findViewById(R.id.uomGroundStationLat);
        groundStationLon = view.findViewById(R.id.uomGroundStationLon);
        groundStationAlt = view.findViewById(R.id.uomGroundStationAlt);
        uomLat = view.findViewById(R.id.uomLat);
        uomLon = view.findViewById(R.id.uomLon);
        trackDeg = view.findViewById(R.id.uomTrackDeg);
        groundSpeed = view.findViewById(R.id.uomGroundSpeed);
        verticalSpeed = view.findViewById(R.id.uomVerticalSpeed);
        relativeAlt = view.findViewById(R.id.uomRelativeAlt);
        uomGeoAlt = view.findViewById(R.id.uomGeoAlt);
        uomBaroAlt = view.findViewById(R.id.uomBaroAlt);
        hAccClass = view.findViewById(R.id.uomHAccClass);
        vAccClass = view.findViewById(R.id.uomVAccClass);
        sAccClass = view.findViewById(R.id.uomSAccClass);
        tsAccClass = view.findViewById(R.id.uomTSAccClass);
        unixTimeMs = view.findViewById(R.id.uomUnixTimeMs);

        return view;
    }
}
