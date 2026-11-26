package com.fuelcompare.di;

import com.fuelcompare.data.local.FuelDatabase;
import com.fuelcompare.data.local.StationDao;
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
public final class AppModule_StationDaoFactory implements Factory<StationDao> {
  private final Provider<FuelDatabase> dbProvider;

  public AppModule_StationDaoFactory(Provider<FuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public StationDao get() {
    return stationDao(dbProvider.get());
  }

  public static AppModule_StationDaoFactory create(Provider<FuelDatabase> dbProvider) {
    return new AppModule_StationDaoFactory(dbProvider);
  }

  public static StationDao stationDao(FuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.stationDao(db));
  }
}
