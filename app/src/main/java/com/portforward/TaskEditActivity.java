package com.portforward;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import com.portforward.data.TaskDatabase;
import com.portforward.model.PortForwardTask;

import java.util.regex.Pattern;

public class TaskEditActivity extends AppCompatActivity {

    private static final Pattern IP_PATTERN = Pattern.compile(
        "^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$"
    );

    private TextInputEditText editTaskName, editRemoteIp, editRemotePort, editLocalPort;
    private RadioGroup radioProtocol;
    private MaterialButton btnSave;
    
    private TaskDatabase database;
    private Long editingTaskId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_edit);

        database = TaskDatabase.getInstance(this);

        // 先初始化视图
        initViews();
        
        // 检查是否是编辑模式
        editingTaskId = getIntent().getLongExtra("task_id", -1);
        if (editingTaskId != -1 && editingTaskId > 0) {
            setTitle("编辑任务");
            loadTaskData();
        } else {
            setTitle("创建任务");
        }

        setupListeners();
    }

    private void initViews() {
        editTaskName = findViewById(R.id.editTaskName);
        editRemoteIp = findViewById(R.id.editRemoteIp);
        editRemotePort = findViewById(R.id.editRemotePort);
        editLocalPort = findViewById(R.id.editLocalPort);
        radioProtocol = findViewById(R.id.radioProtocol);
        btnSave = findViewById(R.id.btnSave);
    }

    private void setupListeners() {
        btnSave.setOnClickListener(v -> saveTask());
    }

    private void loadTaskData() {
        PortForwardTask task = database.getTask(editingTaskId);
        if (task != null) {
            editTaskName.setText(task.getName());
            editRemoteIp.setText(task.getRemoteIp());
            editRemotePort.setText(String.valueOf(task.getRemotePort()));
            editLocalPort.setText(String.valueOf(task.getLocalPort()));
            
            if ("udp".equalsIgnoreCase(task.getProtocol())) {
                ((RadioButton) findViewById(R.id.radioUdp)).setChecked(true);
            } else {
                ((RadioButton) findViewById(R.id.radioTcp)).setChecked(true);
            }
        }
    }

    private void saveTask() {
        Log.d("PortForward", "saveTask() called");
        String name = editTaskName.getText() != null ? 
                editTaskName.getText().toString().trim() : "";
        String remoteIp = editRemoteIp.getText() != null ? 
                editRemoteIp.getText().toString().trim() : "";
        String remotePortStr = editRemotePort.getText() != null ? 
                editRemotePort.getText().toString().trim() : "";
        String localPortStr = editLocalPort.getText() != null ? 
                editLocalPort.getText().toString().trim() : "";

        Log.d("PortForward", "Input values - name: " + name + ", remoteIp: " + remoteIp + ", remotePortStr: " + remotePortStr + ", localPortStr: " + localPortStr);

        // 验证输入
        if (TextUtils.isEmpty(remoteIp)) {
            Log.d("PortForward", "Validation failed: remoteIp is empty");
            Toast.makeText(this, "请输入远程 IP", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!IP_PATTERN.matcher(remoteIp).matches()) {
            Log.d("PortForward", "Validation failed: IP pattern not matched for " + remoteIp);
            Toast.makeText(this, R.string.ip_format_error, Toast.LENGTH_SHORT).show();
            return;
        }
        Log.d("PortForward", "IP validation passed");

        int remotePort, localPort;
        try {
            remotePort = Integer.parseInt(remotePortStr);
            if (remotePort < 1 || remotePort > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            Log.d("PortForward", "Validation failed: remotePort invalid");
            Toast.makeText(this, R.string.port_range_error, Toast.LENGTH_SHORT).show();
            return;
        }
        Log.d("PortForward", "Remote port validation passed: " + remotePort);

        try {
            localPort = Integer.parseInt(localPortStr);
            if (localPort < 1 || localPort > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            Log.d("PortForward", "Validation failed: localPort invalid");
            Toast.makeText(this, R.string.port_range_error, Toast.LENGTH_SHORT).show();
            return;
        }
        Log.d("PortForward", "Local port validation passed: " + localPort);

        Log.d("PortForward", "Getting protocol from radio group");
        String protocol = ((RadioButton) findViewById(radioProtocol.getCheckedRadioButtonId()))
                .getText().toString().toLowerCase();
        Log.d("PortForward", "Protocol: " + protocol);

        if (editingTaskId != null && editingTaskId > 0) {
            // 更新任务
            PortForwardTask task = database.getTask(editingTaskId);
            if (task != null) {
                task.setName(TextUtils.isEmpty(name) ? "未命名任务" : name);
                task.setRemoteIp(remoteIp);
                task.setRemotePort(remotePort);
                task.setLocalPort(localPort);
                task.setProtocol(protocol);
                database.updateTask(task);
                Toast.makeText(this, R.string.task_updated, Toast.LENGTH_SHORT).show();
            }
        } else {
            // 创建新任务
            PortForwardTask task = new PortForwardTask(
                TextUtils.isEmpty(name) ? "未命名任务" : name,
                remoteIp,
                remotePort,
                localPort,
                protocol
            );
            long id = database.addTask(task);
            Log.d("PortForward", "Task added with id: " + id + ", total tasks: " + database.getAllTasks().size());
            Toast.makeText(this, R.string.task_created, Toast.LENGTH_SHORT).show();
        }

        finish();
    }
}
