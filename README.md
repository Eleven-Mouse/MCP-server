# Java MCP Server

<p align="center">
  <strong>A hand-written MCP (Model Context Protocol) Server in Java — zero SDK dependencies</strong>
</p>

<p align="center">
  <a href="#english">English</a> | <a href="#中文">中文</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-orange" alt="Java 17">
  <img src="https://img.shields.io/badge/MCP%20Protocol-2025--03--26-blue" alt="MCP Protocol">
  <img src="https://img.shields.io/badge/JSON--RPC-2.0-green" alt="JSON-RPC 2.0">
  <img src="https://img.shields.io/badge/License-MIT-yellow" alt="MIT License">
</p>

---

<a id="english"></a>

## What is This?

A from-scratch MCP Server implementation in pure Java. The entire protocol layer — JSON-RPC 2.0 codec, transport, lifecycle state machine, annotation-driven tool system — is hand-written with **zero dependency on any MCP SDK**.

Connects directly to **Claude Desktop**, **Cursor**, or any MCP-compatible client via Stdio transport.

## Architecture

```
┌─────────────────────────────────────────────────────┐
│                   MCP Client                        │
│          (Claude Desktop / Cursor / etc.)           │
└──────────────────────┬──────────────────────────────┘
                       │ stdin / stdout (JSON-RPC 2.0)
┌──────────────────────▼──────────────────────────────┐
│                  StdioTransport                      │
│          BufferedReader + daemon Thread              │
├─────────────────────────────────────────────────────┤
│              McpServerHandler                       │
│    AtomicReference<State> state machine              │
│    UNINITIALIZED → INITIALIZING → OPERATIONAL        │
├──────────┬──────────┬──────────────┬────────────────┤
│Protocol  │  Tool    │   Resource   │   Exception    │
│Layer     │  System  │   System     │   Hierarchy    │
│          │          │              │                │
│JsonRpc   │ @Tool    │ McpResource  │ McpException   │
│Codec     │ @ToolParam│ ResourceReg │ ├JsonRpcExc    │
│Request   │ Registry │ SystemInfoR  │ ├ToolException │
│Response  │ Invoker  │ ProjectFileR │ └TransportExc │
│Notification│Schema  │              │                │
│Error     │Generator │              │                │
├──────────┴──────────┴──────────────┴────────────────┤
│               Tool Implementations                   │
│   ProjectTool │ ResumeTool                           │
│   (codeStats, dependencyAnalysis,                    │
│    complexityReport, engineeringCheck)               │
└─────────────────────────────────────────────────────┘
```

### Data Flow

```
Client sends JSON-RPC request via stdin
  → StdioTransport reads line, decodes via JsonRpcCodec
    → McpServerHandler dispatches by method name
      → "initialize"    → InitializeHandler
      → "tools/list"    → ToolRegistry.getTools()
      → "tools/call"    → ToolInvoker → reflection → @Tool method
      → "resources/list" → ResourceRegistry.listResources()
      → "resources/read" → ResourceRegistry.readResource(uri)
    → JsonRpcResponse encoded, written to stdout
  → Client receives response
```

## Tools

| Tool | Description |
|------|-------------|
| `analyzeProject` | Full project audit: directory tree, code stats, complexity, dependencies, engineering check → 9-stage interview-oriented report |
| `codeStats` | Code statistics by language: file count, total lines, code lines, comment lines, blank lines |
| `dependencyAnalysis` | Extract and categorize project dependencies from pom.xml / build.gradle |
| `complexityReport` | Java code complexity metrics: class/method counts, average density, largest files |
| `engineeringCheck` | Check engineering infrastructure: CI/CD, Docker, tests, logging, multi-env config |
| `readPdf` | Read PDF file content as text |
| `analyzeResume` | Read a PDF resume and generate a 10-stage audit against 2026 internet company standards |

## Resources

| URI | MIME Type | Description |
|-----|-----------|-------------|
| `mcp://system/info` | application/json | Runtime environment: Java version, OS, processors, memory usage |
| `mcp://project/pom.xml` | application/xml | Maven project configuration |
| `mcp://project/README.md` | text/plain | Project documentation |

