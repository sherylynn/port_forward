package com.portforward.model;

import java.util.Date;

public class PortForwardTask {
    public static final int STATUS_STOPPED = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_CONNECTING = 2;
    public static final int STATUS_ERROR = 3;

    private long id;
    private String name;
    private String remoteIp;
    private int remotePort;
    private int localPort;
    private String protocol;
    private int status;
    private long createdAt;
    private long updatedAt;
    private long bytesTransferred;
    private String errorMessage;

    public PortForwardTask() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.status = STATUS_STOPPED;
        this.protocol = "tcp";
    }

    public PortForwardTask(String name, String remoteIp, int remotePort, int localPort, String protocol) {
        this();
        this.name = name;
        this.remoteIp = remoteIp;
        this.remotePort = remotePort;
        this.localPort = localPort;
        this.protocol = protocol;
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name != null ? name : "未命名任务"; }
    public void setName(String name) { this.name = name; }

    public String getRemoteIp() { return remoteIp; }
    public void setRemoteIp(String remoteIp) { this.remoteIp = remoteIp; }

    public int getRemotePort() { return remotePort; }
    public void setRemotePort(int remotePort) { this.remotePort = remotePort; }

    public int getLocalPort() { return localPort; }
    public void setLocalPort(int localPort) { this.localPort = localPort; }

    public String getProtocol() { return protocol; }
    public void setProtocol(String protocol) { this.protocol = protocol; }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public long getBytesTransferred() { return bytesTransferred; }
    public void setBytesTransferred(long bytesTransferred) { this.bytesTransferred = bytesTransferred; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getStatusText() {
        switch (status) {
            case STATUS_RUNNING: return "运行中";
            case STATUS_CONNECTING: return "连接中";
            case STATUS_ERROR: return "错误";
            default: return "已停止";
        }
    }

    public int getStatusColor() {
        switch (status) {
            case STATUS_RUNNING: return 0xFF00B42A;
            case STATUS_CONNECTING: return 0xFFFF7D00;
            case STATUS_ERROR: return 0xFFF53F3F;
            default: return 0xFF86909C;
        }
    }
}
