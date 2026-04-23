package mcp.server;

import mcp.protocol.JsonRpcResponse;

import java.util.HashMap;
import java.util.Map;

/**
 * 处理 MCP initialize 请求
 * <p>
 * Client 连接后发的第一个请求就是 initialize。
 * 我们需要返回：
 * - protocolVersion：支持的协议版本
 * - capabilities：服务器有哪些能力（目前只有 tools）
 * - serverInfo：服务器名称和版本
 * <p>
 * 示例响应：
 * {
 * "protocolVersion": "2025-03-26",
 * "capabilities": { "tools": {} },
 * "serverInfo": { "name": "java-mcp-server", "version": "1.0.0" }
 * }
 */
public class InitializeHandler
{
    private final ServerConfig config;

    public InitializeHandler(ServerConfig config)
    {
        this.config = config;
    }

    /**
     * 处理 initialize 请求，返回服务器能力信息
     *
     * @param id 原始请求的 id，响应必须原样返回
     * @return JsonRpcResponse，result 里包含协议版本、能力、服务器信息
     */
    public JsonRpcResponse handle(Object id)
    {

        Map<String, Object> result = new HashMap<>();
        result.put("protocolVersion", config.getProtocolVersion());
        result.put("capabilities", new HashMap<String, Object>()
        {{
            put("tools", new HashMap<String, Object>());
        }});

        result.put("serverInfo", new HashMap<String, Object>()
        {{
            put("name", config.getName());
            put("version", config.getVersion());
        }});
        return new JsonRpcResponse(id, result, null);
    }
}
