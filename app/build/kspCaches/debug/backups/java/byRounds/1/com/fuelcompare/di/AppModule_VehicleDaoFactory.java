package com.fuelcompare.di;

import com.fuelcompare.data.local.FuelDatabase;
import com.fuelcompare.data.local.VehicleDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast"
})
public final class AppModule_VehicleDaoFactory implements Factory<VehicleDao> {
  private final Provider<FuelDatabase> dbProvider;

  public AppModule_VehicleDaoFactory(Provider<FuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public VehicleDao get() {
    return vehicleDao(dbProvider.get());
  }

  public static AppModule_VehicleDaoFactory create(Provider<FuelDatabase> dbProvider) {
    return new AppModule_VehicleDaoFactory(dbProvider);
  }

  public static VehicleDao vehicleDao(FuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.vehicleDao(db));
  }
}
