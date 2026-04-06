/*
 * Copyright (C) 2019 Intel Corporation
 *
 * SPDX-License-Identifier: Apache-2.0
 *
 */
package org.opendroneid.android.data;

import android.content.res.Resources;

import androidx.annotation.NonNull;

import org.opendroneid.android.R;

import java.util.Locale;

public class LocationData extends MessageData {

    private StatusEnum status;
    private Integer gbStatusCode;
    private heightTypeEnum heightType;
    private double direction;
    private double speedHorizontal;
    private double speedVertical;
    private double latitude;
    private double longitude;
    private double altitudePressure;
    private double altitudeGeodetic;
    private double height;
    private HorizontalAccuracyEnum horizontalAccuracy;
    private Integer gbHorizontalAccuracyClass;
    private VerticalAccuracyEnum verticalAccuracy;
    private Integer gbVerticalAccuracyClass;
    private VerticalAccuracyEnum baroAccuracy;
    private SpeedAccuracyEnum speedAccuracy;
    private Integer gbSpeedAccuracyClass;
    private double locationTimestamp;
    private double timeAccuracy;
    private Integer gbTimestampAccuracyClass;
    private float distance;

    public LocationData() {
        super();
        status = StatusEnum.Undeclared;
        gbStatusCode = null;
        heightType = heightTypeEnum.Takeoff;
        direction = 361; // 361 is the Invalid value in the specification
        speedHorizontal = 255; // 255 is the Invalid value in the specification
        speedVertical = 63; // 63 is the Invalid value in the specification
        latitude = 0;
        longitude = 0;
        altitudePressure = -1000; // -1000 is the Invalid value in the specification
        altitudeGeodetic = -1000; // -1000 is the Invalid value in the specification
        height = -1000; // -1000 is the Invalid value in the specification
        horizontalAccuracy = HorizontalAccuracyEnum.Unknown;
        gbHorizontalAccuracyClass = null;
        verticalAccuracy = VerticalAccuracyEnum.Unknown;
        gbVerticalAccuracyClass = null;
        baroAccuracy = VerticalAccuracyEnum.Unknown;
        speedAccuracy = SpeedAccuracyEnum.Unknown;
        gbSpeedAccuracyClass = null;
        locationTimestamp = 0xFFFF; // 0xFFFF is the Invalid value in the specification
        timeAccuracy = 0;
        gbTimestampAccuracyClass = null;
    }

    public enum StatusEnum {
        Undeclared,
        Ground,
        Airborne,
        Emergency,
        Remote_ID_System_Failure  { @NonNull public String toString() { return "Rem_ID_Sys_Fail"; } },
        Remote_ID_System_Failure_Emergency { @NonNull public String toString() { return "Rem_ID_Sys_Fail_Emerg"; } },
    }
    public StatusEnum getStatus() { return status; }
    public void setStatus(int status) {
        if (status < 0 || status > 255) {
            gbStatusCode = null;
            this.status = StatusEnum.Undeclared;
            return;
        }

        gbStatusCode = status;
        switch(status) {
            case 1: this.status = StatusEnum.Ground; break;
            case 2: this.status = StatusEnum.Airborne; break;
            case 3: this.status = StatusEnum.Emergency; break;
            case 4: this.status = StatusEnum.Remote_ID_System_Failure; break;
            case 5: this.status = StatusEnum.Remote_ID_System_Failure_Emergency; break;
            default: this.status = StatusEnum.Undeclared; break;
        }
    }

    public String getStatusDisplayString(Resources res) {
        if (gbStatusCode != null)
            return gbStatusCode + " (" + mapGbStatusName(gbStatusCode) + ")";
        return mapStatusEnumName(status, res);
    }

    private static String mapStatusEnumName(StatusEnum value, Resources res) {
        if (value == null)
            return res.getString(R.string.unknown);

        switch (value) {
            case Ground:
                return "地面";
            case Airborne:
                return "空中";
            case Emergency:
                return "紧急状态";
            case Remote_ID_System_Failure:
                return "运行识别发送功能失效（非紧急）";
            case Remote_ID_System_Failure_Emergency:
                return "运行识别发送功能失效（紧急）";
            case Undeclared:
            default:
                return "未报告";
        }
    }

