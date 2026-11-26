package com.fuelcompare.di;

import android.content.Context;
import com.fuelcompare.data.remote.ConsumptionReferenceSource;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class AppModule_ProvideReferenceSourceFactory implements Factory<ConsumptionReferenceSource> {
  private final Provider<Context> contextProvider;

  public AppModule_ProvideReferenceSourceFactory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public ConsumptionReferenceSource get() {
    return provideReferenceSource(contextProvider.get());
  }

  public static AppModule_ProvideReferenceSourceFactory create(Provider<Context> contextProvider) {
    return new AppModule_ProvideReferenceSourceFactory(contextProvider);
  }

  public static ConsumptionReferenceSource provideReferenceSource(Context context) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideReferenceSource(context));
  }
}
