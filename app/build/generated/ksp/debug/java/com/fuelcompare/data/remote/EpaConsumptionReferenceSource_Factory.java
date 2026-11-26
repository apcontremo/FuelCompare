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
public final class EpaConsumptionReferenceSource_Factory implements Factory<EpaConsumptionReferenceSource> {
  private final Provider<EmbeddedConsumptionReferenceSource> embeddedProvider;

  public EpaConsumptionReferenceSource_Factory(
      Provider<EmbeddedConsumptionReferenceSource> embeddedProvider) {
    this.embeddedProvider = embeddedProvider;
  }

  @Override
  public EpaConsumptionReferenceSource get() {
    return newInstance(embeddedProvider.get());
  }

  public static EpaConsumptionReferenceSource_Factory create(
      Provider<EmbeddedConsumptionReferenceSource> embeddedProvider) {
    return new EpaConsumptionReferenceSource_Factory(embeddedProvider);
  }

  public static EpaConsumptionReferenceSource newInstance(
      EmbeddedConsumptionReferenceSource embedded) {
    return new EpaConsumptionReferenceSource(embedded);
  }
}
