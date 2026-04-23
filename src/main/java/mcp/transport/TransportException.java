package mcp.transport;

import mcp.protocol.McpException;

public class TransportException extends McpException
{
    public static final int TRANSPORT_ERROR = -32050;
    public static final int TRANSPORT_CLOSED = -32051;

    public TransportException(int code, String message)
    {
        super(code, message);
    }

    public TransportException(int code, String message, Throwable cause)
    {
        super(code, message, cause);
    }
}
