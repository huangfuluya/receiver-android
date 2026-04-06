/*
 * Copyright (C) 2019 Intel Corporation
 *
 * SPDX-License-Identifier: Apache-2.0
 *
 */
package org.opendroneid.android.bluetooth;

import android.bluetooth.le.ScanResult;
import android.util.Log;

import org.opendroneid.android.Constants;
import org.opendroneid.android.data.AircraftObject;
import org.opendroneid.android.data.Connection;
import org.opendroneid.android.data.Identification;
import org.opendroneid.android.data.AuthenticationData;
import org.opendroneid.android.data.LocationData;
import org.opendroneid.android.data.SelfIdData;
import org.opendroneid.android.data.SystemData;
import org.opendroneid.android.data.OperatorIdData;
import org.opendroneid.android.log.LogMessageEntry;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

public class OpenDroneIdDataManager {
    public final ConcurrentHashMap<Long, AircraftObject> aircraft = new ConcurrentHashMap<>();

    private static final String TAG = "OpenDroneIdDataManager";
    private static final int GB_MIN_PACKET_LEN = 6;
    private static final int GB_MAX_CONTENT_LEN = 200;
    private static final int GB_MAX_IDENTIFIER_BYTES = 3;
    private static final int GB_MAX_PACKET_LEN = 3 + GB_MAX_IDENTIFIER_BYTES + GB_MAX_CONTENT_LEN;
    private static final long GB_LEGACY_REASSEMBLY_TIMEOUT_NS = 3_000_000_000L;

    private final ConcurrentHashMap<Long, GbLegacyReassemblyState> gbLegacyReassembly = new ConcurrentHashMap<>();

    public android.location.Location receiverLocation;

    private final Callback callback;

    public static class Callback {
        public void onNewAircraft(AircraftObject object) {}
    }

    public OpenDroneIdDataManager(Callback callback) {
        this.callback = callback;
    }

    private static final class GbLegacyReassemblyState {
        byte[] packet = new byte[0];
        int expectedLen = 0;
        int collectedLen = 0;
        int payloadOffset = -1;
        int lastCounter = -1;
        int expectedCounter = -1;
        long lastUpdateNs = 0;

        boolean isActive() {
            return expectedLen > 0 && payloadOffset >= 0;
        }

        boolean isComplete() {
            return isActive() && collectedLen >= expectedLen;
        }

        void reset() {
            packet = new byte[0];
            expectedLen = 0;
            collectedLen = 0;
            payloadOffset = -1;
            lastCounter = -1;
            expectedCounter = -1;
            lastUpdateNs = 0;
        }
    }

    public ConcurrentHashMap<Long, AircraftObject> getAircraft() {
        return aircraft;
    }

    boolean receiveDataBluetooth(byte[] data, ScanResult result, LogMessageEntry logMessageEntry,
                                 String transportType) {
        String macAddress = result.getDevice().getAddress();
        String macAddressCleaned = macAddress.replace(":", "");
        long macAddressLong = Long.parseLong(macAddressCleaned,16);

        OpenDroneIdParser.GbData gbData = parseGbWithFallbackOffsets(
            data,
            false,
            6,
            5,
            1,
            0
        );
        if (gbData != null) {
            gbLegacyReassembly.remove(macAddressLong);
            receiveGbData(result.getTimestampNanos(), macAddress, macAddressLong, result.getRssi(),
                gbData, logMessageEntry, transportType);
            return true;
        }

        OpenDroneIdParser.GbData reassembledGbData = parseGbFromBluetoothLegacyChunks(
            data,
            macAddressLong,
            result.getTimestampNanos()
        );
        if (reassembledGbData != null) {
            receiveGbData(result.getTimestampNanos(), macAddress, macAddressLong, result.getRssi(),
                reassembledGbData, logMessageEntry, transportType);
            return true;
        }

        OpenDroneIdParser.Message<?> message = parseMessageWithFallbackOffsets(
                data,
                result.getTimestampNanos(),
                logMessageEntry,
                6,
                1
        );
        if (message == null)
            return false;
        receiveData(result.getTimestampNanos(), macAddress, macAddressLong, result.getRssi(),
                    message, logMessageEntry, transportType);
        return true;
    }

