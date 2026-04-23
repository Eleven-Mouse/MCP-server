package mcp.tool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ToolRegistry
{
    private static final Logger log = LoggerFactory.getLogger(ToolRegistry.class);
    private final Map<String, ToolEntry> tools = new HashMap<>();

    public void register(Object toolInstance)
    {
        for (Method method : toolInstance.getClass().getDeclaredMethods())
        {
            Tool annotation = method.getAnnotation(Tool.class);
            if (annotation != null)
            {
                if (tools.containsKey(annotation.name()))
                {
                    log.warn("Tool '{}' already registered, overwriting", annotation.name());
                }
                tools.put(annotation.name(), new ToolEntry(method, toolInstance, annotation));
            }
        }
    }

    public List<Map<String, Object>> getTools()
    {
        List<Map<String, Object>> result = new ArrayList<>();
        for (ToolEntry entry : tools.values())
        {
            Map<String, Object> map = new HashMap<>();
            map.put("name", entry.getAnnotation().name());
            map.put("description", entry.getAnnotation().description());
            map.put("inputSchema", ToolSchemaGenerator.generate(entry.getMethod()));
            result.add(map);
        }
        return result;
    }

    public ToolEntry getTool(String name)
    {
        return tools.get(name);
    }

    public static class ToolEntry
    {
        private final Method method;
        private final Object instance;
        private final Tool annotation;

        public ToolEntry(Method method, Object instance, Tool annotation)
        {
            this.method = method;
            this.instance = instance;
            this.annotation = annotation;
        }

        public Object getInstance()
        {
            return instance;
        }

        public Method getMethod()
        {
            return method;
        }

        public Tool getAnnotation()
        {
            return annotation;
        }
    }
}
