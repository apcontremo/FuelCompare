package com.fuelcompare.di;

import com.fuelcompare.data.remote.OverpassApi;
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
public final class AppModule_ProvideOverpassApiFactory implements Factory<OverpassApi> {
  private final Provider<OkHttpClient> clientProvider;

  public AppModule_ProvideOverpassApiFactory(Provider<OkHttpClient> clientProvider) {
    this.clientProvider = clientProvider;
  }

  @Override
  public OverpassApi get() {
    return provideOverpassApi(clientProvider.get());
  }

  public static AppModule_ProvideOverpassApiFactory create(Provider<OkHttpClient> clientProvider) {
    return new AppModule_ProvideOverpassApiFactory(clientProvider);
  }

  public static OverpassApi provideOverpassApi(OkHttpClient client) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideOverpassApi(client));
  }
}