    boolean receiveDataNaN(byte[] data, int peerHash, long timeNano, LogMessageEntry logMessageEntry,
                           String transportType) {
        OpenDroneIdParser.GbData gbData = parseGbWithFallbackOffsets(
            data,
            0,
            1
        );
        if (gbData != null) {
            receiveGbData(timeNano, "NaN ID: " + peerHash, peerHash, 0, gbData, logMessageEntry, transportType);
            return true;
        }

        OpenDroneIdParser.Message<?> message = parseMessageWithFallbackOffsets(
                data,
                timeNano,
                logMessageEntry,
                1
        );
        if (message == null)
            return false;
        receiveData(timeNano, "NaN ID: " + peerHash, peerHash, 0, message, logMessageEntry, transportType);
        return true;
    }

    boolean receiveDataWiFiBeacon(byte[] data, String mac, long macLong, int rssi, long timeNano,
                                  LogMessageEntry logMessageEntry, String transportType) {
        OpenDroneIdParser.GbData gbData = parseGbWithFallbackOffsets(
            data,
            0,
            1
        );
        if (gbData != null) {
            receiveGbData(timeNano, mac, macLong, rssi, gbData, logMessageEntry, transportType);
            return true;
        }

        OpenDroneIdParser.Message<?> message = parseMessageWithFallbackOffsets(
                data,
                timeNano,
                logMessageEntry,
                1
        );
        if (message == null)
            return false;
        receiveData(timeNano, mac, macLong, rssi, message, logMessageEntry, transportType);
        return true;
    }

    private OpenDroneIdParser.Message<?> parseMessageWithFallbackOffsets(
            byte[] data,
            long timestamp,
            LogMessageEntry logMessageEntry,
            int... preferredOffsets
    ) {
        if (data == null || data.length < Constants.MAX_MESSAGE_SIZE)
            return null;

        for (int offset : preferredOffsets) {
            OpenDroneIdParser.Message<?> message =
                    OpenDroneIdParser.parseData(data, offset, timestamp, logMessageEntry, receiverLocation);
            if (message != null)
                return message;
        }

        // Fallback: scan for a valid message start.
        for (int offset = 1; offset <= data.length - Constants.MAX_MESSAGE_SIZE; offset++) {
            OpenDroneIdParser.Message<?> message =
                    OpenDroneIdParser.parseData(data, offset, timestamp, logMessageEntry, receiverLocation);
            if (message != null)
                return message;
        }

        return null;
    }

    private OpenDroneIdParser.GbData parseGbWithFallbackOffsets(byte[] data,
                                                                 boolean scanAllOffsets,
                                                                 int... preferredOffsets) {
        if (data == null || data.length < GB_MIN_PACKET_LEN)
            return null;

        for (int offset : preferredOffsets) {
            OpenDroneIdParser.GbData gbData = OpenDroneIdParser.parseGbData(data, offset);
            if (gbData != null)
                return gbData;
        }

        if (!scanAllOffsets)
            return null;

        for (int offset = 0; offset <= data.length - GB_MIN_PACKET_LEN; offset++) {
            OpenDroneIdParser.GbData gbData = OpenDroneIdParser.parseGbData(data, offset);
            if (gbData != null)
                return gbData;
        }

        return null;
    }

    private OpenDroneIdParser.GbData parseGbWithFallbackOffsets(byte[] data, int... preferredOffsets) {
        return parseGbWithFallbackOffsets(data, true, preferredOffsets);
    }

    private OpenDroneIdParser.GbData parseGbFromBluetoothLegacyChunks(byte[] data,
                                                                       long macAddressLong,
                                                                       long timestampNanos) {
        if (data == null || data.length < GB_MIN_PACKET_LEN)
            return null;

        GbLegacyReassemblyState state = gbLegacyReassembly.computeIfAbsent(macAddressLong,
            ignored -> new GbLegacyReassemblyState());

        if (state.isActive() && state.lastUpdateNs > 0 &&
            timestampNanos - state.lastUpdateNs > GB_LEGACY_REASSEMBLY_TIMEOUT_NS) {
            state.reset();
        }

        int startOffset = findGbPacketStartOffset(data);
        if (startOffset >= 0) {
            startGbLegacyReassembly(state, data, startOffset, timestampNanos);
            if (state.isComplete()) {
                OpenDroneIdParser.GbData gbData = OpenDroneIdParser.parseGbData(state.packet, 0);
                state.reset();
                return gbData;
            }
            return null;
        }

        if (!state.isActive())
            return null;

        if (state.payloadOffset >= data.length) {
            state.reset();
            return null;
        }

        int counter = (state.payloadOffset > 0) ? (data[state.payloadOffset - 1] & 0xFF) : -1;

        if (state.expectedCounter >= 0) {
            if (counter == state.lastCounter) {
                // Duplicate advertising event on another channel. Ignore.
                return null;
            }
            if (counter != state.expectedCounter) {
                state.reset();
                return null;
            }
        }

        int chunkLen = data.length - state.payloadOffset;
        appendGbLegacyChunk(state, data, state.payloadOffset, chunkLen, counter, timestampNanos);

        if (!state.isComplete())
            return null;

        OpenDroneIdParser.GbData gbData = OpenDroneIdParser.parseGbData(state.packet, 0);
        state.reset();
        return gbData;
    }

