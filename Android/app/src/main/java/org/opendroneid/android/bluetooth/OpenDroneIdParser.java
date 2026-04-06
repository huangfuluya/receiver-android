/*
 * Copyright (C) 2019 Intel Corporation
 *
 * SPDX-License-Identifier: Apache-2.0
 *
 */
package org.opendroneid.android.bluetooth;

import androidx.annotation.NonNull;

import android.util.Log;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.opendroneid.android.Constants;
import org.opendroneid.android.log.LogMessageEntry;

public class OpenDroneIdParser {
    private static final String TAG = "OpenDroneIdParser";
    private static final String DELIM = Constants.DELIM;
    private static final int UOM_GB_DATA_TYPE = 0xFF;
    private static final int UOM_GB_MIN_PACKET_LEN = 6;
    private static final int UOM_GB_MAX_IDENTIFIER_BYTES = 3;
    private static final int UOM_GB_INVALID_LATLON_SENTINEL_A = 0xFFFFFFFF;
    private static final int UOM_GB_INVALID_LATLON_SENTINEL_B = 0x7FFFFFFF;
    private static final int[] UOM_GB_ITEM_ORDER_SPEC = {
            1, 2, 3, 4, 5, 6, 7,
            8, 9, 10, 11, 12, 13, 14,
            15, 16, 17, 18, 19, 20, 21
    };

    public enum Type {
        BASIC_ID(0),
        LOCATION(1),
        AUTH(2),
        SELFID(3),
        SYSTEM(4),
        OPERATOR_ID(5),
        MESSAGE_PACK(0xF);

        Type(int id) { this.id = id; }
        public final int id;

        public static Type fromId(int id) {
            if (id == BASIC_ID.id) {
                return BASIC_ID;
            } else if (id == LOCATION.id) {
                return LOCATION;
            } else if (id == AUTH.id) {
                return AUTH;
            } else if (id == SELFID.id) {
                return SELFID;
            } else if (id == SYSTEM.id) {
                return SYSTEM;
            } else if (id == OPERATOR_ID.id) {
                return OPERATOR_ID;
            } else if (id == MESSAGE_PACK.id) {
                return MESSAGE_PACK;
            } else {
                return null;
            }
        }
    }

    public static class Header {
        public Type type;
        public int version;

        @Override @NonNull
        public String toString() {
            return "Header{" +
                    "type=" + type +
                    ", version=" + version +
                    '}';
        }
    }

    public interface Payload {
        String toCsvString();
    }

    private static final double LAT_LONG_MULTIPLIER = 1e-7;
    private static final double SPEED_VERTICAL_MULTIPLIER = 0.5;

    public static class BasicId implements Payload {
        int idType;
        int uaType;
        final byte[] uasId = new byte[Constants.MAX_ID_BYTE_SIZE];

        public static String csvHeader() {
            return "idType" + DELIM
                    + "uaType" + DELIM
                    + "uasId" + DELIM;
        }

        @Override
        public String toCsvString() {
            return idType + DELIM
                    + uaType + DELIM
                    + new String(uasId) + DELIM;
        }

        @Override @NonNull
        public String toString() {
            return "BasicId{" +
                    "idType=" + idType +
                    ", uaType=" + uaType +
                    ", uasId='" + Arrays.toString(uasId) + '\'' +
                    '}';
        }
    }

    public static class Location implements Payload {
        int status;
        int heightType;
        int EWDirection;
        int speedMult;
        int Direction;
        int speedHori;
        int speedVert;
        int droneLat;
        int droneLon;
        int altitudePressure;
        int altitudeGeodetic;
        int height;
        int horizontalAccuracy;
        int verticalAccuracy;
        int baroAccuracy;
        int speedAccuracy;
        int timestamp;
        int timeAccuracy;
        float distance;

        static double calcSpeed(int value, int mult) {
            if (mult == 0)
                return value * 0.25;
            else
                return (value * 0.75) + (255 * 0.25);
        }

        static double calcDirection(int value, int EW) {
            if (EW == 0)
                return value;
            else
                return value + 180;
        }

        double getDirection() { return calcDirection(Direction, EWDirection); }
        double getSpeedHori() { return calcSpeed(speedHori, speedMult); }

