package com.fuelcompare.data.repository;

import com.fuelcompare.data.local.DiscountDao;
import com.fuelcompare.data.local.FuelDao;
import com.fuelcompare.data.local.RefuelDao;
import com.fuelcompare.data.local.VehicleDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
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
public final class FuelRepositoryImpl_Factory implements Factory<FuelRepositoryImpl> {
  private final Provider<VehicleDao> vehicleDaoProvider;

  private final Provider<FuelDao> fuelDaoProvider;

  private final Provider<RefuelDao> refuelDaoProvider;

  private final Provider<DiscountDao> discountDaoProvider;

  public FuelRepositoryImpl_Factory(Provider<VehicleDao> vehicleDaoProvider,
      Provider<FuelDao> fuelDaoProvider, Provider<RefuelDao> refuelDaoProvider,
      Provider<DiscountDao> discountDaoProvider) {
    this.vehicleDaoProvider = vehicleDaoProvider;
    this.fuelDaoProvider = fuelDaoProvider;
    this.refuelDaoProvider = refuelDaoProvider;
    this.discountDaoProvider = discountDaoProvider;
  }

  @Override
  public FuelRepositoryImpl get() {
    return newInstance(vehicleDaoProvider.get(), fuelDaoProvider.get(), refuelDaoProvider.get(), discountDaoProvider.get());
  }

  public static FuelRepositoryImpl_Factory create(Provider<VehicleDao> vehicleDaoProvider,
      Provider<FuelDao> fuelDaoProvider, Provider<RefuelDao> refuelDaoProvider,
      Provider<DiscountDao> discountDaoProvider) {
    return new FuelRepositoryImpl_Factory(vehicleDaoProvider, fuelDaoProvider, refuelDaoProvider, discountDaoProvider);
  }

  public static FuelRepositoryImpl newInstance(VehicleDao vehicleDao, FuelDao fuelDao,
      RefuelDao refuelDao, DiscountDao discountDao) {
    return new FuelRepositoryImpl(vehicleDao, fuelDao, refuelDao, discountDao);
  }
}