    public enum heightTypeEnum {
        Takeoff,
        Ground,
    }
    public heightTypeEnum getHeightType() { return heightType; }
    public void setHeightType(int heightType) {
        if (heightType == 1)
            this.heightType = heightTypeEnum.Ground;
        else
            this.heightType = heightTypeEnum.Takeoff;
    }

    public double getDirection() { return direction; }
    public String getDirectionAsString(Resources res) {
        if (direction != 361)
            return String.format(Locale.US,"%3.0f deg", direction);
        else
            return res.getString(R.string.unknown);
    }
    public void setDirection(double direction) {
        if (direction < 0 || direction > 360)
            direction = 361; // 361 is defined in the specification as the Invalid value
        this.direction = direction;
    }

    public double getSpeedHorizontal() { return speedHorizontal; }
    public String getSpeedHorizontalAsString(Resources res) {
        if (speedHorizontal != 255)
            return String.format(Locale.US,"%3.2f m/s", speedHorizontal);
        else
            return res.getString(R.string.unknown);
    }
    public String getSpeedHorizontalLessPreciseAsString(Resources res) {
        if (speedHorizontal != 255)
            return String.format(Locale.US,"%3.0fm/s", speedHorizontal);
        else
            return res.getString(R.string.unknown);
    }
    public void setSpeedHorizontal(double speedHorizontal) {
        if (speedHorizontal < 0 || speedHorizontal > 254.25)
            speedHorizontal = 255; // 255 is defined in the specification as the Invalid value
        this.speedHorizontal = speedHorizontal;
    }

    public double getSpeedVertical() { return speedVertical; }
    public String getSpeedVerticalAsString(Resources res) {
        if (speedVertical != 63)
            return String.format(Locale.US,"%3.2f m/s", speedVertical);
        else
            return res.getString(R.string.unknown);
    }
    public void setSpeedVertical(double speedVertical) {
        if (speedVertical < -62 || speedVertical > 62)
            speedVertical = 63; // 63 is defined in the specification as the Invalid value
        this.speedVertical = speedVertical;
    }

    public double getLatitude() { return latitude; }
    public String getLatitudeAsString(Resources res) {
        if (latitude == 0 && longitude == 0)
            return res.getString(R.string.unknown);
        return String.format(Locale.US,"%3.7f", latitude);
    }
    public void setLatitude(double latitude) {
        if (latitude < -90 || latitude > 90) {
            latitude = 0;
            this.longitude = 0; // both equal to zero is defined in the specification as the Invalid value
        }
        this.latitude = latitude;
    }

    public double getLongitude() { return longitude; }
    public String getLongitudeAsString(Resources res) {
        if (latitude == 0 && longitude == 0)
            return res.getString(R.string.unknown);
        return String.format(Locale.US,"%3.7f", longitude);
    }
    public void setLongitude(double longitude) {
        if (longitude < -180 || longitude > 180) {
            this.latitude = 0;
            longitude = 0; // both equal to zero is defined in the specification as the Invalid value
        }
        this.longitude = longitude;
    }

    private String getAltitudeAsString(double altitude, Resources res) {
        if (altitude == -1000)
            return res.getString(R.string.unknown);
        return String.format(Locale.US,"%3.1f m", altitude);
    }
    public double getAltitudePressure() { return altitudePressure; }
    public String getAltitudePressureAsString(Resources res) { return getAltitudeAsString(altitudePressure, res); }
    public void setAltitudePressure(double altitudePressure) {
        if (altitudePressure < -1000 || altitudePressure > 31767)
            altitudePressure = -1000; // -1000 is defined in the specification as the Invalid value
        this.altitudePressure = altitudePressure;
    }
    public double getAltitudeGeodetic() { return altitudeGeodetic; }
    public String getAltitudeGeodeticAsString(Resources res) { return getAltitudeAsString(altitudeGeodetic, res); }
    public void setAltitudeGeodetic(double altitudeGeodetic) {
        if (altitudeGeodetic < -1000 || altitudeGeodetic > 31767)
            altitudeGeodetic = -1000; // -1000 is defined in the specification as the Invalid value
        this.altitudeGeodetic = altitudeGeodetic;
    }
    public double getHeight() { return height; }
    public String getHeightAsString(Resources res) { return getAltitudeAsString(height, res); }
    public String getHeightLessPreciseAsString(Resources res) {
        if (height == -1000)
            return res.getString(R.string.unknown);
        return String.format(Locale.US,"%3.0fm", height);
    }
    public void setHeight(double height) {
        if (height < -1000 || height > 31767)
            height = -1000; // -1000 is defined in the specification as the Invalid value
        this.height = height;
    }

