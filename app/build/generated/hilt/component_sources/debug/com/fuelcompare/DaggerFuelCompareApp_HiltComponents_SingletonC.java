package com.fuelcompare;

import android.app.Activity;
import android.app.Service;
import android.view.View;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.fuelcompare.data.local.DiscountDao;
import com.fuelcompare.data.local.FuelDao;
import com.fuelcompare.data.local.FuelDatabase;
import com.fuelcompare.data.local.RefuelDao;
import com.fuelcompare.data.local.StationDao;
import com.fuelcompare.data.local.StationPriceDao;
import com.fuelcompare.data.local.VehicleDao;
import com.fuelcompare.data.remote.ConsumptionReferenceSource;
import com.fuelcompare.data.remote.MinistryClient;
import com.fuelcompare.data.remote.OsrmApi;
import com.fuelcompare.data.repository.FuelRepository;
import com.fuelcompare.data.repository.FuelRepositoryImpl;
import com.fuelcompare.data.repository.StationRepositoryImpl;
import com.fuelcompare.di.AppModule_DiscountDaoFactory;
import com.fuelcompare.di.AppModule_FuelDaoFactory;
import com.fuelcompare.di.AppModule_ProvideDatabaseFactory;
import com.fuelcompare.di.AppModule_ProvideOkHttpFactory;
import com.fuelcompare.di.AppModule_ProvideOsrmApiFactory;
import com.fuelcompare.di.AppModule_ProvideReferenceSourceFactory;
import com.fuelcompare.di.AppModule_RefuelDaoFactory;
import com.fuelcompare.di.AppModule_StationDaoFactory;
import com.fuelcompare.di.AppModule_StationPriceDaoFactory;
import com.fuelcompare.di.AppModule_VehicleDaoFactory;
import com.fuelcompare.ui.screens.DiscountsViewModel;
import com.fuelcompare.ui.screens.DiscountsViewModel_HiltModules;
import com.fuelcompare.ui.screens.HomeViewModel;
import com.fuelcompare.ui.screens.HomeViewModel_HiltModules;
import com.fuelcompare.ui.screens.VehicleDetailViewModel;
import com.fuelcompare.ui.screens.VehicleDetailViewModel_HiltModules;
import com.fuelcompare.ui.screens.VehiclesViewModel;
import com.fuelcompare.ui.screens.VehiclesViewModel_HiltModules;
import dagger.hilt.android.ActivityRetainedLifecycle;
import dagger.hilt.android.ViewModelLifecycle;
import dagger.hilt.android.internal.builders.ActivityComponentBuilder;
import dagger.hilt.android.internal.builders.ActivityRetainedComponentBuilder;
import dagger.hilt.android.internal.builders.FragmentComponentBuilder;
import dagger.hilt.android.internal.builders.ServiceComponentBuilder;
import dagger.hilt.android.internal.builders.ViewComponentBuilder;
import dagger.hilt.android.internal.builders.ViewModelComponentBuilder;
import dagger.hilt.android.internal.builders.ViewWithFragmentComponentBuilder;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories_InternalFactoryFactory_Factory;
import dagger.hilt.android.internal.managers.ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory;
import dagger.hilt.android.internal.managers.SavedStateHandleHolder;
import dagger.hilt.android.internal.modules.ApplicationContextModule;
import dagger.hilt.android.internal.modules.ApplicationContextModule_ProvideContextFactory;
import dagger.internal.DaggerGenerated;
import dagger.internal.DoubleCheck;
import dagger.internal.IdentifierNameString;
import dagger.internal.KeepFieldType;
import dagger.internal.LazyClassKeyMap;
import dagger.internal.MapBuilder;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;
import okhttp3.OkHttpClient;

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
public final class DaggerFuelCompareApp_HiltComponents_SingletonC {
  private DaggerFuelCompareApp_HiltComponents_SingletonC() {
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private ApplicationContextModule applicationContextModule;

    private Builder() {
    }

    public Builder applicationContextModule(ApplicationContextModule applicationContextModule) {
      this.applicationContextModule = Preconditions.checkNotNull(applicationContextModule);
      return this;
    }

    public FuelCompareApp_HiltComponents.SingletonC build() {
      Preconditions.checkBuilderRequirement(applicationContextModule, ApplicationContextModule.class);
      return new SingletonCImpl(applicationContextModule);
    }
  }

