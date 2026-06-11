package com.portforward;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.portforward.adapter.TaskAdapter;
import com.portforward.data.TaskDatabase;
import com.portforward.model.PortForwardTask;
import com.portforward.service.PortForwardService;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements TaskAdapter.OnTaskClickListener {

    private RecyclerView recyclerView;
    private FloatingActionButton fabAdd;
    private View emptyView;
    private TaskAdapter adapter;
    private TaskDatabase database;
    
    private ActivityResultLauncher<String> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        database = TaskDatabase.getInstance(this);
        
        initViews();
        setupRecyclerView();
        setupListeners();
        setupPermissionLauncher();
        
        checkPermissions();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerView);
        fabAdd = findViewById(R.id.fabAdd);
        emptyView = findViewById(R.id.emptyView);
    }

    private void setupRecyclerView() {
        adapter = new TaskAdapter(this, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, TaskEditActivity.class);
            startActivity(intent);
        });
    }

    private void setupPermissionLauncher() {
        permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (!isGranted) {
                    Toast.makeText(this, "需要网络权限才能运行", Toast.LENGTH_LONG).show();
                }
            }
        );
    }

    private void checkPermissions() {
        List<String> permissionsToRequest = new ArrayList<>();
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        
        if (!permissionsToRequest.isEmpty()) {
            for (String permission : permissionsToRequest) {
                permissionLauncher.launch(permission);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTasks();
    }

    private void loadTasks() {
        List<PortForwardTask> tasks = database.getAllTasks();
        Log.d("PortForward", "loadTasks called, found " + tasks.size() + " tasks");
        adapter.setTasks(tasks);
        
        if (tasks.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }

    @Override
    public void onTaskClick(PortForwardTask task) {
        // 点击任务，进入编辑模式
        Intent intent = new Intent(this, TaskEditActivity.class);
        intent.putExtra("task_id", task.getId());
        startActivity(intent);
    }

    @Override
    public void onTaskToggle(PortForwardTask task) {
        if (task.getStatus() == PortForwardTask.STATUS_RUNNING) {
            // 停止任务
            stopTask(task);
        } else {
            // 启动任务
            startTask(task);
        }
    }

    @Override
    public void onTaskLongClick(PortForwardTask task) {
        String[] options = {
            getString(R.string.copy_and_save),
            getString(R.string.delete)
        };
        new AlertDialog.Builder(this)
            .setTitle(R.string.select_action)
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    showCopyDialog(task);
                } else {
                    new AlertDialog.Builder(this)
                        .setTitle(R.string.confirm_delete)
                        .setMessage(R.string.confirm_delete_message)
                        .setPositiveButton(R.string.delete, (d, w) -> {
                            database.deleteTask(task.getId());
                            loadTasks();
                            Toast.makeText(this, R.string.task_deleted, Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
                }
            })
            .show();
    }

    private void showCopyDialog(PortForwardTask task) {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint(R.string.copy_task_name_hint);
        input.setText(task.getName() + " - 副本");

        new AlertDialog.Builder(this)
            .setTitle(R.string.copy_and_save)
            .setView(input)
            .setPositiveButton(R.string.save, (dialog, which) -> {
                String newName = input.getText().toString().trim();
                if (newName.isEmpty()) {
                    newName = task.getName() + " - 副本";
                }
                PortForwardTask newTask = new PortForwardTask(
                    newName,
                    task.getRemoteIp(),
                    task.getRemotePort(),
                    task.getLocalPort(),
                    task.getProtocol()
                );
                database.addTask(newTask);
                loadTasks();
                Toast.makeText(this, R.string.task_copied, Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton(R.string.cancel, null)
            .show();
    }

    private void startTask(PortForwardTask task) {
        Intent intent = new Intent(this, PortForwardService.class);
        intent.setAction(PortForwardService.ACTION_START_TASK);
        intent.putExtra("task_id", task.getId());
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        
        // 更新任务状态为运行中
        task.setStatus(PortForwardTask.STATUS_RUNNING);
        database.updateTask(task);
        loadTasks();
        
        Toast.makeText(this, "启动任务中...", Toast.LENGTH_SHORT).show();
    }

    private void stopTask(PortForwardTask task) {
        Intent intent = new Intent(this, PortForwardService.class);
        intent.setAction(PortForwardService.ACTION_STOP_TASK);
        intent.putExtra("task_id", task.getId());
        startService(intent);
        
        // 更新任务状态为已停止
        task.setStatus(PortForwardTask.STATUS_STOPPED);
        database.updateTask(task);
        loadTasks();
        
        Toast.makeText(this, "停止任务中...", Toast.LENGTH_SHORT).show();
    }
}
