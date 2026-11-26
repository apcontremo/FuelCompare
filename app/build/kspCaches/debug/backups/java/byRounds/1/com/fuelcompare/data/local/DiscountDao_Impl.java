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
import com.fuelcompare.data.model.Discount;
import com.fuelcompare.data.model.DiscountScope;
import java.lang.Class;
import java.lang.Exception;
import java.lang.IllegalStateException;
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
public final class DiscountDao_Impl implements DiscountDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Discount> __insertionAdapterOfDiscount;

  private final Converters __converters = new Converters();

  private final EntityDeletionOrUpdateAdapter<Discount> __deletionAdapterOfDiscount;

  private final EntityDeletionOrUpdateAdapter<Discount> __updateAdapterOfDiscount;

  public DiscountDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfDiscount = new EntityInsertionAdapter<Discount>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `discounts` (`id`,`scope`,`brand`,`stationId`,`label`,`linearPerLiter`,`percent`,`active`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Discount entity) {
        statement.bindLong(1, entity.getId());
        final String _tmp = __converters.scopeToString(entity.getScope());
        if (_tmp == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, _tmp);
        }
        if (entity.getBrand() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getBrand());
        }
        if (entity.getStationId() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getStationId());
        }
        if (entity.getLabel() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getLabel());
        }
        statement.bindDouble(6, entity.getLinearPerLiter());
        statement.bindDouble(7, entity.getPercent());
        final int _tmp_1 = entity.getActive() ? 1 : 0;
        statement.bindLong(8, _tmp_1);
      }
    };
    this.__deletionAdapterOfDiscount = new EntityDeletionOrUpdateAdapter<Discount>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `discounts` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Discount entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfDiscount = new EntityDeletionOrUpdateAdapter<Discount>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `discounts` SET `id` = ?,`scope` = ?,`brand` = ?,`stationId` = ?,`label` = ?,`linearPerLiter` = ?,`percent` = ?,`active` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Discount entity) {
        statement.bindLong(1, entity.getId());
        final String _tmp = __converters.scopeToString(entity.getScope());
        if (_tmp == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, _tmp);
        }
        if (entity.getBrand() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getBrand());
        }
        if (entity.getStationId() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getStationId());
        }
        if (entity.getLabel() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getLabel());
        }
        statement.bindDouble(6, entity.getLinearPerLiter());
        statement.bindDouble(7, entity.getPercent());
        final int _tmp_1 = entity.getActive() ? 1 : 0;
        statement.bindLong(8, _tmp_1);
        statement.bindLong(9, entity.getId());
      }
    };
  }

  @Override
  public Object insert(final Discount discount, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfDiscount.insertAndReturnId(discount);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final Discount discount, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfDiscount.handle(discount);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final Discount discount, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfDiscount.handle(discount);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<Discount>> observeAll() {
    final String _sql = "SELECT * FROM discounts ORDER BY brand, label";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"discounts"}, new Callable<List<Discount>>() {
      @Override
      @NonNull
      public List<Discount> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfScope = CursorUtil.getColumnIndexOrThrow(_cursor, "scope");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "stationId");
          final int _cursorIndexOfLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "label");
          final int _cursorIndexOfLinearPerLiter = CursorUtil.getColumnIndexOrThrow(_cursor, "linearPerLiter");
          final int _cursorIndexOfPercent = CursorUtil.getColumnIndexOrThrow(_cursor, "percent");
          final int _cursorIndexOfActive = CursorUtil.getColumnIndexOrThrow(_cursor, "active");
          final List<Discount> _result = new ArrayList<Discount>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Discount _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final DiscountScope _tmpScope;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfScope)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfScope);
            }
            final DiscountScope _tmp_1 = __converters.stringToScope(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.DiscountScope', but it was NULL.");
            } else {
              _tmpScope = _tmp_1;
            }
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final Long _tmpStationId;
            if (_cursor.isNull(_cursorIndexOfStationId)) {
              _tmpStationId = null;
            } else {
              _tmpStationId = _cursor.getLong(_cursorIndexOfStationId);
            }
            final String _tmpLabel;
            if (_cursor.isNull(_cursorIndexOfLabel)) {
              _tmpLabel = null;
            } else {
              _tmpLabel = _cursor.getString(_cursorIndexOfLabel);
            }
            final double _tmpLinearPerLiter;
            _tmpLinearPerLiter = _cursor.getDouble(_cursorIndexOfLinearPerLiter);
            final double _tmpPercent;
            _tmpPercent = _cursor.getDouble(_cursorIndexOfPercent);
            final boolean _tmpActive;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfActive);
            _tmpActive = _tmp_2 != 0;
            _item = new Discount(_tmpId,_tmpScope,_tmpBrand,_tmpStationId,_tmpLabel,_tmpLinearPerLiter,_tmpPercent,_tmpActive);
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
  public Object getActive(final Continuation<? super List<Discount>> $completion) {
    final String _sql = "SELECT * FROM discounts WHERE active = 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Discount>>() {
      @Override
      @NonNull
      public List<Discount> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfScope = CursorUtil.getColumnIndexOrThrow(_cursor, "scope");
          final int _cursorIndexOfBrand = CursorUtil.getColumnIndexOrThrow(_cursor, "brand");
          final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "stationId");
          final int _cursorIndexOfLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "label");
          final int _cursorIndexOfLinearPerLiter = CursorUtil.getColumnIndexOrThrow(_cursor, "linearPerLiter");
          final int _cursorIndexOfPercent = CursorUtil.getColumnIndexOrThrow(_cursor, "percent");
          final int _cursorIndexOfActive = CursorUtil.getColumnIndexOrThrow(_cursor, "active");
          final List<Discount> _result = new ArrayList<Discount>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Discount _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final DiscountScope _tmpScope;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfScope)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfScope);
            }
            final DiscountScope _tmp_1 = __converters.stringToScope(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.fuelcompare.data.model.DiscountScope', but it was NULL.");
            } else {
              _tmpScope = _tmp_1;
            }
            final String _tmpBrand;
            if (_cursor.isNull(_cursorIndexOfBrand)) {
              _tmpBrand = null;
            } else {
              _tmpBrand = _cursor.getString(_cursorIndexOfBrand);
            }
            final Long _tmpStationId;
            if (_cursor.isNull(_cursorIndexOfStationId)) {
              _tmpStationId = null;
            } else {
              _tmpStationId = _cursor.getLong(_cursorIndexOfStationId);
            }
            final String _tmpLabel;
            if (_cursor.isNull(_cursorIndexOfLabel)) {
              _tmpLabel = null;
            } else {
              _tmpLabel = _cursor.getString(_cursorIndexOfLabel);
            }
            final double _tmpLinearPerLiter;
            _tmpLinearPerLiter = _cursor.getDouble(_cursorIndexOfLinearPerLiter);
            final double _tmpPercent;
            _tmpPercent = _cursor.getDouble(_cursorIndexOfPercent);
            final boolean _tmpActive;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfActive);
            _tmpActive = _tmp_2 != 0;
            _item = new Discount(_tmpId,_tmpScope,_tmpBrand,_tmpStationId,_tmpLabel,_tmpLinearPerLiter,_tmpPercent,_tmpActive);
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
