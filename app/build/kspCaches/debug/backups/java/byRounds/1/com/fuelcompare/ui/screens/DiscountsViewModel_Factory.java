package com.fuelcompare.ui.screens;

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
public final class DiscountsViewModel_Factory implements Factory<DiscountsViewModel> {
  private final Provider<FuelRepository> repositoryProvider;

  public DiscountsViewModel_Factory(Provider<FuelRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public DiscountsViewModel get() {
    return newInstance(repositoryProvider.get());
  }

  public static DiscountsViewModel_Factory create(Provider<FuelRepository> repositoryProvider) {
    return new DiscountsViewModel_Factory(repositoryProvider);
  }

  public static DiscountsViewModel newInstance(FuelRepository repository) {
    return new DiscountsViewModel(repository);
  }
}
