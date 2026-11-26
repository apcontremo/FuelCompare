package com.fuelcompare.di;

import com.fuelcompare.data.local.FuelDatabase;
import com.fuelcompare.data.local.StationPriceDao;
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
public final class AppModule_StationPriceDaoFactory implements Factory<StationPriceDao> {
  private final Provider<FuelDatabase> dbProvider;

  public AppModule_StationPriceDaoFactory(Provider<FuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public StationPriceDao get() {
    return stationPriceDao(dbProvider.get());
  }

  public static AppModule_StationPriceDaoFactory create(Provider<FuelDatabase> dbProvider) {
    return new AppModule_StationPriceDaoFactory(dbProvider);
  }

  public static StationPriceDao stationPriceDao(FuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.stationPriceDao(db));
  }
}