    public enum HorizontalAccuracyEnum {
        Unknown,
        kilometers_18_52,
        kilometers_7_408,
        kilometers_3_704,
        kilometers_1_852,
        meters_926,
        meters_555_6,
        meters_185_2,
        meters_92_6,
        meters_30,
        meters_10,
        meters_3,
        meters_1,
    }
    public HorizontalAccuracyEnum getHorizontalAccuracy() { return horizontalAccuracy; }
    public String getHorizontalAccuracyAsString(Resources res) {
        switch(horizontalAccuracy) {
            case kilometers_18_52: return "< 18.52 km";
            case kilometers_7_408: return "< 7.408 km";
            case kilometers_3_704: return "< 3.704 km";
            case kilometers_1_852: return "< 1.852 km";
            case meters_926: return "< 926 m";
            case meters_555_6: return "< 555.6 m";
            case meters_185_2: return "< 185.2 m";
            case meters_92_6: return "< 92.6 m";
            case meters_30: return "< 30 m";
            case meters_10: return "< 10 m";
            case meters_3: return "< 3 m";
            case meters_1: return "< 1 m";
            default: return res.getString(R.string.unknown);
        }
    }
    public void setHorizontalAccuracy(int horizontalAccuracy) {
        if (horizontalAccuracy < 0 || horizontalAccuracy > 255) {
            gbHorizontalAccuracyClass = null;
        } else {
            gbHorizontalAccuracyClass = horizontalAccuracy;
        }

        switch(horizontalAccuracy) {
            case 1: this.horizontalAccuracy = HorizontalAccuracyEnum.kilometers_18_52; break;
            case 2: this.horizontalAccuracy = HorizontalAccuracyEnum.kilometers_7_408; break;
            case 3: this.horizontalAccuracy = HorizontalAccuracyEnum.kilometers_3_704; break;
            case 4: this.horizontalAccuracy = HorizontalAccuracyEnum.kilometers_1_852; break;
            case 5: this.horizontalAccuracy = HorizontalAccuracyEnum.meters_926; break;
            case 6: this.horizontalAccuracy = HorizontalAccuracyEnum.meters_555_6; break;
            case 7: this.horizontalAccuracy = HorizontalAccuracyEnum.meters_185_2; break;
            case 8: this.horizontalAccuracy = HorizontalAccuracyEnum.meters_92_6; break;
            case 9: this.horizontalAccuracy = HorizontalAccuracyEnum.meters_30; break;
            case 10: this.horizontalAccuracy = HorizontalAccuracyEnum.meters_10; break;
            case 11: this.horizontalAccuracy = HorizontalAccuracyEnum.meters_3; break;
            case 12: this.horizontalAccuracy = HorizontalAccuracyEnum.meters_1; break;
            default: this.horizontalAccuracy = HorizontalAccuracyEnum.Unknown; break;
        }
    }

    public String getHorizontalAccuracyClassDisplayString(Resources res) {
        if (gbHorizontalAccuracyClass != null)
            return gbHorizontalAccuracyClass + " (" + mapGbHorizontalAccuracyName(gbHorizontalAccuracyClass) + ")";
        return getHorizontalAccuracyAsString(res);
    }

