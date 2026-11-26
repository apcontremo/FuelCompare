package com.fuelcompare.di;

import com.fuelcompare.data.local.AppSettingsDao;
import com.fuelcompare.data.local.FuelDatabase;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class AppModule_AppSettingsDaoFactory implements Factory<AppSettingsDao> {
  private final Provider<FuelDatabase> dbProvider;

  public AppModule_AppSettingsDaoFactory(Provider<FuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public AppSettingsDao get() {
    return appSettingsDao(dbProvider.get());
  }

  public static AppModule_AppSettingsDaoFactory create(Provider<FuelDatabase> dbProvider) {
    return new AppModule_AppSettingsDaoFactory(dbProvider);
  }

  public static AppSettingsDao appSettingsDao(FuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.appSettingsDao(db));
  }
}