        double getSpeedVert() { return SPEED_VERTICAL_MULTIPLIER * speedVert; }

        double getLatitude() {
            return LAT_LONG_MULTIPLIER * droneLat;
        }
        double getLongitude() {
            return LAT_LONG_MULTIPLIER * droneLon;
        }

        static double calcAltitude(int value) { return (double) value / 2 - 1000; }
        double getAltitudePressure() { return calcAltitude(altitudePressure); }
        double getAltitudeGeodetic() { return calcAltitude(altitudeGeodetic); }
        double getHeight() { return calcAltitude(height); }

        double getTimeAccuracy() { return timeAccuracy * 0.1; }

        public static String csvHeader() {
            return "status" + DELIM
                    + "heightType" + DELIM
                    + "EWDirection" + DELIM
                    + "speedMult" + DELIM
                    + "direction" + DELIM
                    + "speedHori" + DELIM
                    + "speedVert" + DELIM
                    + "droneLat" + DELIM
                    + "droneLon" + DELIM
                    + "altitudePressure" + DELIM
                    + "altitudeGeodetic" + DELIM
                    + "height" + DELIM
                    + "horizontalAccuracy" + DELIM
                    + "verticalAccuracy" + DELIM
                    + "baroAccuracy" + DELIM
                    + "speedAccuracy" + DELIM
                    + "timestamp" + DELIM
                    + "timeAccuracy" + DELIM
                    + "distance" + DELIM;
        }

        @Override
        public String toCsvString() {
            return status + DELIM
                    + heightType + DELIM
                    + EWDirection + DELIM
                    + speedMult + DELIM
                    + Direction + DELIM
                    + speedHori + DELIM
                    + speedVert + DELIM
                    + droneLat + DELIM
                    + droneLon + DELIM
                    + altitudePressure + DELIM
                    + altitudeGeodetic + DELIM
                    + height + DELIM
                    + horizontalAccuracy + DELIM
                    + verticalAccuracy + DELIM
                    + baroAccuracy + DELIM
                    + speedAccuracy + DELIM
                    + timestamp + DELIM
                    + timeAccuracy + DELIM
                    + distance + DELIM;
        }
        
        @Override @NonNull
        public String toString() {
            return "Location{" +
                    "status=" + status +
                    ", heightType=" + heightType +
                    ", EWDirection=" + EWDirection +
                    ", speedMult=" + speedMult +
                    ", direction=" + Direction +
                    ", speedHori=" + speedHori +
                    ", speedVert=" + speedVert +
                    ", droneLat=" + droneLat +
                    ", droneLon=" + droneLon +
                    ", altitudePressure=" + altitudePressure +
                    ", altitudeGeodetic=" + altitudeGeodetic +
                    ", height=" + height +
                    ", horizontalAccuracy=" + horizontalAccuracy +
                    ", verticalAccuracy=" + verticalAccuracy +
                    ", baroAccuracy=" + baroAccuracy +
                    ", speedAccuracy=" + speedAccuracy +
                    ", timestamp=" + timestamp +
                    ", timeAccuracy=" + timeAccuracy +
                    ", distance=" + distance +
                    '}';
        }
    }

    public static class Authentication implements Payload {
        int authType;
        int authDataPage;
        int authLastPageIndex;
        int authLength;
        long authTimestamp;
        final byte[] authData = new byte[Constants.MAX_AUTH_DATA];

        public int getAuthDataPage() { return authDataPage; }

        public static String csvHeader() {
            return "authType" + DELIM
                    + "authDataPage" + DELIM
                    + "authLastPageIndex" + DELIM
                    + "authLength" + DELIM
                    + "authTimestamp" + DELIM
                    + "authData" + DELIM;
        }

        private String authDataToString() {
            StringBuilder sb = new StringBuilder();
            for (byte authDatum : authData) {
                sb.append(String.format("%02X ", authDatum));
            }
            return sb.toString();
        }

        @Override
        public String toCsvString() {
            return authType + DELIM
                    + authDataPage + DELIM
                    + authLastPageIndex + DELIM
                    + authLength + DELIM
                    + authTimestamp + DELIM
                    + authDataToString() + DELIM;
        }

