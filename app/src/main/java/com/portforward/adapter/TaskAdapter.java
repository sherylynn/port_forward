package com.portforward.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.portforward.R;
import com.portforward.model.PortForwardTask;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    private List<PortForwardTask> tasks = new ArrayList<>();
    private final OnTaskClickListener listener;
    private final SimpleDateFormat dateFormat;

    public interface OnTaskClickListener {
        void onTaskClick(PortForwardTask task);
        void onTaskToggle(PortForwardTask task);
        void onTaskLongClick(PortForwardTask task);
    }

    public TaskAdapter(Context context, OnTaskClickListener listener) {
        this.listener = listener;
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
    }

    public void setTasks(List<PortForwardTask> tasks) {
        this.tasks = tasks;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        PortForwardTask task = tasks.get(position);
        holder.bind(task);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView taskName, taskStatus, remoteAddress, localPort, protocol, createdTime;
        MaterialButton btnToggle;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            taskName = itemView.findViewById(R.id.taskName);
            taskStatus = itemView.findViewById(R.id.taskStatus);
            remoteAddress = itemView.findViewById(R.id.remoteAddress);
            localPort = itemView.findViewById(R.id.localPort);
            protocol = itemView.findViewById(R.id.protocol);
            createdTime = itemView.findViewById(R.id.createdTime);
            btnToggle = itemView.findViewById(R.id.btnToggle);
        }

        void bind(PortForwardTask task) {
            taskName.setText(task.getName());
            taskStatus.setText(task.getStatusText());
            taskStatus.setBackgroundColor(task.getStatusColor());
            
            remoteAddress.setText(task.getRemoteIp() + ":" + task.getRemotePort());
            localPort.setText(String.valueOf(task.getLocalPort()));
            protocol.setText(task.getProtocol().toUpperCase(Locale.CHINA));
            createdTime.setText("创建时间：" + dateFormat.format(new Date(task.getCreatedAt())));

            btnToggle.setText(task.getStatus() == PortForwardTask.STATUS_RUNNING ? 
                    R.string.stop : R.string.start);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskClick(task);
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onTaskLongClick(task);
                    return true;
                }
                return false;
            });

            btnToggle.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskToggle(task);
                }
            });
        }
    }
}
