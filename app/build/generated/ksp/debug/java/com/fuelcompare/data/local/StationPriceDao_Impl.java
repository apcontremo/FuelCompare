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
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.fuelcompare.data.model.FuelType;
import com.fuelcompare.data.model.StationPrice;
import java.lang.Class;
import java.lang.Exception;
import java.lang.IllegalStateException;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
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
public final class StationPriceDao_Impl implements StationPriceDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<StationPrice> __insertionAdapterOfStationPrice;

  private final Converters __converters = new Converters();

  private final EntityInsertionAdapter<StationPrice> __insertionAdapterOfStationPrice_1;

  private final EntityDeletionOrUpdateAdapter<StationPrice> __updateAdapterOfStationPrice;

  private final SharedSQLiteStatement __preparedStmtOfDeleteOfficialPrices;

  public StationPriceDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfStationPrice = new EntityInsertionAdapter<StationPrice>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `station_prices` (`id`,`stationId`,`fuelType`,`pricePerLiter`,`isManual`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final StationPrice entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getStationId());
        final String _tmp = __converters.fuelTypeToString(entity.getFuelType());
        if (_tmp == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, _tmp);
        }
        statement.bindDouble(4, entity.getPricePerLiter());
        final int _tmp_1 = entity.isManual() ? 1 : 0;
        statement.bindLong(5, _tmp_1);
        statement.bindLong(6, entity.getUpdatedAt());
      }
    };
    this.__insertionAdapterOfStationPrice_1 = new EntityInsertionAdapter<StationPrice>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `station_prices` (`id`,`stationId`,`fuelType`,`pricePerLiter`,`isManual`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final StationPrice entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getStationId());
        final String _tmp = __converters.fuelTypeToString(entity.getFuelType());
        if (_tmp == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, _tmp);
        }
        statement.bindDouble(4, entity.getPricePerLiter());
        final int _tmp_1 = entity.isManual() ? 1 : 0;
        statement.bindLong(5, _tmp_1);
        statement.bindLong(6, entity.getUpdatedAt());
      }
    };
    this.__updateAdapterOfStationPrice = new EntityDeletionOrUpdateAdapter<StationPrice>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `station_prices` SET `id` = ?,`stationId` = ?,`fuelType` = ?,`pricePerLiter` = ?,`isManual` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final StationPrice entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getStationId());
        final String _tmp = __converters.fuelTypeToString(entity.getFuelType());
        if (_tmp == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, _tmp);
        }
        statement.bindDouble(4, entity.getPricePerLiter());
        final int _tmp_1 = entity.isManual() ? 1 : 0;
        statement.bindLong(5, _tmp_1);
        statement.bindLong(6, entity.getUpdatedAt());
        statement.bindLong(7, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteOfficialPrices = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM station_prices WHERE stationId = ? AND isManual = 0";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final StationPrice price, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfStationPrice.insertAndReturnId(price);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAllIgnore(final List<StationPrice> prices,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfStationPrice_1.insert(prices);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final StationPrice price, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfStationPrice.handle(price);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteOfficialPrices(final long stationId,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteOfficialPrices.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, stationId);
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
          __preparedStmtOfDeleteOfficialPrices.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<StationPrice>> observeByStation(final long stationId) {
    final String _sql = "SELECT * FROM station_prices WHERE stationId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, stationId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"station_prices"}, new Callable<List<StationPrice>>() {
      @Override
      @NonNull
      public List<StationPrice> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "stationId");
          final int _cursorIndexOfFuelType = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelType");
          final int _cursorIndexOfPricePerLiter = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLiter");
          final int _cursorIndexOfIsManual = CursorUtil.getColumnIndexOrThrow(_cursor, "isManual");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<StationPrice> _result = new ArrayList<StationPrice>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final StationPrice _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpStationId;
            _tmpStationId = _cursor.getLong(_cursorIndexOfStationId);
            final FuelType _tmpFuelType;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfFuelType)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfFuelType);
            }
            final FuelType _tmp_1 = __converters.stringToFuelType(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.FuelType', but it was NULL.");
            } else {
              _tmpFuelType = _tmp_1;
            }
            final double _tmpPricePerLiter;
            _tmpPricePerLiter = _cursor.getDouble(_cursorIndexOfPricePerLiter);
            final boolean _tmpIsManual;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsManual);
            _tmpIsManual = _tmp_2 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new StationPrice(_tmpId,_tmpStationId,_tmpFuelType,_tmpPricePerLiter,_tmpIsManual,_tmpUpdatedAt);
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
  public Object getByStation(final long stationId,
      final Continuation<? super List<StationPrice>> $completion) {
    final String _sql = "SELECT * FROM station_prices WHERE stationId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, stationId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<StationPrice>>() {
      @Override
      @NonNull
      public List<StationPrice> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "stationId");
          final int _cursorIndexOfFuelType = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelType");
          final int _cursorIndexOfPricePerLiter = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLiter");
          final int _cursorIndexOfIsManual = CursorUtil.getColumnIndexOrThrow(_cursor, "isManual");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<StationPrice> _result = new ArrayList<StationPrice>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final StationPrice _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpStationId;
            _tmpStationId = _cursor.getLong(_cursorIndexOfStationId);
            final FuelType _tmpFuelType;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfFuelType)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfFuelType);
            }
            final FuelType _tmp_1 = __converters.stringToFuelType(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.FuelType', but it was NULL.");
            } else {
              _tmpFuelType = _tmp_1;
            }
            final double _tmpPricePerLiter;
            _tmpPricePerLiter = _cursor.getDouble(_cursorIndexOfPricePerLiter);
            final boolean _tmpIsManual;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsManual);
            _tmpIsManual = _tmp_2 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new StationPrice(_tmpId,_tmpStationId,_tmpFuelType,_tmpPricePerLiter,_tmpIsManual,_tmpUpdatedAt);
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
  public Object getAll(final Continuation<? super List<StationPrice>> $completion) {
    final String _sql = "SELECT * FROM station_prices";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<StationPrice>>() {
      @Override
      @NonNull
      public List<StationPrice> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "stationId");
          final int _cursorIndexOfFuelType = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelType");
          final int _cursorIndexOfPricePerLiter = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLiter");
          final int _cursorIndexOfIsManual = CursorUtil.getColumnIndexOrThrow(_cursor, "isManual");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<StationPrice> _result = new ArrayList<StationPrice>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final StationPrice _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpStationId;
            _tmpStationId = _cursor.getLong(_cursorIndexOfStationId);
            final FuelType _tmpFuelType;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfFuelType)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfFuelType);
            }
            final FuelType _tmp_1 = __converters.stringToFuelType(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.FuelType', but it was NULL.");
            } else {
              _tmpFuelType = _tmp_1;
            }
            final double _tmpPricePerLiter;
            _tmpPricePerLiter = _cursor.getDouble(_cursorIndexOfPricePerLiter);
            final boolean _tmpIsManual;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsManual);
            _tmpIsManual = _tmp_2 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new StationPrice(_tmpId,_tmpStationId,_tmpFuelType,_tmpPricePerLiter,_tmpIsManual,_tmpUpdatedAt);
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
  public Object getPrice(final long stationId, final FuelType fuelType,
      final Continuation<? super StationPrice> $completion) {
    final String _sql = "SELECT * FROM station_prices WHERE stationId = ? AND fuelType = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, stationId);
    _argIndex = 2;
    final String _tmp = __converters.fuelTypeToString(fuelType);
    if (_tmp == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, _tmp);
    }
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<StationPrice>() {
      @Override
      @Nullable
      public StationPrice call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "stationId");
          final int _cursorIndexOfFuelType = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelType");
          final int _cursorIndexOfPricePerLiter = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLiter");
          final int _cursorIndexOfIsManual = CursorUtil.getColumnIndexOrThrow(_cursor, "isManual");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final StationPrice _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpStationId;
            _tmpStationId = _cursor.getLong(_cursorIndexOfStationId);
            final FuelType _tmpFuelType;
            final String _tmp_1;
            if (_cursor.isNull(_cursorIndexOfFuelType)) {
              _tmp_1 = null;
            } else {
              _tmp_1 = _cursor.getString(_cursorIndexOfFuelType);
            }
            final FuelType _tmp_2 = __converters.stringToFuelType(_tmp_1);
            if (_tmp_2 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.FuelType', but it was NULL.");
            } else {
              _tmpFuelType = _tmp_2;
            }
            final double _tmpPricePerLiter;
            _tmpPricePerLiter = _cursor.getDouble(_cursorIndexOfPricePerLiter);
            final boolean _tmpIsManual;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfIsManual);
            _tmpIsManual = _tmp_3 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new StationPrice(_tmpId,_tmpStationId,_tmpFuelType,_tmpPricePerLiter,_tmpIsManual,_tmpUpdatedAt);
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

  @Override
  public Object deleteOfficialPricesFor(final List<Long> stationIds,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
        _stringBuilder.append("DELETE FROM station_prices WHERE stationId IN (");
        final int _inputSize = stationIds.size();
        StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
        _stringBuilder.append(") AND isManual = 0");
        final String _sql = _stringBuilder.toString();
        final SupportSQLiteStatement _stmt = __db.compileStatement(_sql);
        int _argIndex = 1;
        for (long _item : stationIds) {
          _stmt.bindLong(_argIndex, _item);
          _argIndex++;
        }
        __db.beginTransaction();
        try {
          _stmt.executeUpdateDelete();
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
