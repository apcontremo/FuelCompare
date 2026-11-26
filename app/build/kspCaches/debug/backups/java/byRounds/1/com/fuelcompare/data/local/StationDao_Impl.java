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
import com.fuelcompare.data.model.Station;
import java.lang.Class;
import java.lang.Exception;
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
public final class StationDao_Impl implements StationDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Station> __insertionAdapterOfStation;

  private final EntityDeletionOrUpdateAdapter<Station> __deletionAdapterOfStation;

  private final EntityDeletionOrUpdateAdapter<Station> __updateAdapterOfStation;

  private final SharedSQLiteStatement __preparedStmtOfSetFavorite;

  public StationDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfStation = new EntityInsertionAdapter<Station>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `stations` (`id`,`osmId`,`name`,`brand`,`latitude`,`longitude`,`ministryId`,`verified`,`isFavorite`,`address`,`town`,`province`,`lastSyncedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Station entity) {
        statement.bindLong(1, entity.getId());
        if (entity.getOsmId() == null) {
          statement.bindNull(2);
        } else {
          statement.bindLong(2, entity.getOsmId());
        }
        statement.bindString(3, entity.getName());
        if (entity.getBrand() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getBrand());
        }
        statement.bindDouble(5, entity.getLatitude());
        statement.bindDouble(6, entity.getLongitude());
        if (entity.getMinistryId() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getMinistryId());
        }
        final int _tmp = entity.getVerified() ? 1 : 0;
        statement.bindLong(8, _tmp);
        final int _tmp_1 = entity.isFavorite() ? 1 : 0;
        statement.bindLong(9, _tmp_1);
        if (entity.getAddress() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getAddress());
        }
        if (entity.getTown() == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.getTown());
        }
        if (entity.getProvince() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getProvince());
        }
        if (entity.getLastSyncedAt() == null) {
          statement.bindNull(13);
        } else {
          statement.bindLong(13, entity.getLastSyncedAt());
        }
      }
    };
    this.__deletionAdapterOfStation = new EntityDeletionOrUpdateAdapter<Station>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `stations` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Station entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfStation = new EntityDeletionOrUpdateAdapter<Station>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `stations` SET `id` = ?,`osmId` = ?,`name` = ?,`brand` = ?,`latitude` = ?,`longitude` = ?,`ministryId` = ?,`verified` = ?,`isFavorite` = ?,`address` = ?,`town` = ?,`province` = ?,`lastSyncedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Station entity) {
        statement.bindLong(1, entity.getId());
        if (entity.getOsmId() == null) {
          statement.bindNull(2);
        } else {
          statement.bindLong(2, entity.getOsmId());
        }
        statement.bindString(3, entity.getName());
        if (entity.getBrand() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getBrand());
        }
        statement.bindDouble(5, entity.getLatitude());
        statement.bindDouble(6, entity.getLongitude());
        if (entity.getMinistryId() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getMinistryId());
        }
        final int _tmp = entity.getVerified() ? 1 : 0;
        statement.bindLong(8, _tmp);
        final int _tmp_1 = entity.isFavorite() ? 1 : 0;
        statement.bindLong(9, _tmp_1);
        if (entity.getAddress() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getAddress());
        }
        if (entity.getTown() == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.getTown());
        }
        if (entity.getProvince() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getProvince());
        }
        if (entity.getLastSyncedAt() == null) {
          statement.bindNull(13);
        } else {
          statement.bindLong(13, entity.getLastSyncedAt());
        }
        statement.bindLong(14, entity.getId());
      }
    };
    this.__preparedStmtOfSetFavorite = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE stations SET isFavorite = ? WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final Station station, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfStation.insertAndReturnId(station);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<Station> stations,
      final Continuation<? super List<Long>> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<List<Long>>() {
      @Override
      @NonNull
      public List<Long> call() throws Exception {
        __db.beginTransaction();
        try {
          final List<Long> _result = __insertionAdapterOfStation.insertAndReturnIdsList(stations);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final Station station, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfStation.handle(station);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final Station station, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfStation.handle(station);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateAll(final List<Station> stations,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfStation.handleMultiple(stations);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object setFavorite(final long stationId, final boolean favorite,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetFavorite.acquire();
        int _argIndex = 1;
        final int _tmp = favorite ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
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
          __preparedStmtOfSetFavorite.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<Station>> observeAll() {
    final String _sql = "SELECT * FROM stations ORDER BY name COLLATE NOCASE";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"stations"}, new Callable<List<Station>>() {
      @Override
      @NonNull
      public List<Station> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOsmId = CursorUtil.getColumnIndexOrThrow(_cursor, "osmId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "latitude");
          final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "longitude");
          final int _cursorIndexOfMinistryId = CursorUtil.getColumnIndexOrThrow(_cursor, "ministryId");
          final int _cursorIndexOfVerified = CursorUtil.getColumnIndexOrThrow(_cursor, "verified");
          final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "isFavorite");
          final int _cursorIndexOfAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "address");
          final int _cursorIndexOfTown = CursorUtil.getColumnIndexOrThrow(_cursor, "town");
          final int _cursorIndexOfProvince = CursorUtil.getColumnIndexOrThrow(_cursor, "province");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final List<Station> _result = new ArrayList<Station>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Station _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpOsmId;
            if (_cursor.isNull(_cursorIndexOfOsmId)) {
              _tmpOsmId = null;
            } else {
              _tmpOsmId = _cursor.getLong(_cursorIndexOfOsmId);
            }
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final double _tmpLatitude;
            _tmpLatitude = _cursor.getDouble(_cursorIndexOfLatitude);
            final double _tmpLongitude;
            _tmpLongitude = _cursor.getDouble(_cursorIndexOfLongitude);
            final String _tmpMinistryId;
            if (_cursor.isNull(_cursorIndexOfMinistryId)) {
              _tmpMinistryId = null;
            } else {
              _tmpMinistryId = _cursor.getString(_cursorIndexOfMinistryId);
            }
            final boolean _tmpVerified;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfVerified);
            _tmpVerified = _tmp != 0;
            final boolean _tmpIsFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsFavorite);
            _tmpIsFavorite = _tmp_1 != 0;
            final String _tmpAddress;
            if (_cursor.isNull(_cursorIndexOfAddress)) {
              _tmpAddress = null;
            } else {
              _tmpAddress = _cursor.getString(_cursorIndexOfAddress);
            }
            final String _tmpTown;
            if (_cursor.isNull(_cursorIndexOfTown)) {
              _tmpTown = null;
            } else {
              _tmpTown = _cursor.getString(_cursorIndexOfTown);
            }
            final String _tmpProvince;
            if (_cursor.isNull(_cursorIndexOfProvince)) {
              _tmpProvince = null;
            } else {
              _tmpProvince = _cursor.getString(_cursorIndexOfProvince);
            }
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            _item = new Station(_tmpId,_tmpOsmId,_tmpName,_tmpBrand,_tmpLatitude,_tmpLongitude,_tmpMinistryId,_tmpVerified,_tmpIsFavorite,_tmpAddress,_tmpTown,_tmpProvince,_tmpLastSyncedAt);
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
  public Flow<List<Station>> observeFavorites() {
    final String _sql = "SELECT * FROM stations WHERE isFavorite = 1 ORDER BY name COLLATE NOCASE";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"stations"}, new Callable<List<Station>>() {
      @Override
      @NonNull
      public List<Station> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOsmId = CursorUtil.getColumnIndexOrThrow(_cursor, "osmId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "latitude");
          final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "longitude");
          final int _cursorIndexOfMinistryId = CursorUtil.getColumnIndexOrThrow(_cursor, "ministryId");
          final int _cursorIndexOfVerified = CursorUtil.getColumnIndexOrThrow(_cursor, "verified");
          final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "isFavorite");
          final int _cursorIndexOfAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "address");
          final int _cursorIndexOfTown = CursorUtil.getColumnIndexOrThrow(_cursor, "town");
          final int _cursorIndexOfProvince = CursorUtil.getColumnIndexOrThrow(_cursor, "province");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final List<Station> _result = new ArrayList<Station>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Station _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpOsmId;
            if (_cursor.isNull(_cursorIndexOfOsmId)) {
              _tmpOsmId = null;
            } else {
              _tmpOsmId = _cursor.getLong(_cursorIndexOfOsmId);
            }
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final double _tmpLatitude;
            _tmpLatitude = _cursor.getDouble(_cursorIndexOfLatitude);
            final double _tmpLongitude;
            _tmpLongitude = _cursor.getDouble(_cursorIndexOfLongitude);
            final String _tmpMinistryId;
            if (_cursor.isNull(_cursorIndexOfMinistryId)) {
              _tmpMinistryId = null;
            } else {
              _tmpMinistryId = _cursor.getString(_cursorIndexOfMinistryId);
            }
            final boolean _tmpVerified;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfVerified);
            _tmpVerified = _tmp != 0;
            final boolean _tmpIsFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsFavorite);
            _tmpIsFavorite = _tmp_1 != 0;
            final String _tmpAddress;
            if (_cursor.isNull(_cursorIndexOfAddress)) {
              _tmpAddress = null;
            } else {
              _tmpAddress = _cursor.getString(_cursorIndexOfAddress);
            }
            final String _tmpTown;
            if (_cursor.isNull(_cursorIndexOfTown)) {
              _tmpTown = null;
            } else {
              _tmpTown = _cursor.getString(_cursorIndexOfTown);
            }
            final String _tmpProvince;
            if (_cursor.isNull(_cursorIndexOfProvince)) {
              _tmpProvince = null;
            } else {
              _tmpProvince = _cursor.getString(_cursorIndexOfProvince);
            }
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            _item = new Station(_tmpId,_tmpOsmId,_tmpName,_tmpBrand,_tmpLatitude,_tmpLongitude,_tmpMinistryId,_tmpVerified,_tmpIsFavorite,_tmpAddress,_tmpTown,_tmpProvince,_tmpLastSyncedAt);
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
  public Object getAll(final Continuation<? super List<Station>> $completion) {
    final String _sql = "SELECT * FROM stations";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Station>>() {
      @Override
      @NonNull
      public List<Station> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOsmId = CursorUtil.getColumnIndexOrThrow(_cursor, "osmId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "latitude");
          final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "longitude");
          final int _cursorIndexOfMinistryId = CursorUtil.getColumnIndexOrThrow(_cursor, "ministryId");
          final int _cursorIndexOfVerified = CursorUtil.getColumnIndexOrThrow(_cursor, "verified");
          final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "isFavorite");
          final int _cursorIndexOfAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "address");
          final int _cursorIndexOfTown = CursorUtil.getColumnIndexOrThrow(_cursor, "town");
          final int _cursorIndexOfProvince = CursorUtil.getColumnIndexOrThrow(_cursor, "province");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final List<Station> _result = new ArrayList<Station>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Station _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpOsmId;
            if (_cursor.isNull(_cursorIndexOfOsmId)) {
              _tmpOsmId = null;
            } else {
              _tmpOsmId = _cursor.getLong(_cursorIndexOfOsmId);
            }
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final double _tmpLatitude;
            _tmpLatitude = _cursor.getDouble(_cursorIndexOfLatitude);
            final double _tmpLongitude;
            _tmpLongitude = _cursor.getDouble(_cursorIndexOfLongitude);
            final String _tmpMinistryId;
            if (_cursor.isNull(_cursorIndexOfMinistryId)) {
              _tmpMinistryId = null;
            } else {
              _tmpMinistryId = _cursor.getString(_cursorIndexOfMinistryId);
            }
            final boolean _tmpVerified;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfVerified);
            _tmpVerified = _tmp != 0;
            final boolean _tmpIsFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsFavorite);
            _tmpIsFavorite = _tmp_1 != 0;
            final String _tmpAddress;
            if (_cursor.isNull(_cursorIndexOfAddress)) {
              _tmpAddress = null;
            } else {
              _tmpAddress = _cursor.getString(_cursorIndexOfAddress);
            }
            final String _tmpTown;
            if (_cursor.isNull(_cursorIndexOfTown)) {
              _tmpTown = null;
            } else {
              _tmpTown = _cursor.getString(_cursorIndexOfTown);
            }
            final String _tmpProvince;
            if (_cursor.isNull(_cursorIndexOfProvince)) {
              _tmpProvince = null;
            } else {
              _tmpProvince = _cursor.getString(_cursorIndexOfProvince);
            }
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            _item = new Station(_tmpId,_tmpOsmId,_tmpName,_tmpBrand,_tmpLatitude,_tmpLongitude,_tmpMinistryId,_tmpVerified,_tmpIsFavorite,_tmpAddress,_tmpTown,_tmpProvince,_tmpLastSyncedAt);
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
  public Object getById(final long id, final Continuation<? super Station> $completion) {
    final String _sql = "SELECT * FROM stations WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Station>() {
      @Override
      @Nullable
      public Station call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOsmId = CursorUtil.getColumnIndexOrThrow(_cursor, "osmId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "latitude");
          final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "longitude");
          final int _cursorIndexOfMinistryId = CursorUtil.getColumnIndexOrThrow(_cursor, "ministryId");
          final int _cursorIndexOfVerified = CursorUtil.getColumnIndexOrThrow(_cursor, "verified");
          final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "isFavorite");
          final int _cursorIndexOfAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "address");
          final int _cursorIndexOfTown = CursorUtil.getColumnIndexOrThrow(_cursor, "town");
          final int _cursorIndexOfProvince = CursorUtil.getColumnIndexOrThrow(_cursor, "province");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final Station _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpOsmId;
            if (_cursor.isNull(_cursorIndexOfOsmId)) {
              _tmpOsmId = null;
            } else {
              _tmpOsmId = _cursor.getLong(_cursorIndexOfOsmId);
            }
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final double _tmpLatitude;
            _tmpLatitude = _cursor.getDouble(_cursorIndexOfLatitude);
            final double _tmpLongitude;
            _tmpLongitude = _cursor.getDouble(_cursorIndexOfLongitude);
            final String _tmpMinistryId;
            if (_cursor.isNull(_cursorIndexOfMinistryId)) {
              _tmpMinistryId = null;
            } else {
              _tmpMinistryId = _cursor.getString(_cursorIndexOfMinistryId);
            }
            final boolean _tmpVerified;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfVerified);
            _tmpVerified = _tmp != 0;
            final boolean _tmpIsFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsFavorite);
            _tmpIsFavorite = _tmp_1 != 0;
            final String _tmpAddress;
            if (_cursor.isNull(_cursorIndexOfAddress)) {
              _tmpAddress = null;
            } else {
              _tmpAddress = _cursor.getString(_cursorIndexOfAddress);
            }
            final String _tmpTown;
            if (_cursor.isNull(_cursorIndexOfTown)) {
              _tmpTown = null;
            } else {
              _tmpTown = _cursor.getString(_cursorIndexOfTown);
            }
            final String _tmpProvince;
            if (_cursor.isNull(_cursorIndexOfProvince)) {
              _tmpProvince = null;
            } else {
              _tmpProvince = _cursor.getString(_cursorIndexOfProvince);
            }
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            _result = new Station(_tmpId,_tmpOsmId,_tmpName,_tmpBrand,_tmpLatitude,_tmpLongitude,_tmpMinistryId,_tmpVerified,_tmpIsFavorite,_tmpAddress,_tmpTown,_tmpProvince,_tmpLastSyncedAt);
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
  public Object getByMinistryId(final String ministryId,
      final Continuation<? super Station> $completion) {
    final String _sql = "SELECT * FROM stations WHERE ministryId = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, ministryId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Station>() {
      @Override
      @Nullable
      public Station call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOsmId = CursorUtil.getColumnIndexOrThrow(_cursor, "osmId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "latitude");
          final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "longitude");
          final int _cursorIndexOfMinistryId = CursorUtil.getColumnIndexOrThrow(_cursor, "ministryId");
          final int _cursorIndexOfVerified = CursorUtil.getColumnIndexOrThrow(_cursor, "verified");
          final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "isFavorite");
          final int _cursorIndexOfAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "address");
          final int _cursorIndexOfTown = CursorUtil.getColumnIndexOrThrow(_cursor, "town");
          final int _cursorIndexOfProvince = CursorUtil.getColumnIndexOrThrow(_cursor, "province");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final Station _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpOsmId;
            if (_cursor.isNull(_cursorIndexOfOsmId)) {
              _tmpOsmId = null;
            } else {
              _tmpOsmId = _cursor.getLong(_cursorIndexOfOsmId);
            }
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final double _tmpLatitude;
            _tmpLatitude = _cursor.getDouble(_cursorIndexOfLatitude);
            final double _tmpLongitude;
            _tmpLongitude = _cursor.getDouble(_cursorIndexOfLongitude);
            final String _tmpMinistryId;
            if (_cursor.isNull(_cursorIndexOfMinistryId)) {
              _tmpMinistryId = null;
            } else {
              _tmpMinistryId = _cursor.getString(_cursorIndexOfMinistryId);
            }
            final boolean _tmpVerified;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfVerified);
            _tmpVerified = _tmp != 0;
            final boolean _tmpIsFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsFavorite);
            _tmpIsFavorite = _tmp_1 != 0;
            final String _tmpAddress;
            if (_cursor.isNull(_cursorIndexOfAddress)) {
              _tmpAddress = null;
            } else {
              _tmpAddress = _cursor.getString(_cursorIndexOfAddress);
            }
            final String _tmpTown;
            if (_cursor.isNull(_cursorIndexOfTown)) {
              _tmpTown = null;
            } else {
              _tmpTown = _cursor.getString(_cursorIndexOfTown);
            }
            final String _tmpProvince;
            if (_cursor.isNull(_cursorIndexOfProvince)) {
              _tmpProvince = null;
            } else {
              _tmpProvince = _cursor.getString(_cursorIndexOfProvince);
            }
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            _result = new Station(_tmpId,_tmpOsmId,_tmpName,_tmpBrand,_tmpLatitude,_tmpLongitude,_tmpMinistryId,_tmpVerified,_tmpIsFavorite,_tmpAddress,_tmpTown,_tmpProvince,_tmpLastSyncedAt);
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
  public Object getByOsmId(final long osmId, final Continuation<? super Station> $completion) {
    final String _sql = "SELECT * FROM stations WHERE osmId = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, osmId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Station>() {
      @Override
      @Nullable
      public Station call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOsmId = CursorUtil.getColumnIndexOrThrow(_cursor, "osmId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "latitude");
          final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "longitude");
          final int _cursorIndexOfMinistryId = CursorUtil.getColumnIndexOrThrow(_cursor, "ministryId");
          final int _cursorIndexOfVerified = CursorUtil.getColumnIndexOrThrow(_cursor, "verified");
          final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "isFavorite");
          final int _cursorIndexOfAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "address");
          final int _cursorIndexOfTown = CursorUtil.getColumnIndexOrThrow(_cursor, "town");
          final int _cursorIndexOfProvince = CursorUtil.getColumnIndexOrThrow(_cursor, "province");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final Station _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpOsmId;
            if (_cursor.isNull(_cursorIndexOfOsmId)) {
              _tmpOsmId = null;
            } else {
              _tmpOsmId = _cursor.getLong(_cursorIndexOfOsmId);
            }
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final double _tmpLatitude;
            _tmpLatitude = _cursor.getDouble(_cursorIndexOfLatitude);
            final double _tmpLongitude;
            _tmpLongitude = _cursor.getDouble(_cursorIndexOfLongitude);
            final String _tmpMinistryId;
            if (_cursor.isNull(_cursorIndexOfMinistryId)) {
              _tmpMinistryId = null;
            } else {
              _tmpMinistryId = _cursor.getString(_cursorIndexOfMinistryId);
            }
            final boolean _tmpVerified;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfVerified);
            _tmpVerified = _tmp != 0;
            final boolean _tmpIsFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsFavorite);
            _tmpIsFavorite = _tmp_1 != 0;
            final String _tmpAddress;
            if (_cursor.isNull(_cursorIndexOfAddress)) {
              _tmpAddress = null;
            } else {
              _tmpAddress = _cursor.getString(_cursorIndexOfAddress);
            }
            final String _tmpTown;
            if (_cursor.isNull(_cursorIndexOfTown)) {
              _tmpTown = null;
            } else {
              _tmpTown = _cursor.getString(_cursorIndexOfTown);
            }
            final String _tmpProvince;
            if (_cursor.isNull(_cursorIndexOfProvince)) {
              _tmpProvince = null;
            } else {
              _tmpProvince = _cursor.getString(_cursorIndexOfProvince);
            }
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            _result = new Station(_tmpId,_tmpOsmId,_tmpName,_tmpBrand,_tmpLatitude,_tmpLongitude,_tmpMinistryId,_tmpVerified,_tmpIsFavorite,_tmpAddress,_tmpTown,_tmpProvince,_tmpLastSyncedAt);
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
  public Object getByMinistryIds(final List<String> ids,
      final Continuation<? super List<Station>> $completion) {
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT * FROM stations WHERE ministryId IN (");
    final int _inputSize = ids.size();
    StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
    _stringBuilder.append(")");
    final String _sql = _stringBuilder.toString();
    final int _argCount = 0 + _inputSize;
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, _argCount);
    int _argIndex = 1;
    for (String _item : ids) {
      _statement.bindString(_argIndex, _item);
      _argIndex++;
    }
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Station>>() {
      @Override
      @NonNull
      public List<Station> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOsmId = CursorUtil.getColumnIndexOrThrow(_cursor, "osmId");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "latitude");
          final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "longitude");
          final int _cursorIndexOfMinistryId = CursorUtil.getColumnIndexOrThrow(_cursor, "ministryId");
          final int _cursorIndexOfVerified = CursorUtil.getColumnIndexOrThrow(_cursor, "verified");
          final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "isFavorite");
          final int _cursorIndexOfAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "address");
          final int _cursorIndexOfTown = CursorUtil.getColumnIndexOrThrow(_cursor, "town");
          final int _cursorIndexOfProvince = CursorUtil.getColumnIndexOrThrow(_cursor, "province");
          final int _cursorIndexOfLastSyncedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncedAt");
          final List<Station> _result = new ArrayList<Station>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Station _item_1;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpOsmId;
            if (_cursor.isNull(_cursorIndexOfOsmId)) {
              _tmpOsmId = null;
            } else {
              _tmpOsmId = _cursor.getLong(_cursorIndexOfOsmId);
            }
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final double _tmpLatitude;
            _tmpLatitude = _cursor.getDouble(_cursorIndexOfLatitude);
            final double _tmpLongitude;
            _tmpLongitude = _cursor.getDouble(_cursorIndexOfLongitude);
            final String _tmpMinistryId;
            if (_cursor.isNull(_cursorIndexOfMinistryId)) {
              _tmpMinistryId = null;
            } else {
              _tmpMinistryId = _cursor.getString(_cursorIndexOfMinistryId);
            }
            final boolean _tmpVerified;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfVerified);
            _tmpVerified = _tmp != 0;
            final boolean _tmpIsFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsFavorite);
            _tmpIsFavorite = _tmp_1 != 0;
            final String _tmpAddress;
            if (_cursor.isNull(_cursorIndexOfAddress)) {
              _tmpAddress = null;
            } else {
              _tmpAddress = _cursor.getString(_cursorIndexOfAddress);
            }
            final String _tmpTown;
            if (_cursor.isNull(_cursorIndexOfTown)) {
              _tmpTown = null;
            } else {
              _tmpTown = _cursor.getString(_cursorIndexOfTown);
            }
            final String _tmpProvince;
            if (_cursor.isNull(_cursorIndexOfProvince)) {
              _tmpProvince = null;
            } else {
              _tmpProvince = _cursor.getString(_cursorIndexOfProvince);
            }
            final Long _tmpLastSyncedAt;
            if (_cursor.isNull(_cursorIndexOfLastSyncedAt)) {
              _tmpLastSyncedAt = null;
            } else {
              _tmpLastSyncedAt = _cursor.getLong(_cursorIndexOfLastSyncedAt);
            }
            _item_1 = new Station(_tmpId,_tmpOsmId,_tmpName,_tmpBrand,_tmpLatitude,_tmpLongitude,_tmpMinistryId,_tmpVerified,_tmpIsFavorite,_tmpAddress,_tmpTown,_tmpProvince,_tmpLastSyncedAt);
            _result.add(_item_1);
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
