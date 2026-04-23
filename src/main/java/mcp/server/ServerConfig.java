package mcp.server;

/**
 * MCP Server 配置
 *
 * 存储服务器的名称、版本号、支持的协议版本。
 * Client 发 initialize 请求时，Server 用这些信息来回答"我是谁"。
 */
public class ServerConfig
{
    private final String name;
    private final String version;
    private final String protocolVersion;

    public ServerConfig(String name, String version, String protocolVersion)
    {
        this.name = name;
        this.version = version;
        this.protocolVersion = protocolVersion;
    }

    public String getName()
    {
        return name;
    }

    public String getVersion()
    {
        return version;
    }

    public String getProtocolVersion()
    {
        return protocolVersion;
    }
}