    private static int findGbPacketStartOffset(byte[] data) {
        if (data.length >= 7 &&
            (data[1] & 0xFF) == 0x16 &&
            (data[2] & 0xFF) == 0xFA &&
            (data[3] & 0xFF) == 0xFF &&
            (data[4] & 0xFF) == 0x0D) {
            return looksLikeGbPacketStart(data, 6) ? 6 : -1;
        }

        for (int offset = 0; offset <= data.length - GB_MIN_PACKET_LEN; offset++) {
            if (looksLikeGbPacketStart(data, offset))
                return offset;
        }

        return -1;
    }

    private static boolean looksLikeGbPacketStart(byte[] data, int offset) {
        if (offset < 0 || data.length < offset + GB_MIN_PACKET_LEN)
            return false;

        int dataType = data[offset] & 0xFF;
        int versionByte = data[offset + 1] & 0xFF;
        int contentLen = data[offset + 2] & 0xFF;

        if (dataType != 0xFF)
            return false;
        if ((versionByte & 0xE0) != 0x20)
            return false;
        if (!(contentLen > 0 && contentLen <= GB_MAX_CONTENT_LEN))
            return false;

        // Current transmitter always uses 3 identifier bytes with extension bits: 1,1,0.
        int id1 = data[offset + 3] & 0x01;
        int id2 = data[offset + 4] & 0x01;
        int id3 = data[offset + 5] & 0x01;
        return id1 == 1 && id2 == 1 && id3 == 0;
    }

    private static void startGbLegacyReassembly(GbLegacyReassemblyState state,
                                                 byte[] data,
                                                 int offset,
                                                 long timestampNanos) {
        int idBytes = computeGbIdentifierLength(data, offset);
        if (idBytes <= 0) {
            state.reset();
            return;
        }

        int contentLen = data[offset + 2] & 0xFF;
        int expectedLen = 3 + idBytes + contentLen;
        if (expectedLen < GB_MIN_PACKET_LEN || expectedLen > GB_MAX_PACKET_LEN) {
            state.reset();
            return;
        }

        state.packet = new byte[expectedLen];
        state.expectedLen = expectedLen;
        state.collectedLen = 0;
        state.payloadOffset = offset;

        int counter = (offset > 0) ? (data[offset - 1] & 0xFF) : -1;
        state.lastCounter = counter;
        state.expectedCounter = (counter >= 0) ? ((counter + 1) & 0xFF) : -1;
        state.lastUpdateNs = timestampNanos;

        int chunkLen = data.length - offset;
        appendGbLegacyChunk(state, data, offset, chunkLen, counter, timestampNanos);
    }

    private static int computeGbIdentifierLength(byte[] data, int offset) {
        int idPos = offset + 3;
        int idBytes = 0;
        while (idBytes < GB_MAX_IDENTIFIER_BYTES) {
            int idx = idPos + idBytes;
            if (idx >= data.length)
                return -1;
            int id = data[idx] & 0xFF;
            idBytes++;
            if ((id & 0x01) == 0)
                break;
        }
        if (idBytes <= 0 || idBytes > GB_MAX_IDENTIFIER_BYTES)
            return -1;
        return idBytes;
    }

