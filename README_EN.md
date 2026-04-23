<p align="center">

  <h1 align="center">Java MCP Server</h1>

  <h3 align="center">Building an MCP Server From Scratch — Zero SDK, Pure Java</h3>

  <p align="center">
    No MCP SDK dependency. The entire protocol layer built by hand:<br>
    JSON-RPC 2.0 codec / Transport / State Machine / Annotation-driven Tool System<br>
    All from scratch
  </p>

  <p align="center">
    <b>Language:</b>
    <a href="README.md">中文</a> |
    <a href="README_EN.md">English</a>
  </p>

  <p align="center">
    <img src="https://img.shields.io/badge/Java-17-orange" alt="Java 17">
    <img src="https://img.shields.io/badge/MCP%20Protocol-2025--03--26-blue" alt="MCP Protocol">
    <img src="https://img.shields.io/badge/JSON--RPC-2.0-green" alt="JSON-RPC 2.0">
    <img src="https://img.shields.io/badge/License-MIT-yellow" alt="MIT License">
  </p>

</p>

---

## What is This?

A from-scratch MCP (Model Context Protocol) Server implementation in pure Java.

While others reach for an SDK to get things done in one line, I chose to tear the entire protocol layer apart, understand it, and rebuild it myself:

- **JSON-RPC 2.0 Codec** — polymorphic message decoding based on field detection
- **Transport Layer** — pluggable `Transport` interface + Stdio implementation
- **Lifecycle State Machine** — thread-safe `AtomicReference<State>` management
- **Annotation-Driven Tool System** — `@Tool` + `@ToolParam` with auto-registration via reflection

Zero dependency on any MCP SDK. Connects directly to **Claude Desktop**, **Cursor**, or any MCP-compatible client.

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
│Notif.    │ Schema   │              │                │
│Error     │ Generator│              │                │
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
      → "initialize"     → InitializeHandler
      → "tools/list"     → ToolRegistry.getTools()
      → "tools/call"     → ToolInvoker → reflection → @Tool method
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