## Quick Start

### Prerequisites

- **Java 17+** (uses pattern matching, text blocks, switch expressions)
- **Maven 3.6+**

### Build

```bash
git clone https://github.com/kunxing/java-mcp-server.git
cd java-mcp-server
mvn clean package
```

This produces a fat JAR at `target/java-mcp-server-1.0.0.jar`.

### Configure Claude Desktop

Edit `claude_desktop_config.json`:

```json
{
  "mcpServers": {
    "java-tools": {
      "command": "java",
      "args": ["-jar", "/path/to/java-mcp-server-1.0.0.jar"]
    }
  }
}
```

### Configure Cursor / VS Code

Create `.mcp.json` in your project root:

```json
{
  "mcpServers": {
    "java-mcp-server": {
      "command": "java",
      "args": ["-jar", "/path/to/java-mcp-server-1.0.0.jar"]
    }
  }
}
```

### Restart Your Client

The tools and resources will appear automatically after restart.

## Design Highlights

### Hand-Written JSON-RPC 2.0 Codec

Polymorphic message decoding based on field detection:

```
method + id     → JsonRpcRequest
method only     → JsonRpcNotification
result / error  → JsonRpcResponse
```

No external RPC library — just Jackson for JSON serialization.

### Annotation-Driven Tool System

Define a tool with zero boilerplate:

```java
public class MyTool {
    @Tool(name = "greet", description = "Returns a greeting")
    public String greet(@ToolParam(name = "name") String name) {
        return "Hello, " + name + "!";
    }
}
```

The framework handles:
- **ToolRegistry** — scans `@Tool` annotations via reflection, builds a method registry
- **ToolSchemaGenerator** — auto-generates JSON Schema from `@ToolParam` annotations
- **ToolInvoker** — resolves arguments by name, performs type conversion, invokes via reflection

### Thread-Safe State Machine

```
AtomicReference<State>: UNINITIALIZED → INITIALIZING → OPERATIONAL
```

The server rejects all tool/resource requests until the MCP handshake (`initialize` + `notifications/initialized`) completes.

### Custom Exception Hierarchy

```
McpException (base, carries protocol error code)
├── JsonRpcException    (-32700 Parse error, -32600 Invalid Request, etc.)
├── ToolException       (-32001 Not Found, -32002 Execution Failed, etc.)
└── TransportException  (-32050 Transport Error, -32051 Transport Closed)
```

### Pluggable Transport

The `Transport` interface decouples I/O from protocol logic:

```java
public interface Transport {
    void start();
    void send(JsonRpcMessage message);
    void onMessage(Consumer<JsonRpcMessage> handler);
    void close();
}
```

`StdioTransport` is the default implementation. Swap it for SSE, WebSocket, or any custom transport.

## Project Structure

```
src/main/java/mcp/
├── McpServer.java                # Entry point — wires everything together
├── protocol/
│   ├── JsonRpcCodec.java         # JSON-RPC 2.0 encode/decode
│   ├── JsonRpcMessage.java       # Abstract message base
│   ├── JsonRpcRequest.java       # Request with id, method, params
│   ├── JsonRpcResponse.java      # Response with result or error
│   ├── JsonRpcNotification.java  # One-way notification
│   ├── JsonRpcError.java         # Error object (code, message, data)
│   ├── McpException.java         # Base exception with error code
│   └── JsonRpcException.java     # Protocol-level errors
├── transport/
│   ├── Transport.java            # Pluggable transport interface
│   ├── StdioTransport.java       # stdin/stdout implementation
│   └── TransportException.java   # Transport errors
├── server/
│   ├── McpServerHandler.java     # Message dispatcher + state machine
│   ├── InitializeHandler.java    # MCP handshake handler
│   └── ServerConfig.java         # Server name, version, protocol version
├── tool/
│   ├── Tool.java                 # @Tool annotation
│   ├── ToolParam.java            # @ToolParam annotation
│   ├── ToolRegistry.java         # Annotation scanner + tool registry
│   ├── ToolInvoker.java          # Reflection-based argument resolution & invocation
│   ├── ToolSchemaGenerator.java  # JSON Schema from annotations
│   └── ToolException.java        # Tool execution errors
├── resource/
│   ├── McpResource.java          # Resource interface
│   ├── ResourceRegistry.java     # Resource management + content reading
│   └── resources/
│       ├── SystemInfoResource.java   # mcp://system/info
│       └── ProjectFileResource.java  # mcp://project/<file>
└── tools/
    ├── ProjectTool.java          # 5 project analysis tools
    └── ResumeTool.java           # 2 PDF/resume tools
```

