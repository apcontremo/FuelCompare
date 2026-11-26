package com.fuelcompare.ui.screens;

import com.fuelcompare.data.repository.FuelRepository;
import com.fuelcompare.data.repository.StationRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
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
public final class HomeViewModel_Factory implements Factory<HomeViewModel> {
  private final Provider<FuelRepository> fuelRepositoryProvider;

  private final Provider<StationRepository> stationRepositoryProvider;

  public HomeViewModel_Factory(Provider<FuelRepository> fuelRepositoryProvider,
      Provider<StationRepository> stationRepositoryProvider) {
    this.fuelRepositoryProvider = fuelRepositoryProvider;
    this.stationRepositoryProvider = stationRepositoryProvider;
  }

  @Override
  public HomeViewModel get() {
    return newInstance(fuelRepositoryProvider.get(), stationRepositoryProvider.get());
  }

  public static HomeViewModel_Factory create(Provider<FuelRepository> fuelRepositoryProvider,
      Provider<StationRepository> stationRepositoryProvider) {
    return new HomeViewModel_Factory(fuelRepositoryProvider, stationRepositoryProvider);
  }

  public static HomeViewModel newInstance(FuelRepository fuelRepository,
      StationRepository stationRepository) {
    return new HomeViewModel(fuelRepository, stationRepository);
  }
}
