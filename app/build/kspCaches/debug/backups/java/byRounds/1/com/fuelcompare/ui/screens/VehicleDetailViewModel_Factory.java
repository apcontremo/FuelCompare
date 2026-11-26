package com.fuelcompare.ui.screens;

import androidx.lifecycle.SavedStateHandle;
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
public final class VehicleDetailViewModel_Factory implements Factory<VehicleDetailViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<FuelRepository> repositoryProvider;

  private final Provider<ConsumptionReferenceSource> referenceSourceProvider;

  public VehicleDetailViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<FuelRepository> repositoryProvider,
      Provider<ConsumptionReferenceSource> referenceSourceProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.repositoryProvider = repositoryProvider;
    this.referenceSourceProvider = referenceSourceProvider;
  }

  @Override
  public VehicleDetailViewModel get() {
    return newInstance(savedStateHandleProvider.get(), repositoryProvider.get(), referenceSourceProvider.get());
  }

  public static VehicleDetailViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<FuelRepository> repositoryProvider,
      Provider<ConsumptionReferenceSource> referenceSourceProvider) {
    return new VehicleDetailViewModel_Factory(savedStateHandleProvider, repositoryProvider, referenceSourceProvider);
  }

  public static VehicleDetailViewModel newInstance(SavedStateHandle savedStateHandle,
      FuelRepository repository, ConsumptionReferenceSource referenceSource) {
    return new VehicleDetailViewModel(savedStateHandle, repository, referenceSource);
  }
}
