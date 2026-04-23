package mcp.protocol;
import java.util.Map;

/*
 * JSON-RPC Request
 * {
 *   "jsonrpc": "2.0",
 *   "method": "subtract",
 *   "params": [42, 23],
 *   "id": 1
 * }
 */

public class JsonRpcRequest extends JsonRpcMessage
{
    private Object id;
    private String method;
    private Map<String, Object> params;

    public JsonRpcRequest()
    {
    }

    public JsonRpcRequest(Object id, String method, Map<String, Object> params)
    {
        this.id = id;
        this.method = method;
        this.params = params;
    }

    public Object getId()
    {
        return id;
    }

    public void setId(Object id)
    {
        this.id = id;
    }

    public String getMethod()
    {
        return method;
    }

    public void setMethod(String method)
    {
        this.method = method;
    }

    public Map<String, Object> getParams()
    {
        return params;
    }

    public void setParams(Map<String, Object> params)
    {
        this.params = params;
    }
}
