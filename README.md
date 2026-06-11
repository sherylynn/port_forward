# Port Forward 端口转发 Android 应用

一款基于原生 Android 开发的端口转发应用，无需后端服务，支持 TCP/UDP 协议，提供简洁的深色主题界面。

## 功能特性

- ✅ 端口转发任务管理（创建、编辑、删除）
- ✅ 支持 TCP 和 UDP 协议
- ✅ 远程 IP 地址配置
- ✅ 本地端口和远程端口自定义
- ✅ 前台服务保证后台稳定运行
- ✅ 实时显示任务运行状态
- ✅ SQLite 数据库持久化存储
- ✅ 深色主题界面（深空蓝 + 亮蓝配色）
- ✅ Material Design 设计风格

## 技术栈

- **开发语言**：Java
- **开发框架**：Android SDK
- **构建工具**：Gradle 8.7
- **UI 组件**：Material Components
- **数据存储**：SQLite
- **后台服务**：Foreground Service
- **网络通信**：Java Socket

## 项目结构

```
port_forward/
├── app/
│   ├── src/main/
│   │   ├── java/com/portforward/
│   │   │   ├── MainActivity.java          # 主界面
│   │   │   ├── TaskEditActivity.java      # 任务编辑界面
│   │   │   ├── adapter/TaskAdapter.java   # 列表适配器
│   │   │   ├── data/TaskDatabase.java     # SQLite 数据库
│   │   │   ├── model/PortForwardTask.java # 任务模型
│   │   │   └── service/PortForwardService.java # 端口转发服务
│   │   └── res/
│   │       ├── layout/                    # 布局文件
│   │       ├── values/                    # 颜色、字符串、主题
│   │       └── drawable/                  # 背景资源
│   └── build.gradle
├── build.gradle
├── settings.gradle
└── .gitignore
```

## 使用说明

### 创建任务

1. 打开应用
2. 点击右下角 `+` 按钮
3. 填写任务信息：
   - 任务名称（可选）
   - 远程 IP 地址
   - 远程端口
   - 本地端口
   - 选择协议（TCP/UDP）
4. 点击保存

### 编辑任务

- 点击任务列表中的任意任务即可进入编辑页面

### 启动/停止任务

- 点击任务卡片右侧的启动/停止按钮
- 启动后任务状态显示为"运行中"
- 停止后任务状态显示为"已停止"

### 删除任务

- 长按任务卡片，弹出确认对话框
- 点击删除确认

## 系统要求

- **最低 Android 版本**：Android 7.0 (API 24)
- **目标 Android 版本**：Android 14 (API 34)
- **权限要求**：
  - `INTERNET` - 网络通信
  - `ACCESS_NETWORK_STATE` - 网络状态检测
  - `FOREGROUND_SERVICE` - 前台服务
  - `POST_NOTIFICATIONS` - 通知权限（Android 13+）
  - `WAKE_LOCK` - 保持 CPU 运行
  - `RECEIVE_BOOT_COMPLETED` - 开机自启

## 构建说明

### 环境准备

- Android Studio 或命令行工具
- JDK 17+
- Android SDK 34
- Gradle 8.7

### 编译

```bash
./gradlew build
```

### 安装

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 开发说明

### 端口转发实现原理

应用通过 `ServerSocket` 监听本地端口，建立客户端连接后，使用 `Socket` 连接到远程服务器，然后在两个 Socket 之间进行数据转发。

```java
ServerSocket serverSocket = new ServerSocket(localPort);
while (true) {
    Socket clientSocket = serverSocket.accept();
    Socket remoteSocket = new Socket(remoteIp, remotePort);
    // 双向数据转发
}
```

### 数据库设计

```sql
CREATE TABLE tasks (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    remote_ip TEXT NOT NULL,
    remote_port INTEGER NOT NULL,
    local_port INTEGER NOT NULL,
    protocol TEXT NOT NULL,
    status INTEGER DEFAULT 0,
    created_at INTEGER NOT NULL
)
```

## 许可证

本项目仅供学习和个人使用。

## 贡献

欢迎提交 Issue 和 Pull Request。
