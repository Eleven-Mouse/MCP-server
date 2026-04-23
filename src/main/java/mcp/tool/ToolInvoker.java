package mcp.tool;

import java.lang.reflect.Parameter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ToolInvoker
{
    private final ToolRegistry registry;

    public ToolInvoker(ToolRegistry registry)
    {
        this.registry = registry;
    }

    public Map<String, Object> invoke(String toolName, Map<String, Object> arguments)
    {
        ToolRegistry.ToolEntry entry = registry.getTool(toolName);
        if (entry == null)
        {
            return makeError("Tool not found: " + toolName);
        }
        try
        {
            Object[] args = resolveArguments(entry.getMethod(), arguments);
            Object result = entry.getMethod().invoke(entry.getInstance(), args);
            return makeSuccess(String.valueOf(result));
        }
        catch (IllegalArgumentException e)
        {
            return makeError("Invalid arguments for tool '" + toolName + "': " + e.getMessage());
        }
        catch (Exception e)
        {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            return makeError("Tool execution failed: " + cause.getMessage());
        }
    }

    private Object[] resolveArguments(java.lang.reflect.Method method, Map<String, Object> arguments)
    {
        Parameter[] parameters = method.getParameters();
        Object[] args = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++)
        {
            Parameter param = parameters[i];
            ToolParam toolParam = param.getAnnotation(ToolParam.class);
            String paramName = (toolParam != null) ? toolParam.name() : param.getName();

            Object value = arguments.get(paramName);
            if (value == null && toolParam != null && toolParam.required())
            {
                throw new IllegalArgumentException("Missing required parameter: " + paramName);
            }
            args[i] = convertArg(value, param.getType());
        }
        return args;
    }

    private Map<String, Object> makeSuccess(String text)
    {
        Map<String, Object> contentItem = new HashMap<>();
        contentItem.put("type", "text");
        contentItem.put("text", text);

        Map<String, Object> result = new HashMap<>();
        result.put("content", List.of(contentItem));
        return result;
    }

    private Map<String, Object> makeError(String message)
    {
        Map<String, Object> contentItem = new HashMap<>();
        contentItem.put("type", "text");
        contentItem.put("text", message);

        Map<String, Object> result = new HashMap<>();
        result.put("isError", true);
        result.put("content", List.of(contentItem));
        return result;
    }

    private Object convertArg(Object value, Class<?> targetType)
    {
        if (value == null) return null;
        if (targetType == String.class) return value.toString();
        if (targetType == int.class || targetType == Integer.class)
            return Integer.parseInt(value.toString());
        if (targetType == boolean.class || targetType == Boolean.class)
            return Boolean.parseBoolean(value.toString());
        if (targetType == long.class || targetType == Long.class)
            return Long.parseLong(value.toString());
        if (targetType == double.class || targetType == Double.class)
            return Double.parseDouble(value.toString());
        return value.toString();
    }
}
