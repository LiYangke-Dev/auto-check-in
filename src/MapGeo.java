package com.autocheck.app;

// Pure-Java WGS-84 <-> GCJ-02 conversion for the built-in map picker.
//
// AMap (高德) raster tiles are in GCJ-02, while AutoCheckIn stores, displays and injects WGS-84
// coordinates. MapPicker converts only at the WebView boundary: the Leaflet page always works
// in GCJ-02, and every coordinate kept in Java (UI, prefs, MockLocation) stays WGS-84.
//
// This class deliberately has no Android imports so it can be tested on a plain JVM.
final class MapGeo {
 // Krasovsky 1940 ellipsoid parameters used by the GCJ-02 offset formula.
 private static final double A = 6378245.0;
 private static final double EE = 0.00669342162296594323;
 // Iterative inverse: usually converges to < 1e-12 degrees well before the limit.
 private static final int INVERSE_ITERATIONS = 30;
 private static final double INVERSE_EPSILON = 1e-12;

 private MapGeo() {}

 // WGS-84 -> GCJ-02. Points outside China (and non-finite input) are returned unchanged.
 static double[] wgsToGcj(double lat, double lng) {
  if (!finite(lat, lng) || outOfChina(lat, lng)) return new double[]{lat, lng};
  double dLat = transformLat(lng - 105.0, lat - 35.0);
  double dLng = transformLng(lng - 105.0, lat - 35.0);
  double radLat = lat / 180.0 * Math.PI;
  double magic = Math.sin(radLat);
  magic = 1.0 - EE * magic * magic;
  double sqrtMagic = Math.sqrt(magic);
  dLat = (dLat * 180.0) / ((A * (1.0 - EE)) / (magic * sqrtMagic) * Math.PI);
  dLng = (dLng * 180.0) / (A / sqrtMagic * Math.cos(radLat) * Math.PI);
  return new double[]{lat + dLat, lng + dLng};
 }

 // GCJ-02 -> WGS-84. Uses fixed-point iteration on the forward transform instead of a single
 // approximate subtraction, so round trips are accurate to well below 1e-7 degrees.
 // Points outside China (and non-finite input) are returned unchanged.
 static double[] gcjToWgs(double lat, double lng) {
  if (!finite(lat, lng) || outOfChina(lat, lng)) return new double[]{lat, lng};
  double wLat = lat;
  double wLng = lng;
  for (int i = 0; i < INVERSE_ITERATIONS; i++) {
   double[] gcj = wgsToGcj(wLat, wLng);
   double dLat = gcj[0] - lat;
   double dLng = gcj[1] - lng;
   if (Math.abs(dLat) < INVERSE_EPSILON && Math.abs(dLng) < INVERSE_EPSILON) break;
   wLat -= dLat;
   wLng -= dLng;
  }
  return new double[]{wLat, wLng};
 }

 private static boolean finite(double lat, double lng) {
  return !Double.isNaN(lat) && !Double.isNaN(lng) && !Double.isInfinite(lat) && !Double.isInfinite(lng);
 }

 // Standard GCJ-02 rough bounding box for China. Coordinates outside it are not shifted.
 private static boolean outOfChina(double lat, double lng) {
  return lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271;
 }

 private static double transformLat(double x, double y) {
  double ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x));
  ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0;
  ret += (20.0 * Math.sin(y * Math.PI) + 40.0 * Math.sin(y / 3.0 * Math.PI)) * 2.0 / 3.0;
  ret += (160.0 * Math.sin(y / 12.0 * Math.PI) + 320.0 * Math.sin(y * Math.PI / 30.0)) * 2.0 / 3.0;
  return ret;
 }

 private static double transformLng(double x, double y) {
  double ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x));
  ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0;
  ret += (20.0 * Math.sin(x * Math.PI) + 40.0 * Math.sin(x / 3.0 * Math.PI)) * 2.0 / 3.0;
  ret += (150.0 * Math.sin(x / 12.0 * Math.PI) + 300.0 * Math.sin(x / 30.0 * Math.PI)) * 2.0 / 3.0;
  return ret;
 }
}
