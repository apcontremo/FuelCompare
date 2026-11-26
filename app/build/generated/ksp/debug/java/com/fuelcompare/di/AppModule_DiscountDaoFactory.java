package com.fuelcompare.di;

import com.fuelcompare.data.local.DiscountDao;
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
public final class AppModule_DiscountDaoFactory implements Factory<DiscountDao> {
  private final Provider<FuelDatabase> dbProvider;

  public AppModule_DiscountDaoFactory(Provider<FuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public DiscountDao get() {
    return discountDao(dbProvider.get());
  }

  public static AppModule_DiscountDaoFactory create(Provider<FuelDatabase> dbProvider) {
    return new AppModule_DiscountDaoFactory(dbProvider);
  }

  public static DiscountDao discountDao(FuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.discountDao(db));
  }
}