## Tech Stack

| Category | Technology |
|----------|-----------|
| Language | Java 17 (pattern matching, text blocks, switch expressions) |
| JSON | Jackson 2.17.0 |
| PDF | Apache PDFBox 3.0.1 |
| Logging | SLF4J 2.0.12 + Logback 1.5.3 |
| Testing | JUnit 5.10.2 + Mockito 5.11.0 (30 tests) |
| Build | Maven 3.6+ with Shade Plugin (fat JAR) |

## Testing

```bash
mvn test
```

30 tests across all core modules:

| Test Class | Coverage |
|-----------|----------|
| `JsonRpcCodecTest` | encode, decode, round-trip, error handling (13 tests) |
| `ToolSystemTest` | ToolRegistry, ToolSchemaGenerator, ToolInvoker (10 tests) |
| `StdioTransportTest` | send, receive, multi-message, round-trip, close (7 tests) |

## Extending

### Add a New Tool

1. Create a class with methods annotated with `@Tool` and `@ToolParam`:

```java
package mcp.tools;

import mcp.tool.Tool;
import mcp.tool.ToolParam;

public class MyTool {
    @Tool(name = "myFunction", description = "Does something useful")
    public String myFunction(
        @ToolParam(name = "input", description = "The input") String input) {
        return "Processed: " + input;
    }
}
```

2. Register it in `McpServer.java`:

```java
toolRegistry.register(new MyTool());
```

That's it. The framework auto-generates JSON Schema and handles invocation.

### Add a New Resource

Implement `McpResource` and register in `McpServer.java`:

```java
resourceRegistry.register(new MyCustomResource());
```

## License

[MIT](LICENSE)

---

<a id="中文"></a>

## 这是什么？

一个纯 Java 从零实现的 MCP Server。整个协议层——JSON-RPC 2.0 编解码、传输层、生命周期状态机、注解驱动的工具系统——全部手写，**不依赖任何 MCP SDK**。

直接连接 **Claude Desktop**、**Cursor** 或任何兼容 MCP 的客户端（通过 Stdio 传输）。

## 架构

```
┌─────────────────────────────────────────────────────┐
│                   MCP 客户端                         │
│         (Claude Desktop / Cursor / 等)              │
└──────────────────────┬──────────────────────────────┘
                       │ stdin / stdout (JSON-RPC 2.0)
┌──────────────────────▼──────────────────────────────┐
│                  StdioTransport                      │
│          BufferedReader + daemon 线程                │
├─────────────────────────────────────────────────────┤
│              McpServerHandler                       │
│    AtomicReference<State> 状态机                     │
│    UNINITIALIZED → INITIALIZING → OPERATIONAL        │
├──────────┬──────────┬──────────────┬────────────────┤
│协议层     │  工具系统  │   资源系统    │   异常体系     │
│          │          │              │                │
│JsonRpc   │ @Tool    │ McpResource  │ McpException   │
│Codec     │ @ToolParam│ ResourceReg │ ├JsonRpcExc    │
│Request   │ Registry │ SystemInfoR  │ ├ToolException │
│Response  │ Invoker  │ ProjectFileR │ └TransportExc │
│Notification│Schema  │              │                │
│Error     │Generator │              │                │
├──────────┴──────────┴──────────────┴────────────────┤
│               工具实现                                │
│   ProjectTool │ ResumeTool                           │
│   (codeStats, dependencyAnalysis,                    │
│    complexityReport, engineeringCheck)               │
└─────────────────────────────────────────────────────┘
```

