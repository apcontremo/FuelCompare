package com.fuelcompare.di;

import com.fuelcompare.data.remote.OsrmApi;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;
import okhttp3.OkHttpClient;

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
public final class AppModule_ProvideOsrmApiFactory implements Factory<OsrmApi> {
  private final Provider<OkHttpClient> clientProvider;

  public AppModule_ProvideOsrmApiFactory(Provider<OkHttpClient> clientProvider) {
    this.clientProvider = clientProvider;
  }

  @Override
  public OsrmApi get() {
    return provideOsrmApi(clientProvider.get());
  }

  public static AppModule_ProvideOsrmApiFactory create(Provider<OkHttpClient> clientProvider) {
    return new AppModule_ProvideOsrmApiFactory(clientProvider);
  }

  public static OsrmApi provideOsrmApi(OkHttpClient client) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideOsrmApi(client));
  }
}
