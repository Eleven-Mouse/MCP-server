package mcp;

import mcp.resource.McpResource;
import mcp.resource.ResourceRegistry;
import mcp.resource.resources.ProjectFileResource;
import mcp.resource.resources.SystemInfoResource;
import mcp.server.McpServerHandler;
import mcp.server.ServerConfig;
import mcp.tool.ToolRegistry;
import mcp.tools.ProjectTool;
import mcp.tools.ResumeTool;
import mcp.transport.StdioTransport;

public class McpServer
{
    public static void main(String[] args) throws InterruptedException
    {
        ServerConfig config = new ServerConfig("java-mcp-server", "1.0.0", "2025-03-26");

        McpServerHandler handler = new McpServerHandler(config);
        StdioTransport transport = new StdioTransport();

        // 注册 Tools
        ToolRegistry toolRegistry = new ToolRegistry();
        toolRegistry.register(new ResumeTool());
        toolRegistry.register(new ProjectTool());
        handler.setToolRegistry(toolRegistry);

        // 注册 Resources
        ResourceRegistry resourceRegistry = new ResourceRegistry();
        resourceRegistry.register(new SystemInfoResource());
        resourceRegistry.register(new ProjectFileResource("pom.xml", "Maven POM", "Maven project configuration"));
        resourceRegistry.register(new ProjectFileResource("README.md", "README", "Project documentation"));
        handler.setResourceRegistry(resourceRegistry);

        // 连接 Handler 和 Transport
        handler.setSender(transport::send);
        transport.onMessage(handler);
        transport.start();

        transport.await();
    }
}
