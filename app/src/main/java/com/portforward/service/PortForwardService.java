package com.portforward.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.portforward.MainActivity;
import com.portforward.R;
import com.portforward.data.TaskDatabase;
import com.portforward.model.PortForwardTask;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PortForwardService extends Service {

    private static final String TAG = "PortForwardService";
    private static final String CHANNEL_ID = "port_forward_channel";
    private static final int NOTIFICATION_ID = 1001;

    public static final String ACTION_START_TASK = "com.portforward.START_TASK";
    public static final String ACTION_STOP_TASK = "com.portforward.STOP_TASK";
    public static final String ACTION_STOP_ALL = "com.portforward.STOP_ALL";

    private final Map<Long, PortForwardThread> runningTasks = new HashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private TaskDatabase database;

    @Override
    public void onCreate() {
        super.onCreate();
        database = TaskDatabase.getInstance(this);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            return START_STICKY;
        }

        String action = intent.getAction();
        
        if (ACTION_START_TASK.equals(action)) {
            long taskId = intent.getLongExtra("task_id", -1);
            if (taskId != -1) {
                startTask(taskId);
            }
        } else if (ACTION_STOP_TASK.equals(action)) {
            long taskId = intent.getLongExtra("task_id", -1);
            if (taskId != -1) {
                stopTask(taskId);
            }
        } else if (ACTION_STOP_ALL.equals(action)) {
            stopAllTasks();
        }

        updateNotification();
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopAllTasks();
        executor.shutdown();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "端口转发服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("显示端口转发任务状态");
            
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private void updateNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("端口转发")
                .setContentText("正在运行 " + runningTasks.size() + " 个任务")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();

        startForeground(NOTIFICATION_ID, notification);
    }

    private void startTask(long taskId) {
        PortForwardTask task = database.getTask(taskId);
        if (task == null) {
            Log.e(TAG, "Task not found: " + taskId);
            return;
        }

        // 如果任务已在运行，先停止
        if (runningTasks.containsKey(taskId)) {
            stopTask(taskId);
        }

        // 更新任务状态为连接中
        task.setStatus(PortForwardTask.STATUS_CONNECTING);
        database.updateTask(task);

        // 启动转发线程
        PortForwardThread thread = new PortForwardThread(task);
        runningTasks.put(taskId, thread);
        executor.submit(thread);
    }

    private void stopTask(long taskId) {
        PortForwardThread thread = runningTasks.remove(taskId);
        if (thread != null) {
            thread.stopForwarding();
        }

        // 更新任务状态为已停止
        PortForwardTask task = database.getTask(taskId);
        if (task != null) {
            task.setStatus(PortForwardTask.STATUS_STOPPED);
            database.updateTask(task);
        }
    }

    private void stopAllTasks() {
        for (Map.Entry<Long, PortForwardThread> entry : runningTasks.entrySet()) {
            entry.getValue().stopForwarding();
            
            PortForwardTask task = database.getTask(entry.getKey());
            if (task != null) {
                task.setStatus(PortForwardTask.STATUS_STOPPED);
                database.updateTask(task);
            }
        }
        runningTasks.clear();
    }

    private class PortForwardThread implements Runnable {
        private final PortForwardTask task;
        private ServerSocket serverSocket;
        private volatile boolean running = true;

        PortForwardThread(PortForwardTask task) {
            this.task = task;
        }

        @Override
        public void run() {
            try {
                // 创建本地服务器 socket
                serverSocket = new ServerSocket();
                serverSocket.setReuseAddress(true);
                serverSocket.bind(new InetSocketAddress(task.getLocalPort()));

                Log.i(TAG, "Listening on port " + task.getLocalPort());

                // 更新任务状态为运行中
                task.setStatus(PortForwardTask.STATUS_RUNNING);
                database.updateTask(task);

                // 接受连接
                while (running) {
                    try {
                        Socket clientSocket = serverSocket.accept();
                        Log.i(TAG, "Accepted connection from " + clientSocket.getRemoteSocketAddress());

                        // 为每个连接创建转发线程
                        executor.submit(new ForwardThread(clientSocket, task));
                    } catch (IOException e) {
                        if (running) {
                            Log.e(TAG, "Error accepting connection", e);
                        }
                    }
                }
            } catch (IOException e) {
                Log.e(TAG, "Error starting server on port " + task.getLocalPort(), e);
                task.setStatus(PortForwardTask.STATUS_ERROR);
                task.setErrorMessage(e.getMessage());
                database.updateTask(task);
            }
        }

        void stopForwarding() {
            running = false;
            try {
                if (serverSocket != null && !serverSocket.isClosed()) {
                    serverSocket.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "Error closing server socket", e);
            }
        }
    }

    private class ForwardThread implements Runnable {
        private final Socket clientSocket;
        private final PortForwardTask task;
        private Socket remoteSocket;
        private volatile boolean running = true;

        ForwardThread(Socket clientSocket, PortForwardTask task) {
            this.clientSocket = clientSocket;
            this.task = task;
        }

        @Override
        public void run() {
            try {
                // 连接远程服务器
                remoteSocket = new Socket();
                remoteSocket.connect(
                    new InetSocketAddress(task.getRemoteIp(), task.getRemotePort()),
                    10000 // 10 秒超时
                );

                Log.i(TAG, "Connected to remote: " + task.getRemoteIp() + ":" + task.getRemotePort());

                // 双向转发数据
                Thread toRemote = new Thread(new DataPump(clientSocket, remoteSocket, task));
                Thread toClient = new Thread(new DataPump(remoteSocket, clientSocket, task));
                
                toRemote.start();
                toClient.start();
                
                toRemote.join();
                toClient.join();

            } catch (Exception e) {
                Log.e(TAG, "Error in forward thread", e);
            } finally {
                closeSockets();
            }
        }

        private void closeSockets() {
            try {
                if (clientSocket != null && !clientSocket.isClosed()) {
                    clientSocket.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "Error closing client socket", e);
            }

            try {
                if (remoteSocket != null && !remoteSocket.isClosed()) {
                    remoteSocket.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "Error closing remote socket", e);
            }
        }
    }

    private class DataPump implements Runnable {
        private final Socket from;
        private final Socket to;
        private final PortForwardTask task;

        DataPump(Socket from, Socket to, PortForwardTask task) {
            this.from = from;
            this.to = to;
            this.task = task;
        }

        @Override
        public void run() {
            byte[] buffer = new byte[8192];
            int bytesRead;

            try {
                while (!from.isClosed() && !to.isClosed()) {
                    bytesRead = from.getInputStream().read(buffer);
                    if (bytesRead == -1) {
                        break;
                    }

                    to.getOutputStream().write(buffer, 0, bytesRead);
                    to.getOutputStream().flush();

                    // 更新流量统计
                    task.setBytesTransferred(task.getBytesTransferred() + bytesRead);
                }
            } catch (IOException e) {
                // 连接正常关闭或出错
            }
        }
    }
}
