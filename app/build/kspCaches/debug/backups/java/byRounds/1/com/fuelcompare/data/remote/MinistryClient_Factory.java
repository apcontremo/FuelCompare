package com.fuelcompare.data.remote;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;
import okhttp3.OkHttpClient;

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
public final class MinistryClient_Factory implements Factory<MinistryClient> {
  private final Provider<Context> contextProvider;

  private final Provider<OkHttpClient> baseClientProvider;

  public MinistryClient_Factory(Provider<Context> contextProvider,
      Provider<OkHttpClient> baseClientProvider) {
    this.contextProvider = contextProvider;
    this.baseClientProvider = baseClientProvider;
  }

  @Override
  public MinistryClient get() {
    return newInstance(contextProvider.get(), baseClientProvider.get());
  }

  public static MinistryClient_Factory create(Provider<Context> contextProvider,
      Provider<OkHttpClient> baseClientProvider) {
    return new MinistryClient_Factory(contextProvider, baseClientProvider);
  }

  public static MinistryClient newInstance(Context context, OkHttpClient baseClient) {
    return new MinistryClient(context, baseClient);
  }
}
