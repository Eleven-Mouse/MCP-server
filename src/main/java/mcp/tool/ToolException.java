package mcp.tool;

import mcp.protocol.McpException;

public class ToolException extends McpException
{
    public static final int TOOL_NOT_FOUND = -32001;
    public static final int TOOL_EXECUTION_FAILED = -32002;
    public static final int TOOL_INVALID_PARAMS = -32003;

    public ToolException(int code, String message)
    {
        super(code, message);
    }

    public ToolException(int code, String message, Throwable cause)
    {
        super(code, message, cause);
    }
}