  private static final class ActivityRetainedCBuilder implements FuelCompareApp_HiltComponents.ActivityRetainedC.Builder {
    private final SingletonCImpl singletonCImpl;

    private SavedStateHandleHolder savedStateHandleHolder;

    private ActivityRetainedCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ActivityRetainedCBuilder savedStateHandleHolder(
        SavedStateHandleHolder savedStateHandleHolder) {
      this.savedStateHandleHolder = Preconditions.checkNotNull(savedStateHandleHolder);
      return this;
    }

    @Override
    public FuelCompareApp_HiltComponents.ActivityRetainedC build() {
      Preconditions.checkBuilderRequirement(savedStateHandleHolder, SavedStateHandleHolder.class);
      return new ActivityRetainedCImpl(singletonCImpl, savedStateHandleHolder);
    }
  }

  private static final class ActivityCBuilder implements FuelCompareApp_HiltComponents.ActivityC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private Activity activity;

    private ActivityCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ActivityCBuilder activity(Activity activity) {
      this.activity = Preconditions.checkNotNull(activity);
      return this;
    }

    @Override
    public FuelCompareApp_HiltComponents.ActivityC build() {
      Preconditions.checkBuilderRequirement(activity, Activity.class);
      return new ActivityCImpl(singletonCImpl, activityRetainedCImpl, activity);
    }
  }

  private static final class FragmentCBuilder implements FuelCompareApp_HiltComponents.FragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private Fragment fragment;

    private FragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public FragmentCBuilder fragment(Fragment fragment) {
      this.fragment = Preconditions.checkNotNull(fragment);
      return this;
    }

    @Override
    public FuelCompareApp_HiltComponents.FragmentC build() {
      Preconditions.checkBuilderRequirement(fragment, Fragment.class);
      return new FragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragment);
    }
  }

  private static final class ViewWithFragmentCBuilder implements FuelCompareApp_HiltComponents.ViewWithFragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private View view;

    private ViewWithFragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;
    }

    @Override
    public ViewWithFragmentCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public FuelCompareApp_HiltComponents.ViewWithFragmentC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewWithFragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl, view);
    }
  }

  private static final class ViewCBuilder implements FuelCompareApp_HiltComponents.ViewC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private View view;

    private ViewCBuilder(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public ViewCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public FuelCompareApp_HiltComponents.ViewC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, view);
    }
  }

  private static final class ViewModelCBuilder implements FuelCompareApp_HiltComponents.ViewModelC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private SavedStateHandle savedStateHandle;

    private ViewModelLifecycle viewModelLifecycle;

    private ViewModelCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ViewModelCBuilder savedStateHandle(SavedStateHandle handle) {
      this.savedStateHandle = Preconditions.checkNotNull(handle);
      return this;
    }

    @Override
    public ViewModelCBuilder viewModelLifecycle(ViewModelLifecycle viewModelLifecycle) {
      this.viewModelLifecycle = Preconditions.checkNotNull(viewModelLifecycle);
      return this;
    }

    @Override
    public FuelCompareApp_HiltComponents.ViewModelC build() {
      Preconditions.checkBuilderRequirement(savedStateHandle, SavedStateHandle.class);
      Preconditions.checkBuilderRequirement(viewModelLifecycle, ViewModelLifecycle.class);
      return new ViewModelCImpl(singletonCImpl, activityRetainedCImpl, savedStateHandle, viewModelLifecycle);
    }
  }

  private static final class ServiceCBuilder implements FuelCompareApp_HiltComponents.ServiceC.Builder {
    private final SingletonCImpl singletonCImpl;

    private Service service;

    private ServiceCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ServiceCBuilder service(Service service) {
      this.service = Preconditions.checkNotNull(service);
      return this;
    }

    @Override
    public FuelCompareApp_HiltComponents.ServiceC build() {
      Preconditions.checkBuilderRequirement(service, Service.class);
      return new ServiceCImpl(singletonCImpl, service);
    }
  }

  private static final class ViewWithFragmentCImpl extends FuelCompareApp_HiltComponents.ViewWithFragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private final ViewWithFragmentCImpl viewWithFragmentCImpl = this;

    private ViewWithFragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;


    }
  }

  private static final class FragmentCImpl extends FuelCompareApp_HiltComponents.FragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl = this;

    private FragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        Fragment fragmentParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return activityCImpl.getHiltInternalFactoryFactory();
    }

    @Override
    public ViewWithFragmentComponentBuilder viewWithFragmentComponentBuilder() {
      return new ViewWithFragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl);
    }
  }

  private static final class ViewCImpl extends FuelCompareApp_HiltComponents.ViewC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final ViewCImpl viewCImpl = this;

    private ViewCImpl(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }
  }

  private static final class ActivityCImpl extends FuelCompareApp_HiltComponents.ActivityC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl = this;

    private ActivityCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, Activity activityParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;


    }

    @Override
    public void injectMainActivity(MainActivity mainActivity) {
    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return DefaultViewModelFactories_InternalFactoryFactory_Factory.newInstance(getViewModelKeys(), new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl));
    }

    @Override
    public Map<Class<?>, Boolean> getViewModelKeys() {
      return LazyClassKeyMap.<Boolean>of(MapBuilder.<String, Boolean>newMapBuilder(4).put(LazyClassKeyProvider.com_fuelcompare_ui_screens_DiscountsViewModel, DiscountsViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_fuelcompare_ui_screens_HomeViewModel, HomeViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_fuelcompare_ui_screens_VehicleDetailViewModel, VehicleDetailViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_fuelcompare_ui_screens_VehiclesViewModel, VehiclesViewModel_HiltModules.KeyModule.provide()).build());
    }

    @Override
    public ViewModelComponentBuilder getViewModelComponentBuilder() {
      return new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public FragmentComponentBuilder fragmentComponentBuilder() {
      return new FragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }

    @Override
    public ViewComponentBuilder viewComponentBuilder() {
      return new ViewCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }

    @IdentifierNameString
    private static final class LazyClassKeyProvider {
      static String com_fuelcompare_ui_screens_DiscountsViewModel = "com.fuelcompare.ui.screens.DiscountsViewModel";

      static String com_fuelcompare_ui_screens_VehiclesViewModel = "com.fuelcompare.ui.screens.VehiclesViewModel";

      static String com_fuelcompare_ui_screens_HomeViewModel = "com.fuelcompare.ui.screens.HomeViewModel";

      static String com_fuelcompare_ui_screens_VehicleDetailViewModel = "com.fuelcompare.ui.screens.VehicleDetailViewModel";

      @KeepFieldType
      DiscountsViewModel com_fuelcompare_ui_screens_DiscountsViewModel2;

      @KeepFieldType
      VehiclesViewModel com_fuelcompare_ui_screens_VehiclesViewModel2;

      @KeepFieldType
      HomeViewModel com_fuelcompare_ui_screens_HomeViewModel2;

      @KeepFieldType
      VehicleDetailViewModel com_fuelcompare_ui_screens_VehicleDetailViewModel2;
    }
  }

  private static final class ViewModelCImpl extends FuelCompareApp_HiltComponents.ViewModelC {
    private final SavedStateHandle savedStateHandle;

    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ViewModelCImpl viewModelCImpl = this;

    private Provider<DiscountsViewModel> discountsViewModelProvider;

    private Provider<HomeViewModel> homeViewModelProvider;

    private Provider<VehicleDetailViewModel> vehicleDetailViewModelProvider;

    private Provider<VehiclesViewModel> vehiclesViewModelProvider;

    private ViewModelCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, SavedStateHandle savedStateHandleParam,
        ViewModelLifecycle viewModelLifecycleParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.savedStateHandle = savedStateHandleParam;
      initialize(savedStateHandleParam, viewModelLifecycleParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandle savedStateHandleParam,
        final ViewModelLifecycle viewModelLifecycleParam) {
      this.discountsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 0);
      this.homeViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 1);
      this.vehicleDetailViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 2);
      this.vehiclesViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 3);
    }

    @Override
    public Map<Class<?>, javax.inject.Provider<ViewModel>> getHiltViewModelMap() {
      return LazyClassKeyMap.<javax.inject.Provider<ViewModel>>of(MapBuilder.<String, javax.inject.Provider<ViewModel>>newMapBuilder(4).put(LazyClassKeyProvider.com_fuelcompare_ui_screens_DiscountsViewModel, ((Provider) discountsViewModelProvider)).put(LazyClassKeyProvider.com_fuelcompare_ui_screens_HomeViewModel, ((Provider) homeViewModelProvider)).put(LazyClassKeyProvider.com_fuelcompare_ui_screens_VehicleDetailViewModel, ((Provider) vehicleDetailViewModelProvider)).put(LazyClassKeyProvider.com_fuelcompare_ui_screens_VehiclesViewModel, ((Provider) vehiclesViewModelProvider)).build());
    }

    @Override
    public Map<Class<?>, Object> getHiltViewModelAssistedMap() {
      return Collections.<Class<?>, Object>emptyMap();
    }

    @IdentifierNameString
    private static final class LazyClassKeyProvider {
      static String com_fuelcompare_ui_screens_VehicleDetailViewModel = "com.fuelcompare.ui.screens.VehicleDetailViewModel";

      static String com_fuelcompare_ui_screens_DiscountsViewModel = "com.fuelcompare.ui.screens.DiscountsViewModel";

      static String com_fuelcompare_ui_screens_HomeViewModel = "com.fuelcompare.ui.screens.HomeViewModel";

      static String com_fuelcompare_ui_screens_VehiclesViewModel = "com.fuelcompare.ui.screens.VehiclesViewModel";

      @KeepFieldType
      VehicleDetailViewModel com_fuelcompare_ui_screens_VehicleDetailViewModel2;

      @KeepFieldType
      DiscountsViewModel com_fuelcompare_ui_screens_DiscountsViewModel2;

      @KeepFieldType
      HomeViewModel com_fuelcompare_ui_screens_HomeViewModel2;

      @KeepFieldType
      VehiclesViewModel com_fuelcompare_ui_screens_VehiclesViewModel2;
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final ViewModelCImpl viewModelCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          ViewModelCImpl viewModelCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.viewModelCImpl = viewModelCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // com.fuelcompare.ui.screens.DiscountsViewModel 
          return (T) new DiscountsViewModel(singletonCImpl.bindFuelRepositoryProvider.get());

          case 1: // com.fuelcompare.ui.screens.HomeViewModel 
          return (T) new HomeViewModel(singletonCImpl.bindFuelRepositoryProvider.get(), singletonCImpl.stationRepositoryImplProvider.get());

          case 2: // com.fuelcompare.ui.screens.VehicleDetailViewModel 
          return (T) new VehicleDetailViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.bindFuelRepositoryProvider.get(), singletonCImpl.provideReferenceSourceProvider.get());

          case 3: // com.fuelcompare.ui.screens.VehiclesViewModel 
          return (T) new VehiclesViewModel(singletonCImpl.bindFuelRepositoryProvider.get(), singletonCImpl.provideReferenceSourceProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ActivityRetainedCImpl extends FuelCompareApp_HiltComponents.ActivityRetainedC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl = this;

    private Provider<ActivityRetainedLifecycle> provideActivityRetainedLifecycleProvider;

    private ActivityRetainedCImpl(SingletonCImpl singletonCImpl,
        SavedStateHandleHolder savedStateHandleHolderParam) {
      this.singletonCImpl = singletonCImpl;

      initialize(savedStateHandleHolderParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandleHolder savedStateHandleHolderParam) {
      this.provideActivityRetainedLifecycleProvider = DoubleCheck.provider(new SwitchingProvider<ActivityRetainedLifecycle>(singletonCImpl, activityRetainedCImpl, 0));
    }

    @Override
    public ActivityComponentBuilder activityComponentBuilder() {
      return new ActivityCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public ActivityRetainedLifecycle getActivityRetainedLifecycle() {
      return provideActivityRetainedLifecycleProvider.get();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // dagger.hilt.android.ActivityRetainedLifecycle 
          return (T) ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory.provideActivityRetainedLifecycle();

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ServiceCImpl extends FuelCompareApp_HiltComponents.ServiceC {
    private final SingletonCImpl singletonCImpl;

    private final ServiceCImpl serviceCImpl = this;

    private ServiceCImpl(SingletonCImpl singletonCImpl, Service serviceParam) {
      this.singletonCImpl = singletonCImpl;


    }
  }

  private static final class SingletonCImpl extends FuelCompareApp_HiltComponents.SingletonC {
    private final ApplicationContextModule applicationContextModule;

    private final SingletonCImpl singletonCImpl = this;

    private Provider<FuelDatabase> provideDatabaseProvider;

    private Provider<FuelRepositoryImpl> fuelRepositoryImplProvider;

    private Provider<FuelRepository> bindFuelRepositoryProvider;

    private Provider<OkHttpClient> provideOkHttpProvider;

    private Provider<MinistryClient> ministryClientProvider;

    private Provider<OsrmApi> provideOsrmApiProvider;

    private Provider<StationRepositoryImpl> stationRepositoryImplProvider;

    private Provider<ConsumptionReferenceSource> provideReferenceSourceProvider;

    private SingletonCImpl(ApplicationContextModule applicationContextModuleParam) {
      this.applicationContextModule = applicationContextModuleParam;
      initialize(applicationContextModuleParam);

    }

    private VehicleDao vehicleDao() {
      return AppModule_VehicleDaoFactory.vehicleDao(provideDatabaseProvider.get());
    }

    private FuelDao fuelDao() {
      return AppModule_FuelDaoFactory.fuelDao(provideDatabaseProvider.get());
    }

    private RefuelDao refuelDao() {
      return AppModule_RefuelDaoFactory.refuelDao(provideDatabaseProvider.get());
    }

    private DiscountDao discountDao() {
      return AppModule_DiscountDaoFactory.discountDao(provideDatabaseProvider.get());
    }

    private StationDao stationDao() {
      return AppModule_StationDaoFactory.stationDao(provideDatabaseProvider.get());
    }

    private StationPriceDao stationPriceDao() {
      return AppModule_StationPriceDaoFactory.stationPriceDao(provideDatabaseProvider.get());
    }

    @SuppressWarnings("unchecked")
    private void initialize(final ApplicationContextModule applicationContextModuleParam) {
      this.provideDatabaseProvider = DoubleCheck.provider(new SwitchingProvider<FuelDatabase>(singletonCImpl, 1));
      this.fuelRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 0);
      this.bindFuelRepositoryProvider = DoubleCheck.provider((Provider) fuelRepositoryImplProvider);
      this.provideOkHttpProvider = DoubleCheck.provider(new SwitchingProvider<OkHttpClient>(singletonCImpl, 4));
      this.ministryClientProvider = DoubleCheck.provider(new SwitchingProvider<MinistryClient>(singletonCImpl, 3));
      this.provideOsrmApiProvider = DoubleCheck.provider(new SwitchingProvider<OsrmApi>(singletonCImpl, 5));
      this.stationRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<StationRepositoryImpl>(singletonCImpl, 2));
      this.provideReferenceSourceProvider = DoubleCheck.provider(new SwitchingProvider<ConsumptionReferenceSource>(singletonCImpl, 6));
    }

    @Override
    public void injectFuelCompareApp(FuelCompareApp fuelCompareApp) {
    }

    @Override
    public Set<Boolean> getDisableFragmentGetContextFix() {
      return Collections.<Boolean>emptySet();
    }

    @Override
    public ActivityRetainedComponentBuilder retainedComponentBuilder() {
      return new ActivityRetainedCBuilder(singletonCImpl);
    }

    @Override
    public ServiceComponentBuilder serviceComponentBuilder() {
      return new ServiceCBuilder(singletonCImpl);
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // com.fuelcompare.data.repository.FuelRepositoryImpl 
          return (T) new FuelRepositoryImpl(singletonCImpl.vehicleDao(), singletonCImpl.fuelDao(), singletonCImpl.refuelDao(), singletonCImpl.discountDao());

          case 1: // com.fuelcompare.data.local.FuelDatabase 
          return (T) AppModule_ProvideDatabaseFactory.provideDatabase(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 2: // com.fuelcompare.data.repository.StationRepositoryImpl 
          return (T) new StationRepositoryImpl(singletonCImpl.ministryClientProvider.get(), singletonCImpl.provideOsrmApiProvider.get(), singletonCImpl.stationDao(), singletonCImpl.stationPriceDao());

          case 3: // com.fuelcompare.data.remote.MinistryClient 
          return (T) new MinistryClient(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule), singletonCImpl.provideOkHttpProvider.get());

          case 4: // okhttp3.OkHttpClient 
          return (T) AppModule_ProvideOkHttpFactory.provideOkHttp();

          case 5: // com.fuelcompare.data.remote.OsrmApi 
          return (T) AppModule_ProvideOsrmApiFactory.provideOsrmApi(singletonCImpl.provideOkHttpProvider.get());

          case 6: // com.fuelcompare.data.remote.ConsumptionReferenceSource 
          return (T) AppModule_ProvideReferenceSourceFactory.provideReferenceSource(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          default: throw new AssertionError(id);
        }
      }
    }
  }
}