### 数据流

```
客户端通过 stdin 发送 JSON-RPC 请求
  → StdioTransport 读取一行，通过 JsonRpcCodec 解码
    → McpServerHandler 根据 method 分发
      → "initialize"    → InitializeHandler
      → "tools/list"    → ToolRegistry.getTools()
      → "tools/call"    → ToolInvoker → 反射调用 → @Tool 方法
      → "resources/list" → ResourceRegistry.listResources()
      → "resources/read" → ResourceRegistry.readResource(uri)
    → JsonRpcResponse 编码后写入 stdout
  → 客户端收到响应
```

## 工具列表

| 工具 | 说明 |
|------|------|
| `analyzeProject` | 全方位项目审计：目录树、代码统计、复杂度、依赖分析、工程化检查 → 九阶段面试导向报告 |
| `codeStats` | 按语言统计代码量：文件数、总行数、代码行、注释行、空行 |
| `dependencyAnalysis` | 从 pom.xml / build.gradle 中提取并分类项目依赖 |
| `complexityReport` | Java 代码复杂度指标：类/方法数量、平均密度、最大文件 |
| `engineeringCheck` | 检查工程化基础设施：CI/CD、Docker、测试、日志、多环境配置 |
| `readPdf` | 读取 PDF 文件内容并返回文本 |
| `analyzeResume` | 读取 PDF 简历，按 2026 互联网大厂标准进行十阶段全面审计 |

## 资源列表

| URI | MIME 类型 | 说明 |
|-----|-----------|------|
| `mcp://system/info` | application/json | 运行时环境：Java 版本、操作系统、处理器数、内存使用 |
| `mcp://project/pom.xml` | application/xml | Maven 项目配置 |
| `mcp://project/README.md` | text/plain | 项目文档 |

## 快速开始

### 环境要求

- **Java 17+**（使用了模式匹配、文本块、switch 表达式）
- **Maven 3.6+**

### 构建

```bash
git clone https://github.com/kunxing/java-mcp-server.git
cd java-mcp-server
mvn clean package
```

构建产物为 fat JAR：`target/java-mcp-server-1.0.0.jar`。

### 配置 Claude Desktop

编辑 `claude_desktop_config.json`：

```json
{
  "mcpServers": {
    "java-tools": {
      "command": "java",
      "args": ["-jar", "/path/to/java-mcp-server-1.0.0.jar"]
    }
  }
}
```

### 配置 Cursor / VS Code

在项目根目录创建 `.mcp.json`：

```json
{
  "mcpServers": {
    "java-mcp-server": {
      "command": "java",
      "args": ["-jar", "/path/to/java-mcp-server-1.0.0.jar"]
    }
  }
}
```

### 重启客户端

重启后工具和资源会自动加载。

## 设计亮点

### 手写 JSON-RPC 2.0 编解码器

基于字段检测的多态消息解码：

```
method + id     → JsonRpcRequest
仅有 method     → JsonRpcNotification
result / error  → JsonRpcResponse
```

不依赖外部 RPC 库，仅使用 Jackson 进行 JSON 序列化。

### 注解驱动的工具系统

零样板代码定义工具：

```java
public class MyTool {
    @Tool(name = "greet", description = "返回问候语")
    public String greet(@ToolParam(name = "name") String name) {
        return "Hello, " + name + "!";
    }
}
```

框架自动处理：
- **ToolRegistry** — 通过反射扫描 `@Tool` 注解，构建方法注册表
- **ToolSchemaGenerator** — 从 `@ToolParam` 注解自动生成 JSON Schema
- **ToolInvoker** — 按名称解析参数、类型转换、反射调用

### 线程安全的状态机

```
AtomicReference<State>: UNINITIALIZED → INITIALIZING → OPERATIONAL
```

服务器在 MCP 握手（`initialize` + `notifications/initialized`）完成前，拒绝所有工具/资源请求。

### 自定义异常体系

```
McpException（基类，携带协议错误码）
├── JsonRpcException    （-32700 解析错误, -32600 无效请求, 等）
├── ToolException       （-32001 工具未找到, -32002 执行失败, 等）
└── TransportException  （-32050 传输错误, -32051 传输关闭）
```

