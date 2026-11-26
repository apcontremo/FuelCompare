package com.fuelcompare.di;

import com.fuelcompare.data.remote.MinistryApi;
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
public final class AppModule_ProvideMinistryApiFactory implements Factory<MinistryApi> {
  private final Provider<OkHttpClient> clientProvider;

  public AppModule_ProvideMinistryApiFactory(Provider<OkHttpClient> clientProvider) {
    this.clientProvider = clientProvider;
  }

  @Override
  public MinistryApi get() {
    return provideMinistryApi(clientProvider.get());
  }

  public static AppModule_ProvideMinistryApiFactory create(Provider<OkHttpClient> clientProvider) {
    return new AppModule_ProvideMinistryApiFactory(clientProvider);
  }

  public static MinistryApi provideMinistryApi(OkHttpClient client) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideMinistryApi(client));
  }
}
