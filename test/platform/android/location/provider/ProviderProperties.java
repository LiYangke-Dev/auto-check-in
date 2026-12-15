package android.location.provider;
public class ProviderProperties {
 public static final int POWER_USAGE_HIGH=3,POWER_USAGE_LOW=1,ACCURACY_FINE=1,ACCURACY_COARSE=2;
 public static class Builder {
  public ProviderProperties build(){return new ProviderProperties();}
  public Builder setHasNetworkRequirement(Object v){return this;}
  public Builder setHasSatelliteRequirement(Object v){return this;}
  public Builder setHasCellRequirement(Object v){return this;}
  public Builder setHasMonetaryCost(Object v){return this;}
  public Builder setHasAltitudeSupport(Object v){return this;}
  public Builder setHasSpeedSupport(Object v){return this;}
  public Builder setHasBearingSupport(Object v){return this;}
  public Builder setPowerUsage(Object v){return this;}
  public Builder setAccuracy(Object v){return this;}
 }
}
