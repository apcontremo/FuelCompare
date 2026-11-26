package com.fuelcompare.data.repository;

import com.fuelcompare.data.local.StationDao;
import com.fuelcompare.data.local.StationPriceDao;
import com.fuelcompare.data.remote.MinistryClient;
import com.fuelcompare.data.remote.OsrmApi;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class StationRepositoryImpl_Factory implements Factory<StationRepositoryImpl> {
  private final Provider<MinistryClient> ministryClientProvider;

  private final Provider<OsrmApi> osrmApiProvider;

  private final Provider<StationDao> stationDaoProvider;

  private final Provider<StationPriceDao> stationPriceDaoProvider;

  public StationRepositoryImpl_Factory(Provider<MinistryClient> ministryClientProvider,
      Provider<OsrmApi> osrmApiProvider, Provider<StationDao> stationDaoProvider,
      Provider<StationPriceDao> stationPriceDaoProvider) {
    this.ministryClientProvider = ministryClientProvider;
    this.osrmApiProvider = osrmApiProvider;
    this.stationDaoProvider = stationDaoProvider;
    this.stationPriceDaoProvider = stationPriceDaoProvider;
  }

  @Override
  public StationRepositoryImpl get() {
    return newInstance(ministryClientProvider.get(), osrmApiProvider.get(), stationDaoProvider.get(), stationPriceDaoProvider.get());
  }

  public static StationRepositoryImpl_Factory create(
      Provider<MinistryClient> ministryClientProvider, Provider<OsrmApi> osrmApiProvider,
      Provider<StationDao> stationDaoProvider, Provider<StationPriceDao> stationPriceDaoProvider) {
    return new StationRepositoryImpl_Factory(ministryClientProvider, osrmApiProvider, stationDaoProvider, stationPriceDaoProvider);
  }

  public static StationRepositoryImpl newInstance(MinistryClient ministryClient, OsrmApi osrmApi,
      StationDao stationDao, StationPriceDao stationPriceDao) {
    return new StationRepositoryImpl(ministryClient, osrmApi, stationDao, stationPriceDao);
  }
}