    private static void appendGbLegacyChunk(GbLegacyReassemblyState state,
                                             byte[] data,
                                             int offset,
                                             int chunkLen,
                                             int counter,
                                             long timestampNanos) {
        if (!state.isActive() || chunkLen <= 0)
            return;

        int copyLen = Math.min(chunkLen, state.expectedLen - state.collectedLen);
        if (copyLen <= 0)
            return;

        System.arraycopy(data, offset, state.packet, state.collectedLen, copyLen);
        state.collectedLen += copyLen;
        state.lastUpdateNs = timestampNanos;

        if (counter >= 0) {
            state.lastCounter = counter;
            state.expectedCounter = (counter + 1) & 0xFF;
        }
    }

    private void receiveGbData(long timeNano, String macAddress, long macAddressLong, int rssi,
                               OpenDroneIdParser.GbData gbData, LogMessageEntry logMessageEntry,
                               String transportType) {
        boolean newAircraft = false;
        AircraftObject ac = aircraft.get(macAddressLong);
        if (ac == null) {
            ac = createNewAircraft(macAddress, macAddressLong);
            newAircraft = true;
        }

        long currentTime = System.currentTimeMillis();
        ac.getConnection().msgDelta = currentTime - ac.getConnection().lastSeen;
        ac.getConnection().lastSeen = currentTime;
        ac.getConnection().rssi = rssi;
        ac.getConnection().transportType = transportType;
        ac.getConnection().setTimestamp(timeNano);
        ac.getConnection().setMsgVersion(gbData.versionMinor);
        ac.connection.setValue(ac.connection.getValue());

        if (newAircraft) {
            aircraft.put(macAddressLong, ac);
            callback.onNewAircraft(ac);
        }

        applyGbDataToAircraft(ac, gbData, timeNano);
        logMessageEntry.setMsgVersion(gbData.versionMinor);
    }

    private void applyGbDataToAircraft(AircraftObject ac, OpenDroneIdParser.GbData gbData, long timeNano) {
        if (gbData.uniqueProductId != null && !gbData.uniqueProductId.isEmpty()) {
            Identification data = new Identification();
            data.setMsgCounter(0);
            data.setTimestamp(timeNano);
            if (gbData.unixTimeMs != null)
                data.setSourceUnixTimeMs(gbData.unixTimeMs);
            data.setUaType(15); // Other
            data.setIdType(1);  // Serial_Number
            data.setUasId(fixedLengthAscii(gbData.uniqueProductId, Constants.MAX_ID_BYTE_SIZE));
            ac.identification1.setValue(data);
        }

        if (gbData.registrationMark != null && !gbData.registrationMark.isEmpty()) {
            OperatorIdData operatorIdData = new OperatorIdData();
            operatorIdData.setMsgCounter(0);
            operatorIdData.setTimestamp(timeNano);
            if (gbData.unixTimeMs != null)
                operatorIdData.setSourceUnixTimeMs(gbData.unixTimeMs);
            operatorIdData.setOperatorIdType(2); // Registration-like identifier
            operatorIdData.setOperatorId(fixedLengthAscii(gbData.registrationMark, Constants.MAX_ID_BYTE_SIZE));
            ac.operatorid.setValue(operatorIdData);
        }

        LocationData locationData = new LocationData();
        locationData.setMsgCounter(0);
        locationData.setTimestamp(timeNano);
        if (gbData.unixTimeMs != null)
            locationData.setSourceUnixTimeMs(gbData.unixTimeMs);
        locationData.setHeightType(0);

        if (gbData.status != null)
            locationData.setStatus(gbData.status);
        if (gbData.trackDeg != null)
            locationData.setDirection(gbData.trackDeg);
        if (gbData.groundSpeed != null)
            locationData.setSpeedHorizontal(gbData.groundSpeed);
        if (gbData.verticalSpeed != null)
            locationData.setSpeedVertical(gbData.verticalSpeed);
        if (gbData.uasLat != null)
            locationData.setLatitude(gbData.uasLat);
        if (gbData.uasLon != null)
            locationData.setLongitude(gbData.uasLon);
        if (gbData.uasBaroAlt != null)
            locationData.setAltitudePressure(gbData.uasBaroAlt);
        if (gbData.uasGeoAlt != null)
            locationData.setAltitudeGeodetic(gbData.uasGeoAlt);
        if (gbData.relativeAlt != null)
            locationData.setHeight(gbData.relativeAlt);
        if (gbData.hacc != null)
            locationData.setHorizontalAccuracy(gbData.hacc);
        if (gbData.vacc != null) {
            locationData.setVerticalAccuracy(gbData.vacc);
            locationData.setBaroAccuracy(gbData.vacc);
        }
        if (gbData.sacc != null)
            locationData.setSpeedAccuracy(gbData.sacc);
        if (gbData.tacc != null) {
            locationData.setTimeAccuracy(mapGbTimestampAccuracyToSeconds(gbData.tacc));
            locationData.setGbTimestampAccuracyClass(gbData.tacc);
        }
        if (gbData.unixTimeMs != null)
            locationData.setLocationTimestamp((gbData.unixTimeMs / 100L) % 36000L);

        if (receiverLocation != null && gbData.uasLat != null && gbData.uasLon != null) {
            android.location.Location droneLoc = new android.location.Location("");
            droneLoc.setLatitude(gbData.uasLat);
            droneLoc.setLongitude(gbData.uasLon);
            locationData.setDistance(receiverLocation.distanceTo(droneLoc));
        }
        ac.location.setValue(locationData);

        SystemData systemData = new SystemData();
        systemData.setMsgCounter(0);
        systemData.setTimestamp(timeNano);
        if (gbData.unixTimeMs != null)
            systemData.setSourceUnixTimeMs(gbData.unixTimeMs);

        if (gbData.stationLocType != null)
            systemData.setOperatorLocationType(gbData.stationLocType);
        systemData.setGbGroundStationPositionType(gbData.stationLocType);
        if (gbData.stationLat != null && gbData.stationLon != null) {
            systemData.setOperatorLatitude(gbData.stationLat);
            systemData.setOperatorLongitude(gbData.stationLon);
        } else {
            systemData.setOperatorLatitude(0);
            systemData.setOperatorLongitude(0);
        }
        if (gbData.stationGeoAlt != null)
            systemData.setOperatorAltitudeGeo(gbData.stationGeoAlt);
        systemData.setGbCoordinateSystem(gbData.coordinateSystem);

        systemData.setClassificationType(1);
        systemData.setGbOperationCategory(gbData.operationCategory);
        if (gbData.operationCategory != null)
            systemData.setCategory(gbData.operationCategory);
        systemData.setGbUaClass(gbData.uasClass);
        if (gbData.uasClass != null)
            systemData.setClassValue(gbData.uasClass);

        if (gbData.unixTimeMs != null) {
            long timestampSeconds = gbData.unixTimeMs / 1000L;
            long gbEpochSeconds = timestampSeconds - 1546300800L;
            if (gbEpochSeconds < 0)
                gbEpochSeconds = 0;
            systemData.setSystemTimestamp(gbEpochSeconds);
        }

        ac.system.setValue(systemData);
    }

