package mcp.protocol;

public class JsonRpcException extends McpException
{
    public static final int INVALID_JSON = -32700;
    public static final int INVALID_REQUEST = -32600;
    public static final int METHOD_NOT_FOUND = -32601;
    public static final int INVALID_PARAMS = -32602;
    public static final int INTERNAL_ERROR = -32603;

    public JsonRpcException(int code, String message)
    {
        super(code, message);
    }

    public JsonRpcException(int code, String message, Throwable cause)
    {
        super(code, message, cause);
    }
}