    public enum VerticalAccuracyEnum {
        Unknown,
        meters_150,
        meters_45,
        meters_25,
        meters_10,
        meters_3,
        meters_1,
    }
    public VerticalAccuracyEnum getVerticalAccuracy() { return verticalAccuracy; }
    public String getVerticalAccuracyAsString(VerticalAccuracyEnum accuracy, Resources res) {
        switch(accuracy) {
            case meters_150: return "< 150 m";
            case meters_45: return "< 45 m";
            case meters_25: return "< 25 m";
            case meters_10: return "< 10 m";
            case meters_3: return "< 3 m";
            case meters_1: return "< 1 m";
            default: return res.getString(R.string.unknown);
        }
    }
    private VerticalAccuracyEnum intToVerticalAccuracy(int verticalAccuracy) {
        switch(verticalAccuracy) {
            case 1: return VerticalAccuracyEnum.meters_150;
            case 2: return VerticalAccuracyEnum.meters_45;
            case 3: return VerticalAccuracyEnum.meters_25;
            case 4: return VerticalAccuracyEnum.meters_10;
            case 5: return VerticalAccuracyEnum.meters_3;
            case 6: return VerticalAccuracyEnum.meters_1;
            default: return VerticalAccuracyEnum.Unknown;
        }
    }
    public void setVerticalAccuracy(int verticalAccuracy) {
        if (verticalAccuracy < 0 || verticalAccuracy > 255) {
            gbVerticalAccuracyClass = null;
        } else {
            gbVerticalAccuracyClass = verticalAccuracy;
        }
        this.verticalAccuracy = intToVerticalAccuracy(verticalAccuracy);
    }
    public VerticalAccuracyEnum getBaroAccuracy() { return baroAccuracy; }
    public void setBaroAccuracy(int verticalAccuracy) {
        this.baroAccuracy = intToVerticalAccuracy(verticalAccuracy);
    }

    public String getVerticalAccuracyClassDisplayString(Resources res) {
        if (gbVerticalAccuracyClass != null)
            return gbVerticalAccuracyClass + " (" + mapGbVerticalAccuracyName(gbVerticalAccuracyClass) + ")";
        return getVerticalAccuracyAsString(verticalAccuracy, res);
    }

    public enum SpeedAccuracyEnum {
        Unknown,
        meter_per_second_10,
        meter_per_second_3,
        meter_per_second_1,
        meter_per_second_0_3,
    }
    public SpeedAccuracyEnum getSpeedAccuracy() { return speedAccuracy; }
    public String getSpeedAccuracyAsString(Resources res) {
        switch(speedAccuracy) {
            case meter_per_second_10: return "< 10 m/s";
            case meter_per_second_3: return "< 3 m/s";
            case meter_per_second_1: return "< 1 m/s";
            case meter_per_second_0_3: return "< 0.3 m/s";
            default: return res.getString(R.string.unknown);
        }
    }
    public void setSpeedAccuracy(int speedAccuracy) {
        if (speedAccuracy < 0 || speedAccuracy > 255) {
            gbSpeedAccuracyClass = null;
        } else {
            gbSpeedAccuracyClass = speedAccuracy;
        }

        switch(speedAccuracy) {
            case 1: this.speedAccuracy = SpeedAccuracyEnum.meter_per_second_10; break;
            case 2: this.speedAccuracy = SpeedAccuracyEnum.meter_per_second_3; break;
            case 3: this.speedAccuracy = SpeedAccuracyEnum.meter_per_second_1; break;
            case 4: this.speedAccuracy = SpeedAccuracyEnum.meter_per_second_0_3; break;
            default: this.speedAccuracy = SpeedAccuracyEnum.Unknown; break;
        }
    }

    public String getSpeedAccuracyClassDisplayString(Resources res) {
        if (gbSpeedAccuracyClass != null)
            return gbSpeedAccuracyClass + " (" + mapGbSpeedAccuracyName(gbSpeedAccuracyClass) + ")";
        return getSpeedAccuracyAsString(res);
    }

    public double getLocationTimestamp() { return locationTimestamp; }
    private double getTimeStampMinutes() { return (float) (((int) (locationTimestamp / 10)) / 60); }
    private double getTimeStampSeconds() { return (locationTimestamp/10) % 60; }
    public String getLocationTimestampAsString() {
        if (locationTimestamp == 0xFFFF)
            return "--:--";

        double totalSeconds = locationTimestamp / 10.0;

        int minutes = (int)(totalSeconds / 60);
        int seconds = (int)Math.round(totalSeconds % 60);

        if (seconds == 60) {
            seconds = 0;
            minutes += 1;
        }

        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }
    public void setLocationTimestamp(double locationTimestamp) {
        if (locationTimestamp < 0)
            locationTimestamp = 0;
        if (locationTimestamp != 0xFFFF && locationTimestamp > 36000)
            locationTimestamp = 36000; // Max one hour is allowed. Unit is 0.1s
        this.locationTimestamp = locationTimestamp;
    }