    private static byte[] fixedLengthAscii(String value, int maxLen) {
        byte[] src = value.getBytes(StandardCharsets.US_ASCII);
        if (src.length <= maxLen)
            return src;

        byte[] trimmed = new byte[maxLen];
        System.arraycopy(src, 0, trimmed, 0, maxLen);
        return trimmed;
    }

    private static double mapGbTimestampAccuracyToSeconds(int gbClass) {
        switch (gbClass) {
            case 1:
                return 0.5;
            case 2:
                return 0.4;
            case 3:
                return 0.3;
            case 4:
                return 0.2;
            case 5:
                return 0.1;
            case 6:
                return 0.05;
            case 7:
                return 0.02;
            case 8:
                return 0.01;
            default:
                return 0.0;
        }
    }

    @SuppressWarnings("unchecked")
    void receiveData(long timeNano, String macAddress, long macAddressLong, int rssi,
                     OpenDroneIdParser.Message<?> message, LogMessageEntry logMessageEntry, String transportType) {

        // Handle connection
        boolean newAircraft = false;
        AircraftObject ac = aircraft.get(macAddressLong);
        if (ac == null) {
            ac = createNewAircraft(macAddress, macAddressLong);
            newAircraft = true;
        }
        long currentTime = System.currentTimeMillis();
        ac.getConnection().msgDelta = currentTime - ac.getConnection().lastSeen;
        ac.getConnection().lastSeen = currentTime;
        ac.getConnection().rssi = rssi;
        ac.getConnection().transportType = transportType;
        ac.getConnection().setTimestamp(timeNano);
        ac.getConnection().setMsgVersion(message.header.version);
        ac.connection.setValue(ac.connection.getValue());

        if (newAircraft) {
            aircraft.put(macAddressLong, ac);
            callback.onNewAircraft(ac);
        }

        if (message.header.type == OpenDroneIdParser.Type.MESSAGE_PACK)
            handleMessagePack(ac, (OpenDroneIdParser.Message<OpenDroneIdParser.MessagePack>) message, timeNano, logMessageEntry, message.msgCounter);
        else
            handleMessages(ac, message);

        // Restore the msgVersion in case the messages embedded in the pack had a different value
        logMessageEntry.setMsgVersion(ac.getConnection().getMsgVersion());
    }

