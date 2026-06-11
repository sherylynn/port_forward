package com.portforward.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.portforward.model.PortForwardTask;

import java.util.ArrayList;
import java.util.List;

public class TaskDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "port_forward.db";
    private static final int DATABASE_VERSION = 2;

    private static final String TABLE_TASKS = "tasks";
    
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_NAME = "name";
    private static final String COLUMN_REMOTE_IP = "remote_ip";
    private static final String COLUMN_REMOTE_PORT = "remote_port";
    private static final String COLUMN_LOCAL_PORT = "local_port";
    private static final String COLUMN_PROTOCOL = "protocol";
    private static final String COLUMN_STATUS = "status";
    private static final String COLUMN_CREATED_AT = "created_at";
    private static final String COLUMN_UPDATED_AT = "updated_at";
    private static final String COLUMN_BYTES_TRANSFERRED = "bytes_transferred";
    private static final String COLUMN_ERROR_MESSAGE = "error_message";

    private static TaskDatabase instance;

    public static synchronized TaskDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new TaskDatabase(context.getApplicationContext());
        }
        return instance;
    }

    private TaskDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_TASKS + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_NAME + " TEXT, " +
                COLUMN_REMOTE_IP + " TEXT, " +
                COLUMN_REMOTE_PORT + " INTEGER, " +
                COLUMN_LOCAL_PORT + " INTEGER, " +
                COLUMN_PROTOCOL + " TEXT DEFAULT 'tcp', " +
                COLUMN_STATUS + " INTEGER DEFAULT 0, " +
                COLUMN_CREATED_AT + " INTEGER, " +
                COLUMN_UPDATED_AT + " INTEGER, " +
                COLUMN_BYTES_TRANSFERRED + " INTEGER DEFAULT 0, " +
                COLUMN_ERROR_MESSAGE + " TEXT)";
        
        Log.d("PortForward", "Creating table with SQL: " + createTable);
        db.execSQL(createTable);
        Log.d("PortForward", "Table created successfully");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        onCreate(db);
    }

    public long addTask(PortForwardTask task) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        fillValues(values, task);
        Log.d("PortForward", "Adding task: " + task.getName() + ", remoteIp: " + task.getRemoteIp() + ", remotePort: " + task.getRemotePort() + ", localPort: " + task.getLocalPort() + ", protocol: " + task.getProtocol());
        long id = db.insert(TABLE_TASKS, null, values);
        Log.d("PortForward", "Task inserted with id: " + id);
        task.setId(id);
        return id;
    }

    public void updateTask(PortForwardTask task) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        fillValues(values, task);
        db.update(TABLE_TASKS, values, COLUMN_ID + " = ?", 
                new String[]{String.valueOf(task.getId())});
    }

    public void deleteTask(long taskId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_TASKS, COLUMN_ID + " = ?", 
                new String[]{String.valueOf(taskId)});
    }

    public PortForwardTask getTask(long taskId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_TASKS, null, 
                COLUMN_ID + " = ?", new String[]{String.valueOf(taskId)},
                null, null, null);
        
        PortForwardTask task = null;
        if (cursor.moveToFirst()) {
            task = cursorToTask(cursor);
        }
        cursor.close();
        return task;
    }

    public List<PortForwardTask> getAllTasks() {
        List<PortForwardTask> tasks = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_TASKS, null, null, null, 
                null, null, COLUMN_CREATED_AT + " DESC");
        
        if (cursor.moveToFirst()) {
            do {
                tasks.add(cursorToTask(cursor));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return tasks;
    }

    private void fillValues(ContentValues values, PortForwardTask task) {
        values.put(COLUMN_NAME, task.getName());
        values.put(COLUMN_REMOTE_IP, task.getRemoteIp());
        values.put(COLUMN_REMOTE_PORT, task.getRemotePort());
        values.put(COLUMN_LOCAL_PORT, task.getLocalPort());
        values.put(COLUMN_PROTOCOL, task.getProtocol());
        values.put(COLUMN_STATUS, task.getStatus());
        values.put(COLUMN_CREATED_AT, task.getCreatedAt());
        values.put(COLUMN_UPDATED_AT, System.currentTimeMillis());
        values.put(COLUMN_BYTES_TRANSFERRED, task.getBytesTransferred());
        values.put(COLUMN_ERROR_MESSAGE, task.getErrorMessage());
    }

    private PortForwardTask cursorToTask(Cursor cursor) {
        PortForwardTask task = new PortForwardTask();
        task.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)));
        task.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME)));
        task.setRemoteIp(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_REMOTE_IP)));
        task.setRemotePort(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_REMOTE_PORT)));
        task.setLocalPort(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_LOCAL_PORT)));
        task.setProtocol(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PROTOCOL)));
        task.setStatus(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
        task.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT)));
        task.setUpdatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_UPDATED_AT)));
        task.setBytesTransferred(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_BYTES_TRANSFERRED)));
        task.setErrorMessage(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ERROR_MESSAGE)));
        return task;
    }
}
