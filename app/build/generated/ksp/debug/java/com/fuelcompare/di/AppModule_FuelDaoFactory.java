package com.fuelcompare.di;

import com.fuelcompare.data.local.FuelDao;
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
public final class AppModule_FuelDaoFactory implements Factory<FuelDao> {
  private final Provider<FuelDatabase> dbProvider;

  public AppModule_FuelDaoFactory(Provider<FuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public FuelDao get() {
    return fuelDao(dbProvider.get());
  }

  public static AppModule_FuelDaoFactory create(Provider<FuelDatabase> dbProvider) {
    return new AppModule_FuelDaoFactory(dbProvider);
  }

  public static FuelDao fuelDao(FuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.fuelDao(db));
  }
}
