package mcp.tool;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DummyTool
{
    @Tool(name = "greet", description = "Returns a greeting")
    public String greet(@ToolParam(name = "name") String name)
    {
        return "Hello, " + name + "!";
    }

    @Tool(name = "add", description = "Adds two numbers")
    public String add(
        @ToolParam(name = "a") int a,
        @ToolParam(name = "b") int b)
    {
        return String.valueOf(a + b);
    }

    public String notATool()
    {
        return "ignored";
    }
}

// ==================== ToolRegistry 测试 ====================

class ToolRegistryTest
{
    private ToolRegistry registry;

    @BeforeEach
    void setUp()
    {
        registry = new ToolRegistry();
        registry.register(new DummyTool());
    }

    @Test
    void registerFindsAnnotatedMethods()
    {
        ToolRegistry.ToolEntry greet = registry.getTool("greet");
        ToolRegistry.ToolEntry add = registry.getTool("add");

        assertNotNull(greet);
        assertNotNull(add);
    }

    @Test
    void registerIgnoresNonAnnotatedMethods()
    {
        assertNull(registry.getTool("notATool"));
    }

    @Test
    void getToolsReturnsAllRegisteredTools()
    {
        List<Map<String, Object>> tools = registry.getTools();

        assertEquals(2, tools.size());

        for (Map<String, Object> tool : tools)
        {
            assertTrue(tool.containsKey("name"));
            assertTrue(tool.containsKey("description"));
            assertTrue(tool.containsKey("inputSchema"));
        }
    }

    @Test
    void getToolReturnsNullForUnknown()
    {
        assertNull(registry.getTool("nonexistent"));
    }
}

// ==================== ToolSchemaGenerator 测试 ====================

class ToolSchemaGeneratorTest
{
    @Test
    void generateSchemaForSingleParam() throws Exception
    {
        Method greetMethod = DummyTool.class.getDeclaredMethod("greet", String.class);
        Map<String, Object> schema = ToolSchemaGenerator.generate(greetMethod);

        assertEquals("object", schema.get("type"));

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        assertTrue(properties.containsKey("name"));
        @SuppressWarnings("unchecked")
        Map<String, Object> nameProp = (Map<String, Object>) properties.get("name");
        assertEquals("string", nameProp.get("type"));
    }

    @Test
    void generateSchemaForMultipleParams() throws Exception
    {
        Method addMethod = DummyTool.class.getDeclaredMethod("add", int.class, int.class);
        Map<String, Object> schema = ToolSchemaGenerator.generate(addMethod);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        assertTrue(properties.containsKey("a"));
        assertTrue(properties.containsKey("b"));

        @SuppressWarnings("unchecked")
        Map<String, Object> aProp = (Map<String, Object>) properties.get("a");
        assertEquals("integer", aProp.get("type"));
    }

    @Test
    void generateSchemaIncludesRequired() throws Exception
    {
        Method greetMethod = DummyTool.class.getDeclaredMethod("greet", String.class);
        Map<String, Object> schema = ToolSchemaGenerator.generate(greetMethod);

        @SuppressWarnings("unchecked")
        List<String> required = (List<String>) schema.get("required");

        assertTrue(required.contains("name"));
    }
}

// ==================== ToolInvoker 测试 ====================

class ToolInvokerTest
{
    private ToolInvoker invoker;

    @BeforeEach
    void setUp()
    {
        ToolRegistry registry = new ToolRegistry();
        registry.register(new DummyTool());
        invoker = new ToolInvoker(registry);
    }

    @Test
    void invokeStringParam()
    {
        Map<String, Object> result = invoker.invoke("greet", Map.of("name", "World"));

        assertNull(result.get("isError"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) result.get("content");

        assertEquals(1, content.size());
        assertEquals("text", content.get(0).get("type"));
        assertEquals("Hello, World!", content.get(0).get("text"));
    }

    @Test
    void invokeIntParams()
    {
        Map<String, Object> result = invoker.invoke("add", Map.of("a", 3, "b", 5));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) result.get("content");

        assertEquals("8", content.get(0).get("text"));
    }

    @Test
    void invokeUnknownTool()
    {
        Map<String, Object> result = invoker.invoke("nonexistent", Map.of());

        assertNotNull(result.get("isError"));
        assertEquals(true, result.get("isError"));
    }

    @Test
    void invokeWithStringIntArg()
    {
        Map<String, Object> result = invoker.invoke("add", Map.of("a", "10", "b", "20"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) result.get("content");

        assertEquals("30", content.get(0).get("text"));
    }

    @Test
    void invokeWithMissingRequiredParam()
    {
        Map<String, Object> result = invoker.invoke("greet", Map.of());

        assertNotNull(result.get("isError"));
        assertEquals(true, result.get("isError"));
    }
}