        @Override @NonNull
        public String toString() {
            return "Authentication{" +
                    "authType=" + authType +
                    ", authDataPage=" + authDataPage +
                    ", authLastPageIndex=" + authLastPageIndex +
                    ", authLength=" + authLength +
                    ", authTimestamp=" + authTimestamp +
                    ", authData='" + Arrays.toString(authData) + '\'' +
                    '}';
        }
    }

    public static class SelfID implements Payload {
        int descriptionType;
        final byte[] operationDescription = new byte[Constants.MAX_STRING_BYTE_SIZE];

        public static String csvHeader() {
            return "descriptionType" + DELIM
                    + "operationDescription" + DELIM;
        }

        @Override
        public String toCsvString() {
            return descriptionType + DELIM
                    + new String(operationDescription) + DELIM;
        }

        @Override @NonNull
        public String toString() {
            return "SelfID{" +
                    "descriptionType=" + descriptionType +
                    ", operationDescription='" + Arrays.toString(operationDescription) + '\'' +
                    '}';
        }
    }

    public static class SystemMsg implements Payload {
        int operatorLocationType;
        int classificationType;
        int operatorLatitude;
        int operatorLongitude;
        int areaCount;
        int areaRadius;
        int areaCeiling;
        int areaFloor;
        int category;
        int classValue;
        int operatorAltitudeGeo;
        long systemTimestamp;

        double getLatitude() {
            return LAT_LONG_MULTIPLIER * operatorLatitude;
        }
        double getLongitude() {
            return LAT_LONG_MULTIPLIER * operatorLongitude;
        }

        int getAreaRadius() { return areaRadius * 10; }
        static double calcAltitude(int value) { return (double) value / 2 - 1000; }
        double getAreaCeiling() { return calcAltitude(areaCeiling); }
        double getAreaFloor() { return calcAltitude(areaFloor); }
        double getOperatorAltitudeGeo() { return calcAltitude(operatorAltitudeGeo); }

        public static String csvHeader() {
            return "operatorLocationType" + DELIM
                    + "classificationType" + DELIM
                    + "operatorLatitude" + DELIM
                    + "operatorLongitude" + DELIM
                    + "areaCount" + DELIM
                    + "areaRadius" + DELIM
                    + "areaCeiling" + DELIM
                    + "areaFloor" + DELIM
                    + "category" + DELIM
                    + "classValue" + DELIM
                    + "operatorAltitudeGeo" + DELIM
                    + "systemTimestamp" + DELIM;
        }

        @Override
        public String toCsvString() {
            return operatorLocationType + DELIM
                    + classificationType + DELIM
                    + operatorLatitude + DELIM
                    + operatorLongitude + DELIM
                    + areaCount + DELIM
                    + areaRadius + DELIM
                    + areaCeiling + DELIM
                    + areaFloor + DELIM
                    + category + DELIM
                    + classValue + DELIM
                    + operatorAltitudeGeo + DELIM
                    + systemTimestamp + DELIM;
        }

        @Override @NonNull
        public String toString() {
            return "PilotLocation{" +
                    "operatorLocationType=" + operatorLocationType +
                    ", classificationType=" + classificationType +
                    ", operatorLatitude=" + operatorLatitude +
                    ", operatorLongitude=" + operatorLongitude +
                    ", areaCount=" + areaCount +
                    ", areaRadius=" + areaRadius +
                    ", areaCeiling=" + areaCeiling +
                    ", areaFloor=" + areaFloor +
                    ", category=" + category +
                    ", class=" + classValue +
                    ", operatorAltitudeGeo=" + operatorAltitudeGeo +
                    ", systemTimestamp=" + systemTimestamp +
                    '}';
        }
    }

    public static class OperatorID implements Payload {
        int operatorIdType;
        final byte[] operatorId = new byte[Constants.MAX_ID_BYTE_SIZE];

        public static String csvHeader() {
            return "operatorIdType" + DELIM
                    + "operatorId" + DELIM;
        }

