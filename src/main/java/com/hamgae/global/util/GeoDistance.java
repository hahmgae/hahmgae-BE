package com.hamgae.global.util;

// 위·경도 두 지점 사이의 거리(m) 계산 (하버사인 공식)
public final class GeoDistance {

    private static final double EARTH_RADIUS_M = 6371000.0;

    private GeoDistance() {}

    public static double meters(
            double fromLatitude,
            double fromLongitude,
            double toLatitude,
            double toLongitude
    ) {
        double lat1 = Math.toRadians(fromLatitude);
        double lat2 = Math.toRadians(toLatitude);
        double deltaLat = lat2 - lat1;
        double deltaLon = Math.toRadians(toLongitude - fromLongitude);

        double a =
                Math.pow(Math.sin(deltaLat / 2), 2)
                        + Math.cos(lat1)
                        * Math.cos(lat2)
                        * Math.pow(Math.sin(deltaLon / 2), 2);

        a = Math.max(0.0, Math.min(1.0, a));

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_M * c;
    }
}