### 可插拔传输层

`Transport` 接口将 I/O 与协议逻辑解耦：

```java
public interface Transport {
    void start();
    void send(JsonRpcMessage message);
    void onMessage(Consumer<JsonRpcMessage> handler);
    void close();
}
```

`StdioTransport` 是默认实现。可替换为 SSE、WebSocket 或自定义传输。

## 项目结构

```
src/main/java/mcp/
├── McpServer.java                # 入口 — 组装所有组件
├── protocol/
│   ├── JsonRpcCodec.java         # JSON-RPC 2.0 编解码
│   ├── JsonRpcMessage.java       # 消息抽象基类
│   ├── JsonRpcRequest.java       # 请求（id, method, params）
│   ├── JsonRpcResponse.java      # 响应（result 或 error）
│   ├── JsonRpcNotification.java  # 单向通知
│   ├── JsonRpcError.java         # 错误对象（code, message, data）
│   ├── McpException.java         # 基础异常（携带错误码）
│   └── JsonRpcException.java     # 协议层错误
├── transport/
│   ├── Transport.java            # 可插拔传输接口
│   ├── StdioTransport.java       # stdin/stdout 实现
│   └── TransportException.java   # 传输层错误
├── server/
│   ├── McpServerHandler.java     # 消息分发器 + 状态机
│   ├── InitializeHandler.java    # MCP 握手处理器
│   └── ServerConfig.java         # 服务器名称、版本、协议版本
├── tool/
│   ├── Tool.java                 # @Tool 注解
│   ├── ToolParam.java            # @ToolParam 注解
│   ├── ToolRegistry.java         # 注解扫描器 + 工具注册表
│   ├── ToolInvoker.java          # 基于反射的参数解析与调用
│   ├── ToolSchemaGenerator.java  # 从注解生成 JSON Schema
│   └── ToolException.java        # 工具执行错误
├── resource/
│   ├── McpResource.java          # 资源接口
│   ├── ResourceRegistry.java     # 资源管理 + 内容读取
│   └── resources/
│       ├── SystemInfoResource.java   # mcp://system/info
│       └── ProjectFileResource.java  # mcp://project/<file>
└── tools/
    ├── ProjectTool.java          # 5 个项目分析工具
    └── ResumeTool.java           # 2 个 PDF/简历工具
```

## 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Java 17（模式匹配、文本块、switch 表达式） |
| JSON | Jackson 2.17.0 |
| PDF | Apache PDFBox 3.0.1 |
| 日志 | SLF4J 2.0.12 + Logback 1.5.3 |
| 测试 | JUnit 5.10.2 + Mockito 5.11.0（30 个测试） |
| 构建 | Maven 3.6+ + Shade 插件（fat JAR） |

## 测试

```bash
mvn test
```

30 个测试覆盖所有核心模块：

| 测试类 | 覆盖范围 |
|--------|---------|
| `JsonRpcCodecTest` | 编码、解码、往返测试、异常处理（13 个测试） |
| `ToolSystemTest` | ToolRegistry、ToolSchemaGenerator、ToolInvoker（10 个测试） |
| `StdioTransportTest` | 发送、接收、多消息、往返、关闭（7 个测试） |

## 扩展

### 添加新工具

1. 创建类，方法上添加 `@Tool` 和 `@ToolParam` 注解：

```java
package mcp.tools;

import mcp.tool.Tool;
import mcp.tool.ToolParam;

public class MyTool {
    @Tool(name = "myFunction", description = "做些有用的事")
    public String myFunction(
        @ToolParam(name = "input", description = "输入参数") String input) {
        return "处理结果: " + input;
    }
}
```

2. 在 `McpServer.java` 中注册：

```java
toolRegistry.register(new MyTool());
```

框架会自动生成 JSON Schema 并处理调用。

### 添加新资源

实现 `McpResource` 接口并在 `McpServer.java` 中注册：

```java
resourceRegistry.register(new MyCustomResource());
```

## 许可证

[MIT](LICENSE)