        @Override
        public String toCsvString() {
            return operatorIdType + DELIM
                    + new String(operatorId) + DELIM;
        }
        @Override @NonNull
        public String toString() {
            return "OperatorID{" +
                    "operatorIdType=" + operatorIdType +
                    ", operatorId='" + Arrays.toString(operatorId) + '\'' +
                    '}';
        }
    }

    public static class MessagePack implements Payload {
        int messageSize;
        int messagesInPack;
        final byte[] messages = new byte[Constants.MAX_MESSAGE_PACK_SIZE];

        @Override @NonNull
        public String toString() {
            return "MessagePack{" +
                    "messageSize=" + messageSize +
                    ", messagesInPack=" + messagesInPack +
                    ", messages='" + Arrays.toString(messages) + '\'' +
                    '}';
        }

        @Override public String toCsvString() { return null; }
    }

    public static class Message<T extends Payload> implements Comparable<Message<T>> {
        final int msgCounter;
        final long timestamp;
        public final Header header;
        public final T payload;

        Message(Header header, T payload, long timestamp, int msgCounter) {
            this.msgCounter = msgCounter;
            this.header = header;
            this.payload = payload;
            this.timestamp = timestamp;
        }

        @Override
        public int compareTo(@NonNull Message o)
        {
            if (this.header.type == Type.AUTH && o.header.type == Type.AUTH ) {
                Authentication authThis = (OpenDroneIdParser.Authentication) this.payload;
                Authentication authO = (OpenDroneIdParser.Authentication) o.payload;
                return (authThis.authDataPage - authO.authDataPage);
            } else {
                return this.header.type.compareTo(o.header.type);
            }
        }
    }

    static Message<Payload> parseData(byte[] payload, int offset, long timestamp,
                                      LogMessageEntry logMessageEntry,
                                      android.location.Location receiverLocation) {
        if (offset <= 0 || payload.length < offset + Constants.MAX_MESSAGE_SIZE)
            return null;

        int msgCounter = payload[offset - 1] & 0xFF;
        return parseMessage(payload, offset, timestamp, logMessageEntry, receiverLocation, msgCounter);
    }

    static Message<Payload> parseMessage(byte[] payload, int offset, long timestamp,
                                         LogMessageEntry logMessageEntry,
                                         android.location.Location receiverLocation, int msgCounter) {
        if (payload.length < offset + Constants.MAX_MESSAGE_SIZE)
            return null;

        ByteBuffer byteBuffer = ByteBuffer.wrap(payload, offset, Constants.MAX_MESSAGE_SIZE);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);

        Header header = new Header();
        int b = byteBuffer.get() & 0xFF;
        int type = (b & 0xF0) >> 4;
        header.type = Type.fromId(type);
        if (header.type == null) {
            Log.e(TAG, "Header type unknown");
            return null;
        }
        header.version = b & 0x0F;

        Payload payloadObj = null;

