package com.fuelcompare.data.remote;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class LocalSpanishCatalogSource_Factory implements Factory<LocalSpanishCatalogSource> {
  private final Provider<Context> contextProvider;

  public LocalSpanishCatalogSource_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public LocalSpanishCatalogSource get() {
    return newInstance(contextProvider.get());
  }

  public static LocalSpanishCatalogSource_Factory create(Provider<Context> contextProvider) {
    return new LocalSpanishCatalogSource_Factory(contextProvider);
  }

  public static LocalSpanishCatalogSource newInstance(Context context) {
    return new LocalSpanishCatalogSource(context);
  }
}