    @SuppressWarnings("unchecked")
    private void handleMessages(AircraftObject ac, OpenDroneIdParser.Message<?> message) {
        switch (message.header.type) {
            case BASIC_ID:
                handleBasicId(ac, (OpenDroneIdParser.Message<OpenDroneIdParser.BasicId>) message);
                break;
            case LOCATION:
                handleLocation(ac, (OpenDroneIdParser.Message<OpenDroneIdParser.Location>) message);
                break;
            case AUTH:
                handleAuthentication(ac, (OpenDroneIdParser.Message<OpenDroneIdParser.Authentication>) message);
                break;
            case SELFID:
                handleSelfID(ac, (OpenDroneIdParser.Message<OpenDroneIdParser.SelfID>) message);
                break;
            case SYSTEM:
                handleSystem(ac, (OpenDroneIdParser.Message<OpenDroneIdParser.SystemMsg>) message);
                break;
            case OPERATOR_ID:
                handleOperatorID(ac, (OpenDroneIdParser.Message<OpenDroneIdParser.OperatorID>) message);
                break;
        }
    }

    private AircraftObject createNewAircraft(String macAddress, long macAddressLong) {
        AircraftObject ac = new AircraftObject(macAddressLong);
        Connection connection = new Connection();
        connection.firstSeen = System.currentTimeMillis();
        connection.macAddress = macAddress;
        ac.connection.setValue(connection);

        ac.identification1.setValue(new Identification());
        ac.identification2.setValue(new Identification());
        ac.location.setValue(new LocationData());
        ac.authentication.setValue(new AuthenticationData());
        ac.selfid.setValue(new SelfIdData());
        ac.system.setValue(new SystemData());
        ac.operatorid.setValue(new OperatorIdData());
        return ac;
    }

    private void handleBasicId(AircraftObject ac, OpenDroneIdParser.Message<OpenDroneIdParser.BasicId> message) {
        OpenDroneIdParser.BasicId raw = message.payload;
        Identification data = new Identification();
        data.setMsgCounter(message.msgCounter);
        data.setTimestamp(message.timestamp);

        data.setUaType(raw.uaType);
        data.setIdType(raw.idType);
        data.setUasId(raw.uasId);

        // This implementation can receive up-to two different types of Basic ID messages
        // Find a free slot to store the current message in or overwrite old data of same type
        Identification id1 = ac.identification1.getValue();
        Identification id2 = ac.identification2.getValue();
        if (id1 == null || id2 == null)
            return;
        Identification.IdTypeEnum type1 = id1.getIdType();
        Identification.IdTypeEnum type2 = id2.getIdType();
        if (type1 == Identification.IdTypeEnum.None || type1 == data.getIdType()) {
            ac.identification1.setValue(data);
        } else {
            if (type2 == Identification.IdTypeEnum.None || type2 == data.getIdType()) {
                ac.identification2.setValue(data);
            } else {
                Log.i(TAG, "Discarded Basic ID message of type: " + data.getIdType().toString() +
                        ". Already have " + type1.toString() + " and " + type2.toString());
            }
        }
    }

    private void handleLocation(AircraftObject ac, OpenDroneIdParser.Message<OpenDroneIdParser.Location> message) {
        OpenDroneIdParser.Location raw = message.payload;
        LocationData data = new LocationData();
        data.setMsgCounter(message.msgCounter);
        data.setTimestamp(message.timestamp);

        data.setStatus(raw.status);
        data.setHeightType(raw.heightType);
        data.setDirection(raw.getDirection());
        data.setSpeedHorizontal(raw.getSpeedHori());
        data.setSpeedVertical(raw.getSpeedVert());
        data.setLatitude(raw.getLatitude());
        data.setLongitude(raw.getLongitude());
        data.setAltitudePressure(raw.getAltitudePressure());
        data.setAltitudeGeodetic(raw.getAltitudeGeodetic());
        data.setHeight(raw.getHeight());
        data.setHorizontalAccuracy(raw.horizontalAccuracy);
        data.setVerticalAccuracy(raw.verticalAccuracy);
        data.setBaroAccuracy(raw.baroAccuracy);
        data.setSpeedAccuracy(raw.speedAccuracy);
        data.setLocationTimestamp(raw.timestamp);
        data.setTimeAccuracy(raw.getTimeAccuracy());
        data.setDistance(raw.distance);
        ac.location.setValue(data);
    }

