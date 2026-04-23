package mcp.protocol;

/**
 * JSON-RPC 2.0 消息基类，所有消息共享 jsonrpc 字段
 *
 * {
 *   "jsonrpc": "2.0",
 *   "method": "subtract",
 *   "params": [42, 23],
 *   "id": 1
 * }
 */
public abstract class JsonRpcMessage
{
    private final String jsonrpc = "2.0";

    public String getJsonrpc()
    {
        return jsonrpc;
    }
}
