package com.fuelcompare.data.local;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.fuelcompare.data.model.ConsumptionSource;
import com.fuelcompare.data.model.Fuel;
import com.fuelcompare.data.model.FuelType;
import java.lang.Class;
import java.lang.Double;
import java.lang.Exception;
import java.lang.IllegalStateException;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class FuelDao_Impl implements FuelDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Fuel> __insertionAdapterOfFuel;

  private final Converters __converters = new Converters();

  private final EntityDeletionOrUpdateAdapter<Fuel> __deletionAdapterOfFuel;

  private final EntityDeletionOrUpdateAdapter<Fuel> __updateAdapterOfFuel;

  private final SharedSQLiteStatement __preparedStmtOfSetCalculatedConsumption;

  public FuelDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfFuel = new EntityInsertionAdapter<Fuel>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `fuels` (`id`,`vehicleId`,`name`,`type`,`referenceConsumption`,`manualConsumption`,`calculatedConsumption`,`activeSource`,`tankCapacityLiters`,`referenceMin`,`referenceMax`,`referenceUsers`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Fuel entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getVehicleId());
        statement.bindString(3, entity.getName());
        final String _tmp = __converters.fuelTypeToString(entity.getType());
        if (_tmp == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, _tmp);
        }
        if (entity.getReferenceConsumption() == null) {
          statement.bindNull(5);
        } else {
          statement.bindDouble(5, entity.getReferenceConsumption());
        }
        if (entity.getManualConsumption() == null) {
          statement.bindNull(6);
        } else {
          statement.bindDouble(6, entity.getManualConsumption());
        }
        if (entity.getCalculatedConsumption() == null) {
          statement.bindNull(7);
        } else {
          statement.bindDouble(7, entity.getCalculatedConsumption());
        }
        final String _tmp_1 = __converters.sourceToString(entity.getActiveSource());
        if (_tmp_1 == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, _tmp_1);
        }
        if (entity.getTankCapacityLiters() == null) {
          statement.bindNull(9);
        } else {
          statement.bindDouble(9, entity.getTankCapacityLiters());
        }
        if (entity.getReferenceMin() == null) {
          statement.bindNull(10);
        } else {
          statement.bindDouble(10, entity.getReferenceMin());
        }
        if (entity.getReferenceMax() == null) {
          statement.bindNull(11);
        } else {
          statement.bindDouble(11, entity.getReferenceMax());
        }
        if (entity.getReferenceUsers() == null) {
          statement.bindNull(12);
        } else {
          statement.bindLong(12, entity.getReferenceUsers());
        }
      }
    };
    this.__deletionAdapterOfFuel = new EntityDeletionOrUpdateAdapter<Fuel>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `fuels` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Fuel entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfFuel = new EntityDeletionOrUpdateAdapter<Fuel>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `fuels` SET `id` = ?,`vehicleId` = ?,`name` = ?,`type` = ?,`referenceConsumption` = ?,`manualConsumption` = ?,`calculatedConsumption` = ?,`activeSource` = ?,`tankCapacityLiters` = ?,`referenceMin` = ?,`referenceMax` = ?,`referenceUsers` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Fuel entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getVehicleId());
        statement.bindString(3, entity.getName());
        final String _tmp = __converters.fuelTypeToString(entity.getType());
        if (_tmp == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, _tmp);
        }
        if (entity.getReferenceConsumption() == null) {
          statement.bindNull(5);
        } else {
          statement.bindDouble(5, entity.getReferenceConsumption());
        }
        if (entity.getManualConsumption() == null) {
          statement.bindNull(6);
        } else {
          statement.bindDouble(6, entity.getManualConsumption());
        }
        if (entity.getCalculatedConsumption() == null) {
          statement.bindNull(7);
        } else {
          statement.bindDouble(7, entity.getCalculatedConsumption());
        }
        final String _tmp_1 = __converters.sourceToString(entity.getActiveSource());
        if (_tmp_1 == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, _tmp_1);
        }
        if (entity.getTankCapacityLiters() == null) {
          statement.bindNull(9);
        } else {
          statement.bindDouble(9, entity.getTankCapacityLiters());
        }
        if (entity.getReferenceMin() == null) {
          statement.bindNull(10);
        } else {
          statement.bindDouble(10, entity.getReferenceMin());
        }
        if (entity.getReferenceMax() == null) {
          statement.bindNull(11);
        } else {
          statement.bindDouble(11, entity.getReferenceMax());
        }
        if (entity.getReferenceUsers() == null) {
          statement.bindNull(12);
        } else {
          statement.bindLong(12, entity.getReferenceUsers());
        }
        statement.bindLong(13, entity.getId());
      }
    };
    this.__preparedStmtOfSetCalculatedConsumption = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE fuels SET calculatedConsumption = ? WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final Fuel fuel, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfFuel.insertAndReturnId(fuel);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final Fuel fuel, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfFuel.handle(fuel);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final Fuel fuel, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfFuel.handle(fuel);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object setCalculatedConsumption(final long fuelId, final Double consumption,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetCalculatedConsumption.acquire();
        int _argIndex = 1;
        if (consumption == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindDouble(_argIndex, consumption);
        }
        _argIndex = 2;
        _stmt.bindLong(_argIndex, fuelId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfSetCalculatedConsumption.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<Fuel>> observeByVehicle(final long vehicleId) {
    final String _sql = "SELECT * FROM fuels WHERE vehicleId = ? ORDER BY name COLLATE NOCASE";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, vehicleId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"fuels"}, new Callable<List<Fuel>>() {
      @Override
      @NonNull
      public List<Fuel> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfReferenceConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceConsumption");
          final int _cursorIndexOfManualConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "manualConsumption");
          final int _cursorIndexOfCalculatedConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "calculatedConsumption");
          final int _cursorIndexOfActiveSource = CursorUtil.getColumnIndexOrThrow(_cursor, "activeSource");
          final int _cursorIndexOfTankCapacityLiters = CursorUtil.getColumnIndexOrThrow(_cursor, "tankCapacityLiters");
          final int _cursorIndexOfReferenceMin = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceMin");
          final int _cursorIndexOfReferenceMax = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceMax");
          final int _cursorIndexOfReferenceUsers = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceUsers");
          final List<Fuel> _result = new ArrayList<Fuel>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Fuel _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final FuelType _tmpType;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfType);
            }
            final FuelType _tmp_1 = __converters.stringToFuelType(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.FuelType', but it was NULL.");
            } else {
              _tmpType = _tmp_1;
            }
            final Double _tmpReferenceConsumption;
            if (_cursor.isNull(_cursorIndexOfReferenceConsumption)) {
              _tmpReferenceConsumption = null;
            } else {
              _tmpReferenceConsumption = _cursor.getDouble(_cursorIndexOfReferenceConsumption);
            }
            final Double _tmpManualConsumption;
            if (_cursor.isNull(_cursorIndexOfManualConsumption)) {
              _tmpManualConsumption = null;
            } else {
              _tmpManualConsumption = _cursor.getDouble(_cursorIndexOfManualConsumption);
            }
            final Double _tmpCalculatedConsumption;
            if (_cursor.isNull(_cursorIndexOfCalculatedConsumption)) {
              _tmpCalculatedConsumption = null;
            } else {
              _tmpCalculatedConsumption = _cursor.getDouble(_cursorIndexOfCalculatedConsumption);
            }
            final ConsumptionSource _tmpActiveSource;
            final String _tmp_2;
            if (_cursor.isNull(_cursorIndexOfActiveSource)) {
              _tmp_2 = null;
            } else {
              _tmp_2 = _cursor.getString(_cursorIndexOfActiveSource);
            }
            final ConsumptionSource _tmp_3 = __converters.stringToSource(_tmp_2);
            if (_tmp_3 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.ConsumptionSource', but it was NULL.");
            } else {
              _tmpActiveSource = _tmp_3;
            }
            final Double _tmpTankCapacityLiters;
            if (_cursor.isNull(_cursorIndexOfTankCapacityLiters)) {
              _tmpTankCapacityLiters = null;
            } else {
              _tmpTankCapacityLiters = _cursor.getDouble(_cursorIndexOfTankCapacityLiters);
            }
            final Double _tmpReferenceMin;
            if (_cursor.isNull(_cursorIndexOfReferenceMin)) {
              _tmpReferenceMin = null;
            } else {
              _tmpReferenceMin = _cursor.getDouble(_cursorIndexOfReferenceMin);
            }
            final Double _tmpReferenceMax;
            if (_cursor.isNull(_cursorIndexOfReferenceMax)) {
              _tmpReferenceMax = null;
            } else {
              _tmpReferenceMax = _cursor.getDouble(_cursorIndexOfReferenceMax);
            }
            final Integer _tmpReferenceUsers;
            if (_cursor.isNull(_cursorIndexOfReferenceUsers)) {
              _tmpReferenceUsers = null;
            } else {
              _tmpReferenceUsers = _cursor.getInt(_cursorIndexOfReferenceUsers);
            }
            _item = new Fuel(_tmpId,_tmpVehicleId,_tmpName,_tmpType,_tmpReferenceConsumption,_tmpManualConsumption,_tmpCalculatedConsumption,_tmpActiveSource,_tmpTankCapacityLiters,_tmpReferenceMin,_tmpReferenceMax,_tmpReferenceUsers);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getByVehicle(final long vehicleId,
      final Continuation<? super List<Fuel>> $completion) {
    final String _sql = "SELECT * FROM fuels WHERE vehicleId = ? ORDER BY name COLLATE NOCASE";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, vehicleId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Fuel>>() {
      @Override
      @NonNull
      public List<Fuel> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfReferenceConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceConsumption");
          final int _cursorIndexOfManualConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "manualConsumption");
          final int _cursorIndexOfCalculatedConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "calculatedConsumption");
          final int _cursorIndexOfActiveSource = CursorUtil.getColumnIndexOrThrow(_cursor, "activeSource");
          final int _cursorIndexOfTankCapacityLiters = CursorUtil.getColumnIndexOrThrow(_cursor, "tankCapacityLiters");
          final int _cursorIndexOfReferenceMin = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceMin");
          final int _cursorIndexOfReferenceMax = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceMax");
          final int _cursorIndexOfReferenceUsers = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceUsers");
          final List<Fuel> _result = new ArrayList<Fuel>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Fuel _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final FuelType _tmpType;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfType);
            }
            final FuelType _tmp_1 = __converters.stringToFuelType(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.FuelType', but it was NULL.");
            } else {
              _tmpType = _tmp_1;
            }
            final Double _tmpReferenceConsumption;
            if (_cursor.isNull(_cursorIndexOfReferenceConsumption)) {
              _tmpReferenceConsumption = null;
            } else {
              _tmpReferenceConsumption = _cursor.getDouble(_cursorIndexOfReferenceConsumption);
            }
            final Double _tmpManualConsumption;
            if (_cursor.isNull(_cursorIndexOfManualConsumption)) {
              _tmpManualConsumption = null;
            } else {
              _tmpManualConsumption = _cursor.getDouble(_cursorIndexOfManualConsumption);
            }
            final Double _tmpCalculatedConsumption;
            if (_cursor.isNull(_cursorIndexOfCalculatedConsumption)) {
              _tmpCalculatedConsumption = null;
            } else {
              _tmpCalculatedConsumption = _cursor.getDouble(_cursorIndexOfCalculatedConsumption);
            }
            final ConsumptionSource _tmpActiveSource;
            final String _tmp_2;
            if (_cursor.isNull(_cursorIndexOfActiveSource)) {
              _tmp_2 = null;
            } else {
              _tmp_2 = _cursor.getString(_cursorIndexOfActiveSource);
            }
            final ConsumptionSource _tmp_3 = __converters.stringToSource(_tmp_2);
            if (_tmp_3 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.ConsumptionSource', but it was NULL.");
            } else {
              _tmpActiveSource = _tmp_3;
            }
            final Double _tmpTankCapacityLiters;
            if (_cursor.isNull(_cursorIndexOfTankCapacityLiters)) {
              _tmpTankCapacityLiters = null;
            } else {
              _tmpTankCapacityLiters = _cursor.getDouble(_cursorIndexOfTankCapacityLiters);
            }
            final Double _tmpReferenceMin;
            if (_cursor.isNull(_cursorIndexOfReferenceMin)) {
              _tmpReferenceMin = null;
            } else {
              _tmpReferenceMin = _cursor.getDouble(_cursorIndexOfReferenceMin);
            }
            final Double _tmpReferenceMax;
            if (_cursor.isNull(_cursorIndexOfReferenceMax)) {
              _tmpReferenceMax = null;
            } else {
              _tmpReferenceMax = _cursor.getDouble(_cursorIndexOfReferenceMax);
            }
            final Integer _tmpReferenceUsers;
            if (_cursor.isNull(_cursorIndexOfReferenceUsers)) {
              _tmpReferenceUsers = null;
            } else {
              _tmpReferenceUsers = _cursor.getInt(_cursorIndexOfReferenceUsers);
            }
            _item = new Fuel(_tmpId,_tmpVehicleId,_tmpName,_tmpType,_tmpReferenceConsumption,_tmpManualConsumption,_tmpCalculatedConsumption,_tmpActiveSource,_tmpTankCapacityLiters,_tmpReferenceMin,_tmpReferenceMax,_tmpReferenceUsers);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getAll(final Continuation<? super List<Fuel>> $completion) {
    final String _sql = "SELECT * FROM fuels";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Fuel>>() {
      @Override
      @NonNull
      public List<Fuel> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfReferenceConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceConsumption");
          final int _cursorIndexOfManualConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "manualConsumption");
          final int _cursorIndexOfCalculatedConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "calculatedConsumption");
          final int _cursorIndexOfActiveSource = CursorUtil.getColumnIndexOrThrow(_cursor, "activeSource");
          final int _cursorIndexOfTankCapacityLiters = CursorUtil.getColumnIndexOrThrow(_cursor, "tankCapacityLiters");
          final int _cursorIndexOfReferenceMin = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceMin");
          final int _cursorIndexOfReferenceMax = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceMax");
          final int _cursorIndexOfReferenceUsers = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceUsers");
          final List<Fuel> _result = new ArrayList<Fuel>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Fuel _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final FuelType _tmpType;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfType);
            }
            final FuelType _tmp_1 = __converters.stringToFuelType(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.FuelType', but it was NULL.");
            } else {
              _tmpType = _tmp_1;
            }
            final Double _tmpReferenceConsumption;
            if (_cursor.isNull(_cursorIndexOfReferenceConsumption)) {
              _tmpReferenceConsumption = null;
            } else {
              _tmpReferenceConsumption = _cursor.getDouble(_cursorIndexOfReferenceConsumption);
            }
            final Double _tmpManualConsumption;
            if (_cursor.isNull(_cursorIndexOfManualConsumption)) {
              _tmpManualConsumption = null;
            } else {
              _tmpManualConsumption = _cursor.getDouble(_cursorIndexOfManualConsumption);
            }
            final Double _tmpCalculatedConsumption;
            if (_cursor.isNull(_cursorIndexOfCalculatedConsumption)) {
              _tmpCalculatedConsumption = null;
            } else {
              _tmpCalculatedConsumption = _cursor.getDouble(_cursorIndexOfCalculatedConsumption);
            }
            final ConsumptionSource _tmpActiveSource;
            final String _tmp_2;
            if (_cursor.isNull(_cursorIndexOfActiveSource)) {
              _tmp_2 = null;
            } else {
              _tmp_2 = _cursor.getString(_cursorIndexOfActiveSource);
            }
            final ConsumptionSource _tmp_3 = __converters.stringToSource(_tmp_2);
            if (_tmp_3 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.ConsumptionSource', but it was NULL.");
            } else {
              _tmpActiveSource = _tmp_3;
            }
            final Double _tmpTankCapacityLiters;
            if (_cursor.isNull(_cursorIndexOfTankCapacityLiters)) {
              _tmpTankCapacityLiters = null;
            } else {
              _tmpTankCapacityLiters = _cursor.getDouble(_cursorIndexOfTankCapacityLiters);
            }
            final Double _tmpReferenceMin;
            if (_cursor.isNull(_cursorIndexOfReferenceMin)) {
              _tmpReferenceMin = null;
            } else {
              _tmpReferenceMin = _cursor.getDouble(_cursorIndexOfReferenceMin);
            }
            final Double _tmpReferenceMax;
            if (_cursor.isNull(_cursorIndexOfReferenceMax)) {
              _tmpReferenceMax = null;
            } else {
              _tmpReferenceMax = _cursor.getDouble(_cursorIndexOfReferenceMax);
            }
            final Integer _tmpReferenceUsers;
            if (_cursor.isNull(_cursorIndexOfReferenceUsers)) {
              _tmpReferenceUsers = null;
            } else {
              _tmpReferenceUsers = _cursor.getInt(_cursorIndexOfReferenceUsers);
            }
            _item = new Fuel(_tmpId,_tmpVehicleId,_tmpName,_tmpType,_tmpReferenceConsumption,_tmpManualConsumption,_tmpCalculatedConsumption,_tmpActiveSource,_tmpTankCapacityLiters,_tmpReferenceMin,_tmpReferenceMax,_tmpReferenceUsers);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getById(final long id, final Continuation<? super Fuel> $completion) {
    final String _sql = "SELECT * FROM fuels WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Fuel>() {
      @Override
      @Nullable
      public Fuel call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfReferenceConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceConsumption");
          final int _cursorIndexOfManualConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "manualConsumption");
          final int _cursorIndexOfCalculatedConsumption = CursorUtil.getColumnIndexOrThrow(_cursor, "calculatedConsumption");
          final int _cursorIndexOfActiveSource = CursorUtil.getColumnIndexOrThrow(_cursor, "activeSource");
          final int _cursorIndexOfTankCapacityLiters = CursorUtil.getColumnIndexOrThrow(_cursor, "tankCapacityLiters");
          final int _cursorIndexOfReferenceMin = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceMin");
          final int _cursorIndexOfReferenceMax = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceMax");
          final int _cursorIndexOfReferenceUsers = CursorUtil.getColumnIndexOrThrow(_cursor, "referenceUsers");
          final Fuel _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final FuelType _tmpType;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfType);
            }
            final FuelType _tmp_1 = __converters.stringToFuelType(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.FuelType', but it was NULL.");
            } else {
              _tmpType = _tmp_1;
            }
            final Double _tmpReferenceConsumption;
            if (_cursor.isNull(_cursorIndexOfReferenceConsumption)) {
              _tmpReferenceConsumption = null;
            } else {
              _tmpReferenceConsumption = _cursor.getDouble(_cursorIndexOfReferenceConsumption);
            }
            final Double _tmpManualConsumption;
            if (_cursor.isNull(_cursorIndexOfManualConsumption)) {
              _tmpManualConsumption = null;
            } else {
              _tmpManualConsumption = _cursor.getDouble(_cursorIndexOfManualConsumption);
            }
            final Double _tmpCalculatedConsumption;
            if (_cursor.isNull(_cursorIndexOfCalculatedConsumption)) {
              _tmpCalculatedConsumption = null;
            } else {
              _tmpCalculatedConsumption = _cursor.getDouble(_cursorIndexOfCalculatedConsumption);
            }
            final ConsumptionSource _tmpActiveSource;
            final String _tmp_2;
            if (_cursor.isNull(_cursorIndexOfActiveSource)) {
              _tmp_2 = null;
            } else {
              _tmp_2 = _cursor.getString(_cursorIndexOfActiveSource);
            }
            final ConsumptionSource _tmp_3 = __converters.stringToSource(_tmp_2);
            if (_tmp_3 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.ConsumptionSource', but it was NULL.");
            } else {
              _tmpActiveSource = _tmp_3;
            }
            final Double _tmpTankCapacityLiters;
            if (_cursor.isNull(_cursorIndexOfTankCapacityLiters)) {
              _tmpTankCapacityLiters = null;
            } else {
              _tmpTankCapacityLiters = _cursor.getDouble(_cursorIndexOfTankCapacityLiters);
            }
            final Double _tmpReferenceMin;
            if (_cursor.isNull(_cursorIndexOfReferenceMin)) {
              _tmpReferenceMin = null;
            } else {
              _tmpReferenceMin = _cursor.getDouble(_cursorIndexOfReferenceMin);
            }
            final Double _tmpReferenceMax;
            if (_cursor.isNull(_cursorIndexOfReferenceMax)) {
              _tmpReferenceMax = null;
            } else {
              _tmpReferenceMax = _cursor.getDouble(_cursorIndexOfReferenceMax);
            }
            final Integer _tmpReferenceUsers;
            if (_cursor.isNull(_cursorIndexOfReferenceUsers)) {
              _tmpReferenceUsers = null;
            } else {
              _tmpReferenceUsers = _cursor.getInt(_cursorIndexOfReferenceUsers);
            }
            _result = new Fuel(_tmpId,_tmpVehicleId,_tmpName,_tmpType,_tmpReferenceConsumption,_tmpManualConsumption,_tmpCalculatedConsumption,_tmpActiveSource,_tmpTankCapacityLiters,_tmpReferenceMin,_tmpReferenceMax,_tmpReferenceUsers);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
