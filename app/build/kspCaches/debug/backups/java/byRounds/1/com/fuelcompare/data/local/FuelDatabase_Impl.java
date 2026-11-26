package com.fuelcompare.data.local;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class FuelDatabase_Impl extends FuelDatabase {
  private volatile VehicleDao _vehicleDao;

  private volatile FuelDao _fuelDao;

  private volatile RefuelDao _refuelDao;

  private volatile StationDao _stationDao;

  private volatile StationPriceDao _stationPriceDao;

  private volatile DiscountDao _discountDao;

  private volatile AppSettingsDao _appSettingsDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(1) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `vehicles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `brand` TEXT NOT NULL, `model` TEXT NOT NULL, `year` INTEGER, `engine` TEXT, `notes` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `fuels` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `vehicleId` INTEGER NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `referenceConsumption` REAL, `manualConsumption` REAL, `calculatedConsumption` REAL, `activeSource` TEXT NOT NULL, `tankCapacityLiters` REAL, `referenceMin` REAL, `referenceMax` REAL, `referenceUsers` INTEGER, FOREIGN KEY(`vehicleId`) REFERENCES `vehicles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fuels_vehicleId` ON `fuels` (`vehicleId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `refuels` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fuelId` INTEGER NOT NULL, `date` INTEGER NOT NULL, `liters` REAL NOT NULL, `amountEuros` REAL, `kilometers` REAL NOT NULL, `notes` TEXT, FOREIGN KEY(`fuelId`) REFERENCES `fuels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_refuels_fuelId` ON `refuels` (`fuelId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `stations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `osmId` INTEGER, `name` TEXT NOT NULL, `brand` TEXT, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `ministryId` TEXT, `verified` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `address` TEXT, `town` TEXT, `province` TEXT, `lastSyncedAt` INTEGER)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_stations_ministryId` ON `stations` (`ministryId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stations_brand` ON `stations` (`brand`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `station_prices` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `stationId` INTEGER NOT NULL, `fuelType` TEXT NOT NULL, `pricePerLiter` REAL NOT NULL, `isManual` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`stationId`) REFERENCES `stations`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_station_prices_stationId_fuelType` ON `station_prices` (`stationId`, `fuelType`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `discounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `scope` TEXT NOT NULL, `brand` TEXT, `stationId` INTEGER, `label` TEXT, `linearPerLiter` REAL NOT NULL, `percent` REAL NOT NULL, `active` INTEGER NOT NULL, FOREIGN KEY(`stationId`) REFERENCES `stations`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_discounts_brand` ON `discounts` (`brand`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_discounts_stationId` ON `discounts` (`stationId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `app_settings` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '7a678a2f8739a5a6da8515b9e0975669')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `vehicles`");
        db.execSQL("DROP TABLE IF EXISTS `fuels`");
        db.execSQL("DROP TABLE IF EXISTS `refuels`");
        db.execSQL("DROP TABLE IF EXISTS `stations`");
        db.execSQL("DROP TABLE IF EXISTS `station_prices`");
        db.execSQL("DROP TABLE IF EXISTS `discounts`");
        db.execSQL("DROP TABLE IF EXISTS `app_settings`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        db.execSQL("PRAGMA foreign_keys = ON");
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsVehicles = new HashMap<String, TableInfo.Column>(7);
        _columnsVehicles.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("brand", new TableInfo.Column("brand", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("model", new TableInfo.Column("model", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("year", new TableInfo.Column("year", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("engine", new TableInfo.Column("engine", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("notes", new TableInfo.Column("notes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysVehicles = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesVehicles = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoVehicles = new TableInfo("vehicles", _columnsVehicles, _foreignKeysVehicles, _indicesVehicles);
        final TableInfo _existingVehicles = TableInfo.read(db, "vehicles");
        if (!_infoVehicles.equals(_existingVehicles)) {
          return new RoomOpenHelper.ValidationResult(false, "vehicles(com.fuelcompare.data.model.Vehicle).\n"
                  + " Expected:\n" + _infoVehicles + "\n"
                  + " Found:\n" + _existingVehicles);
        }
        final HashMap<String, TableInfo.Column> _columnsFuels = new HashMap<String, TableInfo.Column>(12);
        _columnsFuels.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("vehicleId", new TableInfo.Column("vehicleId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("type", new TableInfo.Column("type", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("referenceConsumption", new TableInfo.Column("referenceConsumption", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("manualConsumption", new TableInfo.Column("manualConsumption", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("calculatedConsumption", new TableInfo.Column("calculatedConsumption", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("activeSource", new TableInfo.Column("activeSource", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("tankCapacityLiters", new TableInfo.Column("tankCapacityLiters", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("referenceMin", new TableInfo.Column("referenceMin", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("referenceMax", new TableInfo.Column("referenceMax", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuels.put("referenceUsers", new TableInfo.Column("referenceUsers", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysFuels = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysFuels.add(new TableInfo.ForeignKey("vehicles", "CASCADE", "NO ACTION", Arrays.asList("vehicleId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesFuels = new HashSet<TableInfo.Index>(1);
        _indicesFuels.add(new TableInfo.Index("index_fuels_vehicleId", false, Arrays.asList("vehicleId"), Arrays.asList("ASC")));
        final TableInfo _infoFuels = new TableInfo("fuels", _columnsFuels, _foreignKeysFuels, _indicesFuels);
        final TableInfo _existingFuels = TableInfo.read(db, "fuels");
        if (!_infoFuels.equals(_existingFuels)) {
          return new RoomOpenHelper.ValidationResult(false, "fuels(com.fuelcompare.data.model.Fuel).\n"
                  + " Expected:\n" + _infoFuels + "\n"
                  + " Found:\n" + _existingFuels);
        }
        final HashMap<String, TableInfo.Column> _columnsRefuels = new HashMap<String, TableInfo.Column>(7);
        _columnsRefuels.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRefuels.put("fuelId", new TableInfo.Column("fuelId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRefuels.put("date", new TableInfo.Column("date", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRefuels.put("liters", new TableInfo.Column("liters", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRefuels.put("amountEuros", new TableInfo.Column("amountEuros", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRefuels.put("kilometers", new TableInfo.Column("kilometers", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRefuels.put("notes", new TableInfo.Column("notes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysRefuels = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysRefuels.add(new TableInfo.ForeignKey("fuels", "CASCADE", "NO ACTION", Arrays.asList("fuelId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesRefuels = new HashSet<TableInfo.Index>(1);
        _indicesRefuels.add(new TableInfo.Index("index_refuels_fuelId", false, Arrays.asList("fuelId"), Arrays.asList("ASC")));
        final TableInfo _infoRefuels = new TableInfo("refuels", _columnsRefuels, _foreignKeysRefuels, _indicesRefuels);
        final TableInfo _existingRefuels = TableInfo.read(db, "refuels");
        if (!_infoRefuels.equals(_existingRefuels)) {
          return new RoomOpenHelper.ValidationResult(false, "refuels(com.fuelcompare.data.model.Refuel).\n"
                  + " Expected:\n" + _infoRefuels + "\n"
                  + " Found:\n" + _existingRefuels);
        }
        final HashMap<String, TableInfo.Column> _columnsStations = new HashMap<String, TableInfo.Column>(13);
        _columnsStations.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("osmId", new TableInfo.Column("osmId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("brand", new TableInfo.Column("brand", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("latitude", new TableInfo.Column("latitude", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("longitude", new TableInfo.Column("longitude", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("ministryId", new TableInfo.Column("ministryId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("verified", new TableInfo.Column("verified", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("isFavorite", new TableInfo.Column("isFavorite", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("address", new TableInfo.Column("address", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("town", new TableInfo.Column("town", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("province", new TableInfo.Column("province", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStations.put("lastSyncedAt", new TableInfo.Column("lastSyncedAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysStations = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesStations = new HashSet<TableInfo.Index>(2);
        _indicesStations.add(new TableInfo.Index("index_stations_ministryId", true, Arrays.asList("ministryId"), Arrays.asList("ASC")));
        _indicesStations.add(new TableInfo.Index("index_stations_brand", false, Arrays.asList("brand"), Arrays.asList("ASC")));
        final TableInfo _infoStations = new TableInfo("stations", _columnsStations, _foreignKeysStations, _indicesStations);
        final TableInfo _existingStations = TableInfo.read(db, "stations");
        if (!_infoStations.equals(_existingStations)) {
          return new RoomOpenHelper.ValidationResult(false, "stations(com.fuelcompare.data.model.Station).\n"
                  + " Expected:\n" + _infoStations + "\n"
                  + " Found:\n" + _existingStations);
        }
        final HashMap<String, TableInfo.Column> _columnsStationPrices = new HashMap<String, TableInfo.Column>(6);
        _columnsStationPrices.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStationPrices.put("stationId", new TableInfo.Column("stationId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStationPrices.put("fuelType", new TableInfo.Column("fuelType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStationPrices.put("pricePerLiter", new TableInfo.Column("pricePerLiter", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStationPrices.put("isManual", new TableInfo.Column("isManual", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStationPrices.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysStationPrices = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysStationPrices.add(new TableInfo.ForeignKey("stations", "CASCADE", "NO ACTION", Arrays.asList("stationId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesStationPrices = new HashSet<TableInfo.Index>(1);
        _indicesStationPrices.add(new TableInfo.Index("index_station_prices_stationId_fuelType", true, Arrays.asList("stationId", "fuelType"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoStationPrices = new TableInfo("station_prices", _columnsStationPrices, _foreignKeysStationPrices, _indicesStationPrices);
        final TableInfo _existingStationPrices = TableInfo.read(db, "station_prices");
        if (!_infoStationPrices.equals(_existingStationPrices)) {
          return new RoomOpenHelper.ValidationResult(false, "station_prices(com.fuelcompare.data.model.StationPrice).\n"
                  + " Expected:\n" + _infoStationPrices + "\n"
                  + " Found:\n" + _existingStationPrices);
        }
        final HashMap<String, TableInfo.Column> _columnsDiscounts = new HashMap<String, TableInfo.Column>(8);
        _columnsDiscounts.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDiscounts.put("scope", new TableInfo.Column("scope", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDiscounts.put("brand", new TableInfo.Column("brand", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDiscounts.put("stationId", new TableInfo.Column("stationId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDiscounts.put("label", new TableInfo.Column("label", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDiscounts.put("linearPerLiter", new TableInfo.Column("linearPerLiter", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDiscounts.put("percent", new TableInfo.Column("percent", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDiscounts.put("active", new TableInfo.Column("active", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysDiscounts = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysDiscounts.add(new TableInfo.ForeignKey("stations", "CASCADE", "NO ACTION", Arrays.asList("stationId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesDiscounts = new HashSet<TableInfo.Index>(2);
        _indicesDiscounts.add(new TableInfo.Index("index_discounts_brand", false, Arrays.asList("brand"), Arrays.asList("ASC")));
        _indicesDiscounts.add(new TableInfo.Index("index_discounts_stationId", false, Arrays.asList("stationId"), Arrays.asList("ASC")));
        final TableInfo _infoDiscounts = new TableInfo("discounts", _columnsDiscounts, _foreignKeysDiscounts, _indicesDiscounts);
        final TableInfo _existingDiscounts = TableInfo.read(db, "discounts");
        if (!_infoDiscounts.equals(_existingDiscounts)) {
          return new RoomOpenHelper.ValidationResult(false, "discounts(com.fuelcompare.data.model.Discount).\n"
                  + " Expected:\n" + _infoDiscounts + "\n"
                  + " Found:\n" + _existingDiscounts);
        }
        final HashMap<String, TableInfo.Column> _columnsAppSettings = new HashMap<String, TableInfo.Column>(2);
        _columnsAppSettings.put("key", new TableInfo.Column("key", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("value", new TableInfo.Column("value", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysAppSettings = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesAppSettings = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoAppSettings = new TableInfo("app_settings", _columnsAppSettings, _foreignKeysAppSettings, _indicesAppSettings);
        final TableInfo _existingAppSettings = TableInfo.read(db, "app_settings");
        if (!_infoAppSettings.equals(_existingAppSettings)) {
          return new RoomOpenHelper.ValidationResult(false, "app_settings(com.fuelcompare.data.model.AppSetting).\n"
                  + " Expected:\n" + _infoAppSettings + "\n"
                  + " Found:\n" + _existingAppSettings);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "7a678a2f8739a5a6da8515b9e0975669", "12407cc903120473ec1e1a5aed191703");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "vehicles","fuels","refuels","stations","station_prices","discounts","app_settings");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    final boolean _supportsDeferForeignKeys = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP;
    try {
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = FALSE");
      }
      super.beginTransaction();
      if (_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA defer_foreign_keys = TRUE");
      }
      _db.execSQL("DELETE FROM `vehicles`");
      _db.execSQL("DELETE FROM `fuels`");
      _db.execSQL("DELETE FROM `refuels`");
      _db.execSQL("DELETE FROM `stations`");
      _db.execSQL("DELETE FROM `station_prices`");
      _db.execSQL("DELETE FROM `discounts`");
      _db.execSQL("DELETE FROM `app_settings`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = TRUE");
      }
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(VehicleDao.class, VehicleDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(FuelDao.class, FuelDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(RefuelDao.class, RefuelDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(StationDao.class, StationDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(StationPriceDao.class, StationPriceDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(DiscountDao.class, DiscountDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(AppSettingsDao.class, AppSettingsDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public VehicleDao vehicleDao() {
    if (_vehicleDao != null) {
      return _vehicleDao;
    } else {
      synchronized(this) {
        if(_vehicleDao == null) {
          _vehicleDao = new VehicleDao_Impl(this);
        }
        return _vehicleDao;
      }
    }
  }

  @Override
  public FuelDao fuelDao() {
    if (_fuelDao != null) {
      return _fuelDao;
    } else {
      synchronized(this) {
        if(_fuelDao == null) {
          _fuelDao = new FuelDao_Impl(this);
        }
        return _fuelDao;
      }
    }
  }

  @Override
  public RefuelDao refuelDao() {
    if (_refuelDao != null) {
      return _refuelDao;
    } else {
      synchronized(this) {
        if(_refuelDao == null) {
          _refuelDao = new RefuelDao_Impl(this);
        }
        return _refuelDao;
      }
    }
  }

  @Override
  public StationDao stationDao() {
    if (_stationDao != null) {
      return _stationDao;
    } else {
      synchronized(this) {
        if(_stationDao == null) {
          _stationDao = new StationDao_Impl(this);
        }
        return _stationDao;
      }
    }
  }

  @Override
  public StationPriceDao stationPriceDao() {
    if (_stationPriceDao != null) {
      return _stationPriceDao;
    } else {
      synchronized(this) {
        if(_stationPriceDao == null) {
          _stationPriceDao = new StationPriceDao_Impl(this);
        }
        return _stationPriceDao;
      }
    }
  }

  @Override
  public DiscountDao discountDao() {
    if (_discountDao != null) {
      return _discountDao;
    } else {
      synchronized(this) {
        if(_discountDao == null) {
          _discountDao = new DiscountDao_Impl(this);
        }
        return _discountDao;
      }
    }
  }

  @Override
  public AppSettingsDao appSettingsDao() {
    if (_appSettingsDao != null) {
      return _appSettingsDao;
    } else {
      synchronized(this) {
        if(_appSettingsDao == null) {
          _appSettingsDao = new AppSettingsDao_Impl(this);
        }
        return _appSettingsDao;
      }
    }
  }
}
