package mcp.protocol;
import java.util.Map;
/*
 * JSON-RPC Notification
 *
 * {
 *   "jsonrpc": "2.0",
 *   "method": "subtract",
 *   "params": [42, 23]
 * }

 */
public class JsonRpcNotification extends JsonRpcMessage
{
    private String method;
    private Map<String,Object> params;

    public JsonRpcNotification(String method, Map<String,Object> params)
    {
        this.method = method;
        this.params = params;
    }

    public JsonRpcNotification()
    {
    }

    public void setMethod(String method)
    {
        this.method = method;
    }


    public String getMethod()
    {
        return method;
    }

    public void setParams(Map<String,Object> params)
    {
        this.params = params;
    }
    public Map<String,Object> getParams()
    {
        return params;
    }
}
