package com.fuelcompare.data.local;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.fuelcompare.data.model.Refuel;
import java.lang.Class;
import java.lang.Double;
import java.lang.Exception;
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
public final class RefuelDao_Impl implements RefuelDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Refuel> __insertionAdapterOfRefuel;

  private final EntityDeletionOrUpdateAdapter<Refuel> __deletionAdapterOfRefuel;

  public RefuelDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfRefuel = new EntityInsertionAdapter<Refuel>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `refuels` (`id`,`fuelId`,`date`,`liters`,`amountEuros`,`kilometers`,`notes`) VALUES (nullif(?, 0),?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Refuel entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getFuelId());
        statement.bindLong(3, entity.getDate());
        statement.bindDouble(4, entity.getLiters());
        if (entity.getAmountEuros() == null) {
          statement.bindNull(5);
        } else {
          statement.bindDouble(5, entity.getAmountEuros());
        }
        statement.bindDouble(6, entity.getKilometers());
        if (entity.getNotes() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getNotes());
        }
      }
    };
    this.__deletionAdapterOfRefuel = new EntityDeletionOrUpdateAdapter<Refuel>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `refuels` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Refuel entity) {
        statement.bindLong(1, entity.getId());
      }
    };
  }

  @Override
  public Object insert(final Refuel refuel, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfRefuel.insertAndReturnId(refuel);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final Refuel refuel, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfRefuel.handle(refuel);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<Refuel>> observeByFuel(final long fuelId) {
    final String _sql = "SELECT * FROM refuels WHERE fuelId = ? ORDER BY date DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, fuelId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"refuels"}, new Callable<List<Refuel>>() {
      @Override
      @NonNull
      public List<Refuel> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfFuelId = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelId");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfLiters = CursorUtil.getColumnIndexOrThrow(_cursor, "liters");
          final int _cursorIndexOfAmountEuros = CursorUtil.getColumnIndexOrThrow(_cursor, "amountEuros");
          final int _cursorIndexOfKilometers = CursorUtil.getColumnIndexOrThrow(_cursor, "kilometers");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<Refuel> _result = new ArrayList<Refuel>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Refuel _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpFuelId;
            _tmpFuelId = _cursor.getLong(_cursorIndexOfFuelId);
            final long _tmpDate;
            _tmpDate = _cursor.getLong(_cursorIndexOfDate);
            final double _tmpLiters;
            _tmpLiters = _cursor.getDouble(_cursorIndexOfLiters);
            final Double _tmpAmountEuros;
            if (_cursor.isNull(_cursorIndexOfAmountEuros)) {
              _tmpAmountEuros = null;
            } else {
              _tmpAmountEuros = _cursor.getDouble(_cursorIndexOfAmountEuros);
            }
            final double _tmpKilometers;
            _tmpKilometers = _cursor.getDouble(_cursorIndexOfKilometers);
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new Refuel(_tmpId,_tmpFuelId,_tmpDate,_tmpLiters,_tmpAmountEuros,_tmpKilometers,_tmpNotes);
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
  public Object getByFuel(final long fuelId, final Continuation<? super List<Refuel>> $completion) {
    final String _sql = "SELECT * FROM refuels WHERE fuelId = ? ORDER BY date DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, fuelId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Refuel>>() {
      @Override
      @NonNull
      public List<Refuel> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfFuelId = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelId");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfLiters = CursorUtil.getColumnIndexOrThrow(_cursor, "liters");
          final int _cursorIndexOfAmountEuros = CursorUtil.getColumnIndexOrThrow(_cursor, "amountEuros");
          final int _cursorIndexOfKilometers = CursorUtil.getColumnIndexOrThrow(_cursor, "kilometers");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<Refuel> _result = new ArrayList<Refuel>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Refuel _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpFuelId;
            _tmpFuelId = _cursor.getLong(_cursorIndexOfFuelId);
            final long _tmpDate;
            _tmpDate = _cursor.getLong(_cursorIndexOfDate);
            final double _tmpLiters;
            _tmpLiters = _cursor.getDouble(_cursorIndexOfLiters);
            final Double _tmpAmountEuros;
            if (_cursor.isNull(_cursorIndexOfAmountEuros)) {
              _tmpAmountEuros = null;
            } else {
              _tmpAmountEuros = _cursor.getDouble(_cursorIndexOfAmountEuros);
            }
            final double _tmpKilometers;
            _tmpKilometers = _cursor.getDouble(_cursorIndexOfKilometers);
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new Refuel(_tmpId,_tmpFuelId,_tmpDate,_tmpLiters,_tmpAmountEuros,_tmpKilometers,_tmpNotes);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
