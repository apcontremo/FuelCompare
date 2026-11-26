package com.fuelcompare.ui.screens;

import com.fuelcompare.data.remote.ConsumptionReferenceSource;
import com.fuelcompare.data.repository.FuelRepository;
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
public final class VehiclesViewModel_Factory implements Factory<VehiclesViewModel> {
  private final Provider<FuelRepository> repositoryProvider;

  private final Provider<ConsumptionReferenceSource> referenceSourceProvider;

  public VehiclesViewModel_Factory(Provider<FuelRepository> repositoryProvider,
      Provider<ConsumptionReferenceSource> referenceSourceProvider) {
    this.repositoryProvider = repositoryProvider;
    this.referenceSourceProvider = referenceSourceProvider;
  }

  @Override
  public VehiclesViewModel get() {
    return newInstance(repositoryProvider.get(), referenceSourceProvider.get());
  }

  public static VehiclesViewModel_Factory create(Provider<FuelRepository> repositoryProvider,
      Provider<ConsumptionReferenceSource> referenceSourceProvider) {
    return new VehiclesViewModel_Factory(repositoryProvider, referenceSourceProvider);
  }

  public static VehiclesViewModel newInstance(FuelRepository repository,
      ConsumptionReferenceSource referenceSource) {
    return new VehiclesViewModel(repository, referenceSource);
  }
}