    private void handleAuthentication(AircraftObject ac, OpenDroneIdParser.Message<OpenDroneIdParser.Authentication> message) {
        OpenDroneIdParser.Authentication raw = message.payload;
        AuthenticationData data = new AuthenticationData();
        data.setMsgCounter(message.msgCounter);
        data.setTimestamp(message.timestamp);

        data.setAuthType(raw.authType);
        data.setAuthDataPage(raw.authDataPage);
        if (raw.authDataPage == 0) {
            data.setAuthLastPageIndex(raw.authLastPageIndex);
            data.setAuthLength(raw.authLength);
            data.setAuthTimestamp(raw.authTimestamp);
        }
        data.setAuthData(raw.authData);
        ac.authentication.setValue(ac.combineAuthentication(data));
    }

    private void handleSelfID(AircraftObject ac, OpenDroneIdParser.Message<OpenDroneIdParser.SelfID> message) {
        OpenDroneIdParser.SelfID raw = message.payload;
        SelfIdData data = new SelfIdData();
        data.setMsgCounter(message.msgCounter);
        data.setTimestamp(message.timestamp);

        data.setDescriptionType(raw.descriptionType);
        data.setOperationDescription(raw.operationDescription);
        ac.selfid.setValue(data);
    }

    private void handleSystem(AircraftObject ac, OpenDroneIdParser.Message<OpenDroneIdParser.SystemMsg> message) {
        OpenDroneIdParser.SystemMsg raw = message.payload;
        SystemData data = new SystemData();
        data.setMsgCounter(message.msgCounter);
        data.setTimestamp(message.timestamp);

        data.setOperatorLocationType(raw.operatorLocationType);
        data.setClassificationType(raw.classificationType);
        data.setOperatorLatitude(raw.getLatitude());
        data.setOperatorLongitude(raw.getLongitude());
        data.setAreaCount(raw.areaCount);
        data.setAreaRadius(raw.getAreaRadius());
        data.setAreaCeiling(raw.getAreaCeiling());
        data.setAreaFloor(raw.getAreaFloor());
        data.setCategory(raw.category);
        data.setClassValue(raw.classValue);
        data.setOperatorAltitudeGeo(raw.getOperatorAltitudeGeo());
        data.setSystemTimestamp(raw.systemTimestamp);
        ac.system.setValue(data);
    }

    private void handleOperatorID(AircraftObject ac, OpenDroneIdParser.Message<OpenDroneIdParser.OperatorID> message) {
        OpenDroneIdParser.OperatorID raw = message.payload;
        OperatorIdData data = new OperatorIdData();
        data.setMsgCounter(message.msgCounter);
        data.setTimestamp(message.timestamp);

        data.setOperatorIdType(raw.operatorIdType);
        data.setOperatorId(raw.operatorId);
        ac.operatorid.setValue(data);
    }

    private void handleMessagePack(AircraftObject ac, OpenDroneIdParser.Message<OpenDroneIdParser.MessagePack> message,
                                   long timestamp, LogMessageEntry logMessageEntry, int msgCounter) {
        OpenDroneIdParser.MessagePack raw = message.payload;
        if (raw == null)
            return;

        if (raw.messageSize != Constants.MAX_MESSAGE_SIZE ||
            raw.messagesInPack <= 0 ||
            raw.messagesInPack > Constants.MAX_MESSAGES_IN_PACK)
            return;

        for (int i = 0; i < raw.messagesInPack; i++) {
            int offset = i*raw.messageSize;
            byte[] data = Arrays.copyOfRange(raw.messages, offset, offset + raw.messageSize);
            OpenDroneIdParser.Message<?> subMessage =
                    OpenDroneIdParser.parseMessage(data, 0, timestamp, logMessageEntry, receiverLocation, msgCounter);
            if (subMessage == null)
                return;

            handleMessages(ac, subMessage);
        }
    }
}
