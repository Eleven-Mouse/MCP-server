package mcp.protocol;

/*
 * JSON-RPC Error
 *
 * {
 *   "jsonrpc": "2.0",
 *   "error": {
 *     "code": -32600,
 *     "message": "Invalid Request",
 *     "data": "Optional application-specific error details"
 *   },
 *   "id": null
 * }

 */
public class JsonRpcError
{
    private Integer code;
    private String message;
    private Object data;
    public JsonRpcError()
    {
    }

    public JsonRpcError(Integer code, String message, Object data)
    {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public Integer getCode()
    {
        return code;
    }

    public void setCode(Integer code)
    {
        this.code = code  ;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }

    public Object getData()
    {
        return data;
    }

    public void setData(Object data)
    {
        this.data = data;
    }
}
