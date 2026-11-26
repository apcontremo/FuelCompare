package com.fuelcompare.data.remote;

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
public final class CompositeConsumptionReferenceSource_Factory implements Factory<CompositeConsumptionReferenceSource> {
  private final Provider<EpaConsumptionReferenceSource> epaProvider;

  private final Provider<EmbeddedConsumptionReferenceSource> embeddedProvider;

  public CompositeConsumptionReferenceSource_Factory(
      Provider<EpaConsumptionReferenceSource> epaProvider,
      Provider<EmbeddedConsumptionReferenceSource> embeddedProvider) {
    this.epaProvider = epaProvider;
    this.embeddedProvider = embeddedProvider;
  }

  @Override
  public CompositeConsumptionReferenceSource get() {
    return newInstance(epaProvider.get(), embeddedProvider.get());
  }

  public static CompositeConsumptionReferenceSource_Factory create(
      Provider<EpaConsumptionReferenceSource> epaProvider,
      Provider<EmbeddedConsumptionReferenceSource> embeddedProvider) {
    return new CompositeConsumptionReferenceSource_Factory(epaProvider, embeddedProvider);
  }

  public static CompositeConsumptionReferenceSource newInstance(EpaConsumptionReferenceSource epa,
      EmbeddedConsumptionReferenceSource embedded) {
    return new CompositeConsumptionReferenceSource(epa, embedded);
  }
}
