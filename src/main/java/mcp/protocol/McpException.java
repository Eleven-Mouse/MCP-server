package mcp.protocol;

public class McpException extends RuntimeException
{
    private final int code;

    public McpException(int code, String message)
    {
        super(message);
        this.code = code;
    }

    public McpException(int code, String message, Throwable cause)
    {
        super(message, cause);
        this.code = code;
    }

    public int getCode()
    {
        return code;
    }
}
