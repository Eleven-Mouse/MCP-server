package mcp.tool;


import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/*
 * 注：RetentionPolicy.RUNTIME — 注解保留到运行时，反射才能读取。如果是 SOURCE 或 CLASS，运行时就读不到了
    @Target — 限制注解能用在什么地方，编译器会帮你检查

 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface ToolParam
{
    String name();
    String description() default "";
    boolean required() default true;
}
