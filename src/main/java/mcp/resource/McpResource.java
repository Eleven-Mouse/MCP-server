package mcp.resource;

public interface McpResource
{
    String getUri();

    String getName();

    String getDescription();

    String getMimeType();

    String read();
}
