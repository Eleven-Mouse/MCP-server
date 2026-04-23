package mcp.server;

import mcp.protocol.JsonRpcError;
import mcp.protocol.JsonRpcMessage;
import mcp.protocol.JsonRpcNotification;
import mcp.protocol.JsonRpcRequest;
import mcp.protocol.JsonRpcResponse;
import mcp.resource.ResourceRegistry;
import mcp.tool.ToolInvoker;
import mcp.tool.ToolRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class McpServerHandler implements Consumer<JsonRpcMessage>
{
    private static final Logger log = LoggerFactory.getLogger(McpServerHandler.class);

    private enum State { UNINITIALIZED, INITIALIZING, OPERATIONAL }

    private final AtomicReference<State> state = new AtomicReference<>(State.UNINITIALIZED);

    private ToolRegistry toolRegistry;
    private ToolInvoker toolInvoker;
    private ResourceRegistry resourceRegistry;

    private final ServerConfig config;
    private final InitializeHandler initializeHandler;
    private Consumer<JsonRpcMessage> sender;

    public McpServerHandler(ServerConfig config)
    {
        this.config = config;
        this.initializeHandler = new InitializeHandler(config);
    }

    public void setToolRegistry(ToolRegistry toolRegistry)
    {
        this.toolRegistry = toolRegistry;
        this.toolInvoker = new ToolInvoker(toolRegistry);
    }

    public void setResourceRegistry(ResourceRegistry resourceRegistry)
    {
        this.resourceRegistry = resourceRegistry;
    }

    public void setSender(Consumer<JsonRpcMessage> sender)
    {
        this.sender = sender;
    }

    @Override
    public void accept(JsonRpcMessage message)
    {
        if (message instanceof JsonRpcRequest request)
        {
            handleRequest(request);
        }
        else if (message instanceof JsonRpcNotification notification)
        {
            handleNotification(notification);
        }
    }

    private void handleRequest(JsonRpcRequest request)
    {
        String method = request.getMethod();
        log.debug("Handling request: method={}, id={}", method, request.getId());

        switch (method)
        {
            case "initialize" -> handleInitialize(request);
            case "tools/list" -> handleToolsList(request);
            case "tools/call" -> handleToolsCall(request);
            case "resources/list" -> handleResourcesList(request);
            case "resources/read" -> handleResourcesRead(request);
            default -> sender.accept(makeError(request.getId(), -32601, "Method not found: " + method, null));
        }
    }

    private void handleInitialize(JsonRpcRequest request)
    {
        JsonRpcResponse response = initializeHandler.handle(request.getId());
        state.set(State.INITIALIZING);
        sender.accept(response);
    }

    private void handleToolsList(JsonRpcRequest request)
    {
        if (state.get() != State.OPERATIONAL)
        {
            sender.accept(makeError(request.getId(), -32002, "Server not initialized", null));
            return;
        }
        Map<String, Object> result = new HashMap<>();
        result.put("tools", toolRegistry.getTools());
        sender.accept(new JsonRpcResponse(request.getId(), result, null));
    }

    private void handleToolsCall(JsonRpcRequest request)
    {
        if (state.get() != State.OPERATIONAL)
        {
            sender.accept(makeError(request.getId(), -32002, "Server not initialized", null));
            return;
        }

        Map<String, Object> params = request.getParams();
        if (params == null)
        {
            sender.accept(makeError(request.getId(), -32602, "Missing params", null));
            return;
        }

        String toolName = (String) params.get("name");
        @SuppressWarnings("unchecked")
        Map<String, Object> arguments = (Map<String, Object>) params.get("arguments");

        Map<String, Object> toolResult = toolInvoker.invoke(toolName, arguments != null ? arguments : Map.of());
        sender.accept(new JsonRpcResponse(request.getId(), toolResult, null));
    }

    private void handleResourcesList(JsonRpcRequest request)
    {
        if (state.get() != State.OPERATIONAL)
        {
            sender.accept(makeError(request.getId(), -32002, "Server not initialized", null));
            return;
        }
        if (resourceRegistry == null)
        {
            sender.accept(makeError(request.getId(), -32601, "Resources not supported", null));
            return;
        }
        Map<String, Object> result = new HashMap<>();
        result.put("resources", resourceRegistry.listResources());
        sender.accept(new JsonRpcResponse(request.getId(), result, null));
    }

    private void handleResourcesRead(JsonRpcRequest request)
    {
        if (state.get() != State.OPERATIONAL)
        {
            sender.accept(makeError(request.getId(), -32002, "Server not initialized", null));
            return;
        }
        if (resourceRegistry == null)
        {
            sender.accept(makeError(request.getId(), -32601, "Resources not supported", null));
            return;
        }

        Map<String, Object> params = request.getParams();
        if (params == null)
        {
            sender.accept(makeError(request.getId(), -32602, "Missing params", null));
            return;
        }

        String uri = (String) params.get("uri");
        if (uri == null)
        {
            sender.accept(makeError(request.getId(), -32602, "Missing 'uri' parameter", null));
            return;
        }

        Map<String, Object> resourceResult = resourceRegistry.readResource(uri);
        if (resourceResult == null)
        {
            sender.accept(makeError(request.getId(), -32602, "Resource not found: " + uri, null));
            return;
        }
        sender.accept(new JsonRpcResponse(request.getId(), resourceResult, null));
    }

    private void handleNotification(JsonRpcNotification notification)
    {
        if ("notifications/initialized".equals(notification.getMethod()))
        {
            state.set(State.OPERATIONAL);
            log.info("Server state -> OPERATIONAL");
        }
    }

    private JsonRpcResponse makeError(Object id, int code, String msg, Object data)
    {
        if (id == null) return null;
        return new JsonRpcResponse(id, null, new JsonRpcError(code, msg, data));
    }

    public String getState()
    {
        return state.get().name();
    }
}