        switch (header.type) {
            case BASIC_ID:
                payloadObj = parseBasicId(byteBuffer);
                break;
            case LOCATION:
                payloadObj = parseLocation(byteBuffer, receiverLocation);
                break;
            case AUTH:
                payloadObj = parseAuthentication(byteBuffer);
                break;
            case SELFID:
                payloadObj = parseSelfID(byteBuffer);
                break;
            case SYSTEM:
                payloadObj = parseSystem(byteBuffer);
                break;
            case OPERATOR_ID:
                payloadObj = parseOperatorID(byteBuffer);
                break;
            case MESSAGE_PACK:
                payloadObj = parseMessagePack(payload, offset);
                break;
            default:
                Log.w(TAG, "Received unhandled message type: id=" + type);

        }
        Message<Payload> message = new Message<>(header, payloadObj, timestamp, msgCounter);
        logMessageEntry.setMsgVersion(message.header.version);
        if (header.type != Type.MESSAGE_PACK)
            logMessageEntry.add(message);
        return message;
    }

    private static BasicId parseBasicId(ByteBuffer byteBuffer) {
        BasicId basicId = new BasicId();

        int type = byteBuffer.get();
        basicId.idType = (type & 0xF0) >> 4;
        basicId.uaType = type & 0x0F;
        byteBuffer.get(basicId.uasId, 0,Constants.MAX_ID_BYTE_SIZE);
        return basicId;
    }

    private static Location parseLocation(ByteBuffer byteBuffer,
                                          android.location.Location receiverLocation) {
        Location location = new Location();

        int b = byteBuffer.get();
        location.status = (b & 0xF0) >> 4;
        location.heightType = (b & 0x04) >> 2;
        location.EWDirection = (b & 0x02) >> 1;
        location.speedMult = b & 0x01;

        location.Direction = byteBuffer.get() & 0xFF;
        location.speedHori = byteBuffer.get() & 0xFF;
        location.speedVert = byteBuffer.get();

        location.droneLat = byteBuffer.getInt();
        location.droneLon = byteBuffer.getInt();

        location.altitudePressure = byteBuffer.getShort() & 0xFFFF;
        location.altitudeGeodetic = byteBuffer.getShort() & 0xFFFF;
        location.height = byteBuffer.getShort() & 0xFFFF;

        int horiVertAccuracy = byteBuffer.get();
        location.horizontalAccuracy = horiVertAccuracy & 0x0F;
        location.verticalAccuracy = (horiVertAccuracy & 0xF0) >> 4;
        int speedBaroAccuracy = byteBuffer.get();
        location.baroAccuracy = (speedBaroAccuracy & 0xF0) >> 4;
        location.speedAccuracy = speedBaroAccuracy & 0x0F;
        location.timestamp = byteBuffer.getShort() & 0xFFFF;
        location.timeAccuracy = byteBuffer.get() & 0x0F;

        // Use an older retrieved receiver location to calculate the distance to the drone
        if (location.droneLat != 0 && location.droneLon != 0) {
            android.location.Location droneLoc = new android.location.Location("");
            droneLoc.setLatitude(location.getLatitude());
            droneLoc.setLongitude(location.getLongitude());
            if (receiverLocation != null)
                location.distance = receiverLocation.distanceTo(droneLoc);
        }

        return location;
    }

    private static Authentication parseAuthentication(ByteBuffer byteBuffer) {
        Authentication authentication = new Authentication();

        int type = byteBuffer.get();
        authentication.authType = (type & 0xF0) >> 4;
        authentication.authDataPage = type & 0x0F;

        int offset = 0;
        int amount = Constants.MAX_AUTH_PAGE_ZERO_SIZE;
        if (authentication.authDataPage == 0) {
            authentication.authLastPageIndex = byteBuffer.get() & 0xFF;
            authentication.authLength = byteBuffer.get() & 0xFF;
            authentication.authTimestamp = byteBuffer.getInt() & 0xFFFFFFFFL;

            // For an explanation, please see the description for struct ODID_Auth_data in:
            // https://github.com/opendroneid/opendroneid-core-c/blob/master/libopendroneid/opendroneid.h
            int len = authentication.authLastPageIndex * Constants.MAX_AUTH_PAGE_NON_ZERO_SIZE +
                    Constants.MAX_AUTH_PAGE_ZERO_SIZE;
            if (authentication.authLastPageIndex >= Constants.MAX_AUTH_DATA_PAGES ||
                    authentication.authLength > len) {
                authentication.authLastPageIndex = 0;
                authentication.authLength = 0;
                authentication.authTimestamp = 0;
            } else {
                // Display both normal authentication data and any possible additional data
                authentication.authLength = len;
            }
        } else {
            offset = Constants.MAX_AUTH_PAGE_ZERO_SIZE +
                    (authentication.authDataPage - 1) * Constants.MAX_AUTH_PAGE_NON_ZERO_SIZE;
            amount = Constants.MAX_AUTH_PAGE_NON_ZERO_SIZE;
        }
        if (authentication.authDataPage >= 0 && authentication.authDataPage < Constants.MAX_AUTH_DATA_PAGES)
            for (int i = offset; i < offset + amount; i++)
                authentication.authData[i] = byteBuffer.get();
        return authentication;
    }

    private static SelfID parseSelfID(ByteBuffer byteBuffer) {
        SelfID selfID = new SelfID();
        selfID.descriptionType = byteBuffer.get() & 0xFF;
        byteBuffer.get(selfID.operationDescription, 0, Constants.MAX_STRING_BYTE_SIZE);
        return selfID;
    }

    private static SystemMsg parseSystem(ByteBuffer byteBuffer) {
        SystemMsg s = new SystemMsg();

        int b = byteBuffer.get();
        s.operatorLocationType = b & 0x03;
        s.classificationType = (b & 0x1C) >> 2;
        s.operatorLatitude = byteBuffer.getInt();
        s.operatorLongitude = byteBuffer.getInt();
        s.areaCount = byteBuffer.getShort() & 0xFFFF;
        s.areaRadius = byteBuffer.get() & 0xFF;
        s.areaCeiling = byteBuffer.getShort() & 0xFFFF;
        s.areaFloor = byteBuffer.getShort() & 0xFFFF;
        b = byteBuffer.get();
        s.category = (b & 0xF0) >> 4;
        s.classValue = b & 0x0F;
        s.operatorAltitudeGeo = byteBuffer.getShort() & 0xFFFF;
        s.systemTimestamp = byteBuffer.getInt() & 0xFFFFFFFFL;
        return s;
    }

    private static OperatorID parseOperatorID(ByteBuffer byteBuffer) {
        OperatorID operatorID = new OperatorID();
        operatorID.operatorIdType = byteBuffer.get() & 0xFF;
        byteBuffer.get(operatorID.operatorId, 0, Constants.MAX_ID_BYTE_SIZE);
        return operatorID;
    }


    private static MessagePack parseMessagePack(byte[] payload, int offset) {
        ByteBuffer byteBuffer = ByteBuffer.wrap(payload, offset + 1, 2);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);

        MessagePack messagePack = new MessagePack();
        messagePack.messageSize = byteBuffer.get() & 0xFF;
        messagePack.messagesInPack = byteBuffer.get() & 0xFF;

        if (messagePack.messageSize != Constants.MAX_MESSAGE_SIZE ||
            messagePack.messagesInPack <= 0 ||
            messagePack.messagesInPack > Constants.MAX_MESSAGES_IN_PACK ||
            payload.length < offset + 1 + 2 + messagePack.messageSize*messagePack.messagesInPack)
            return null;

        // Now that we know how much data is in the message, re-wrap and extract the data
        byteBuffer = ByteBuffer.wrap(payload, offset + 1 + 2, messagePack.messageSize*messagePack.messagesInPack);
        byteBuffer.get(messagePack.messages, 0, messagePack.messageSize * messagePack.messagesInPack);
        return messagePack;
    }

    public static class GbData {
        public int versionMinor;

        public String uniqueProductId;
        public String registrationMark;

        public Integer operationCategory;
        public Integer uasClass;
        public Integer stationLocType;

        public Double stationLon;
        public Double stationLat;
        public Double stationGeoAlt;

        public Double uasLon;
        public Double uasLat;
        public Double trackDeg;
        public Double groundSpeed;
        public Double relativeAlt;
        public Double verticalSpeed;
        public Double uasGeoAlt;
        public Double uasBaroAlt;

        public Integer status;
        public Integer coordinateSystem;
        public Integer hacc;
        public Integer vacc;
        public Integer sacc;

        public Long unixTimeMs;
        public Integer tacc;
    }

    static GbData parseGbData(byte[] payload, int offset) {
        if (payload == null || offset < 0 || payload.length < offset + UOM_GB_MIN_PACKET_LEN)
            return null;

        final int dataType = payload[offset] & 0xFF;
        if (dataType != UOM_GB_DATA_TYPE)
            return null;

        final int versionByte = payload[offset + 1] & 0xFF;
        if ((versionByte & 0xE0) != 0x20)
            return null;

        final int contentLen = payload[offset + 2] & 0xFF;
        if (contentLen > 200)
            return null;

        byte[] identifier = new byte[UOM_GB_MAX_IDENTIFIER_BYTES];
        int idBytes = 0;
        int idPos = offset + 3;
        while (idBytes < UOM_GB_MAX_IDENTIFIER_BYTES) {
            if (idPos + idBytes >= payload.length)
                return null;
            final byte id = payload[idPos + idBytes];
            identifier[idBytes++] = id;
            if ((id & 0x01) == 0)
                break;
        }

        if (idBytes <= 0 || idBytes > UOM_GB_MAX_IDENTIFIER_BYTES)
            return null;

        final int itemsOffset = idPos + idBytes;
        if (itemsOffset + contentLen > payload.length)
            return null;

        final int versionMinor = versionByte & 0x1F;

        return parseGbDataWithItemOrder(
                payload,
                itemsOffset,
                contentLen,
                identifier,
                idBytes,
                versionMinor,
                UOM_GB_ITEM_ORDER_SPEC);
    }

    private static GbData parseGbDataWithItemOrder(byte[] payload,
                                                   int itemsOffset,
                                                   int contentLen,
                                                   byte[] identifier,
                                                   int idBytes,
                                                   int versionMinor,
                                                   int[] itemOrder) {
        ByteBuffer byteBuffer = ByteBuffer.wrap(payload, itemsOffset, contentLen).order(ByteOrder.LITTLE_ENDIAN);
        GbData gb = new GbData();
        gb.versionMinor = versionMinor;

        for (int item : itemOrder) {
            if (!isGbItemPresent(identifier, idBytes, item))
                continue;

            switch (item) {
                case 1:
                    if (byteBuffer.remaining() < 20)
                        return null;
                    gb.uniqueProductId = readAscii(byteBuffer, 20);
                    break;
                case 2:
                    if (byteBuffer.remaining() < 8)
                        return null;
                    gb.registrationMark = readAscii(byteBuffer, 8);
                    break;
                case 3:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.operationCategory = byteBuffer.get() & 0xFF;
                    break;
                case 4:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.uasClass = byteBuffer.get() & 0xFF;
                    break;
                case 5:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.stationLocType = byteBuffer.get() & 0xFF;
                    break;
                case 6:
                    if (byteBuffer.remaining() < 8)
                        return null;
                    int stationRawFirst = byteBuffer.getInt();
                    int stationRawSecond = byteBuffer.getInt();
                    Double[] stationPair = decodeGbCoordinatePair(stationRawFirst, stationRawSecond);
                    gb.stationLon = stationPair[0];
                    gb.stationLat = stationPair[1];
                    break;
                case 7:
                    if (byteBuffer.remaining() < 2)
                        return null;
                    gb.stationGeoAlt = decodeAltitudeFrom1000Offset(byteBuffer.getShort() & 0xFFFF);
                    break;
                case 8:
                    if (byteBuffer.remaining() < 8)
                        return null;
                    int uasRawFirst = byteBuffer.getInt();
                    int uasRawSecond = byteBuffer.getInt();
                    Double[] uasPair = decodeGbCoordinatePair(uasRawFirst, uasRawSecond);
                    gb.uasLon = uasPair[0];
                    gb.uasLat = uasPair[1];
                    break;
                case 9:
                    if (byteBuffer.remaining() < 2)
                        return null;
                    gb.trackDeg = decodeTenths(byteBuffer.getShort() & 0xFFFF);
                    break;
                case 10:
                    if (byteBuffer.remaining() < 2)
                        return null;
                    gb.groundSpeed = decodeTenths(byteBuffer.getShort() & 0xFFFF);
                    break;
                case 11:
                    if (byteBuffer.remaining() < 2)
                        return null;
                    gb.relativeAlt = decodeAltitudeFrom9000Offset(byteBuffer.getShort() & 0xFFFF);
                    break;
                case 12:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.verticalSpeed = decodeVerticalSpeed(byteBuffer.get() & 0xFF);
                    break;
                case 13:
                    if (byteBuffer.remaining() < 2)
                        return null;
                    gb.uasGeoAlt = decodeAltitudeFrom1000Offset(byteBuffer.getShort() & 0xFFFF);
                    break;
                case 14:
                    if (byteBuffer.remaining() < 2)
                        return null;
                    gb.uasBaroAlt = decodeAltitudeFrom1000Offset(byteBuffer.getShort() & 0xFFFF);
                    break;
                case 15:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.status = byteBuffer.get() & 0xFF;
                    break;
                case 16:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.coordinateSystem = byteBuffer.get() & 0xFF;
                    break;
                case 17:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.hacc = byteBuffer.get() & 0xFF;
                    break;
                case 18:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.vacc = byteBuffer.get() & 0xFF;
                    break;
                case 19:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.sacc = byteBuffer.get() & 0xFF;
                    break;
                case 20:
                    if (byteBuffer.remaining() < 6)
                        return null;
                    gb.unixTimeMs = readLe48(byteBuffer);
                    break;
                case 21:
                    if (byteBuffer.remaining() < 1)
                        return null;
                    gb.tacc = byteBuffer.get() & 0xFF;
                    break;
                default:
                    return null;
            }
        }

        if (byteBuffer.remaining() != 0)
            return null;

        return gb;
    }

    private static boolean isGbItemPresent(byte[] id, int idBytes, int item) {
        if (item < 1 || item > 21)
            return false;

        int byteIndex = (item - 1) / 7;
        if (byteIndex >= idBytes)
            return false;

        int bitInGroup = (item - 1) % 7;
        int mask = 0x80 >> bitInGroup;
        return (id[byteIndex] & mask) != 0;
    }

    private static String readAscii(ByteBuffer byteBuffer, int length) {
        byte[] value = new byte[length];
        byteBuffer.get(value, 0, length);

        int end = length;
        while (end > 0 && value[end - 1] == 0)
            end--;

        return new String(value, 0, end, StandardCharsets.US_ASCII);
    }

    private static Double decodeTenths(int raw) {
        if (raw == 0xFFFF)
            return null;
        return raw / 10.0;
    }

    private static Double decodeAltitudeFrom1000Offset(int raw) {
        if (raw == 0)
            return null;
        return (raw / 2.0) - 1000.0;
    }

    private static Double decodeAltitudeFrom9000Offset(int raw) {
        if (raw == 0)
            return null;
        return (raw / 2.0) - 9000.0;
    }

    private static Double decodeVerticalSpeed(int raw) {
        if (raw == 0xFF)
            return null;

        int magnitude = raw & 0x7F;
        double value = magnitude / 2.0;
        boolean down = (raw & 0x80) != 0;
        return down ? -value : value;
    }

    private static long readLe48(ByteBuffer byteBuffer) {
        long value = 0;
        for (int i = 0; i < 6; i++) {
            value |= ((long) byteBuffer.get() & 0xFFL) << (8 * i);
        }
        return value;
    }

    private static boolean isGbInvalidCoordinateSentinel(int raw) {
        return raw == UOM_GB_INVALID_LATLON_SENTINEL_A || raw == UOM_GB_INVALID_LATLON_SENTINEL_B;
    }

    private static Double decodeGbLongitude(int raw) {
        if (isGbInvalidCoordinateSentinel(raw))
            return null;

        double value = raw * LAT_LONG_MULTIPLIER;
        if (value < -180.0 || value > 180.0)
            return null;
        return value;
    }

    private static Double decodeGbLatitude(int raw) {
        if (isGbInvalidCoordinateSentinel(raw))
            return null;

        double value = raw * LAT_LONG_MULTIPLIER;
        if (value < -90.0 || value > 90.0)
            return null;
        return value;
    }

    private static Double[] decodeGbCoordinatePair(int firstRaw, int secondRaw) {
        // Preferred GB order: longitude first, latitude second.
        Double lonSpecOrder = decodeGbLongitude(firstRaw);
        Double latSpecOrder = decodeGbLatitude(secondRaw);

        // Fallback for non-standard payloads: latitude first, longitude second.
        Double lonSwapped = decodeGbLongitude(secondRaw);
        Double latSwapped = decodeGbLatitude(firstRaw);

        if (lonSpecOrder != null && latSpecOrder != null) {
            return new Double[] {lonSpecOrder, latSpecOrder};
        }
        if (lonSwapped != null && latSwapped != null) {
            return new Double[] {lonSwapped, latSwapped};
        }

        int specScore = (lonSpecOrder != null ? 1 : 0) + (latSpecOrder != null ? 1 : 0);
        int swappedScore = (lonSwapped != null ? 1 : 0) + (latSwapped != null ? 1 : 0);
        if (swappedScore > specScore) {
            return new Double[] {lonSwapped, latSwapped};
        }
        return new Double[] {lonSpecOrder, latSpecOrder};
    }
}
