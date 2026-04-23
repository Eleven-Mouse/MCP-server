package mcp.tool;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ToolSchemaGenerator
{

    public static Map<String, Object> generate(Method method)
    {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");


        Map<String, Object> properties = new HashMap<>();

        List<String> required = new ArrayList<>();


        for(Parameter parameter : method.getParameters()){
            if(parameter.getAnnotation(ToolParam.class) != null){

                ToolParam annotation = parameter.getAnnotation(ToolParam.class);
                Map<String, Object> prop = new HashMap<>();
                prop.put("type", mapType(parameter.getType()));
                prop.put("description", annotation.description());
                properties.put(annotation.name(), prop);
                if (annotation.required())
                {
                    required.add(annotation.name());
                }
            }
        }

        schema.put("properties", properties);
        if (!required.isEmpty())
        {
            schema.put("required", required);
        }
        return schema;
    }


    private static String mapType(Class<?> type)
    {
        if (type == String.class) return "string";
        if (type == int.class || type == Integer.class) return "integer";
        if (type == boolean.class || type == Boolean.class) return "boolean";
        return "string"; // 默认
    }
}
