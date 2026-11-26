package com.fuelcompare.di;

import com.fuelcompare.data.local.FuelDatabase;
import com.fuelcompare.data.local.RefuelDao;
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
public final class AppModule_RefuelDaoFactory implements Factory<RefuelDao> {
  private final Provider<FuelDatabase> dbProvider;

  public AppModule_RefuelDaoFactory(Provider<FuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public RefuelDao get() {
    return refuelDao(dbProvider.get());
  }

  public static AppModule_RefuelDaoFactory create(Provider<FuelDatabase> dbProvider) {
    return new AppModule_RefuelDaoFactory(dbProvider);
  }

  public static RefuelDao refuelDao(FuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.refuelDao(db));
  }
}