    public double getTimeAccuracy() { return timeAccuracy; }
    public String getTimeAccuracyAsString(Resources res) {
        if (timeAccuracy == 0)
            return res.getString(R.string.unknown);
        else
            return String.format(Locale.US,"<= %1.1f s", timeAccuracy);
    }
    public void setTimeAccuracy(double timeAccuracy) {
        if (timeAccuracy < 0)
            timeAccuracy = 0;
        if (timeAccuracy > 1.5)
            timeAccuracy = 1.5; // 1.5s is the maximum value in the specification
        this.timeAccuracy = timeAccuracy;
    }

    public void setGbTimestampAccuracyClass(Integer gbTimestampAccuracyClass) {
        if (gbTimestampAccuracyClass == null || gbTimestampAccuracyClass < 0 || gbTimestampAccuracyClass > 255) {
            this.gbTimestampAccuracyClass = null;
        } else {
            this.gbTimestampAccuracyClass = gbTimestampAccuracyClass;
        }
    }

    public String getTimestampAccuracyClassDisplayString(Resources res) {
        if (gbTimestampAccuracyClass != null)
            return gbTimestampAccuracyClass + " (" + mapGbTimestampAccuracyName(gbTimestampAccuracyClass) + ")";
        return getTimeAccuracyAsString(res);
    }

    public String getDistanceAsString() { return String.format(Locale.US,"~%.0f m", distance); }
    public float getDistance() { return distance; }
    public void setDistance(float distance) { this.distance = distance; }

    private static String mapGbStatusName(int value) {
        switch (value) {
            case 0:
                return "未报告";
            case 1:
                return "地面";
            case 2:
                return "空中";
            case 3:
                return "紧急状态";
            case 4:
                return "运行识别发送功能失效（非紧急）";
            case 5:
                return "运行识别发送功能失效（紧急）";
            default:
                if (value >= 6 && value <= 15)
                    return "预留_" + value;
                return "未知";
        }
    }

    private static String mapGbHorizontalAccuracyName(int value) {
        switch (value) {
            case 0:
                return "未知";
            case 1:
                return "≤10海里";
            case 2:
                return "≤4海里";
            case 3:
                return "≤2海里";
            case 4:
                return "≤1海里";
            case 5:
                return "≤0.5海里";
            case 6:
                return "≤0.3海里";
            case 7:
                return "≤0.1海里";
            case 8:
                return "≤0.05海里";
            case 9:
                return "≤30米";
            case 10:
                return "≤10米";
            case 11:
                return "≤3米";
            case 12:
                return "≤1米";
            default:
                if (value >= 13 && value <= 15)
                    return "预留_" + value;
                return "未知";
        }
    }

    private static String mapGbVerticalAccuracyName(int value) {
        switch (value) {
            case 0:
                return "未知";
            case 1:
                return "≤150米";
            case 2:
                return "≤45米";
            case 3:
                return "≤25米";
            case 4:
                return "≤10米";
            case 5:
                return "≤3米";
            case 6:
                return "≤1米";
            default:
                if (value >= 7 && value <= 15)
                    return "预留_" + value;
                return "未知";
        }
    }

    private static String mapGbSpeedAccuracyName(int value) {
        switch (value) {
            case 0:
                return "未知";
            case 1:
                return "≤10米/秒";
            case 2:
                return "≤3米/秒";
            case 3:
                return "≤1米/秒";
            case 4:
                return "≤0.3米/秒";
            default:
                if (value >= 5 && value <= 15)
                    return "预留_" + value;
                return "未知";
        }
    }

    private static String mapGbTimestampAccuracyName(int value) {
        switch (value) {
            case 0:
                return "未知";
            case 1:
                return "≤0.5秒";
            case 2:
                return "≤0.4秒";
            case 3:
                return "≤0.3秒";
            case 4:
                return "≤0.2秒";
            case 5:
                return "≤0.1秒";
            case 6:
                return "≤0.05秒";
            case 7:
                return "≤0.02秒";
            case 8:
                return "≤0.01秒";
            default:
                if (value >= 9 && value <= 15)
                    return "预留_" + value;
                return "未知";
        }
    }
}
