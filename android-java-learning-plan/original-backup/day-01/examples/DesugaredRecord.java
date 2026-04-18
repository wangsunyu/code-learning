package com.example.day01;

import android.content.ContentValues;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Optional;

/**
 * 演示 Java record、Optional 作为返回值、以及 java.time 在 Android 中的使用。
 * 本示例依赖 coreLibraryDesugaringEnabled。
 */
public final class DesugaredRecord {

    /**
     * 透明数据载体。record 脱糖后变为 final class，
     * 带有 private final 字段和编译器生成的访问器/equals/hashCode/toString。
     */
    public record AuditEvent(
            String tag,
            Instant timestamp,
            Optional<String> detail
    ) {}

    /**
     * 将 Record 转换为 ContentValues，使用 RecordComponent 反射。
     * 适用于 Android SQLite 插入前的通用映射。
     */
    public static ContentValues recordToContentValues(Record record) throws ReflectiveOperationException {
        ContentValues cv = new ContentValues();
        for (RecordComponent rc : record.getClass().getRecordComponents()) {
            Object value = rc.getAccessor().invoke(record);
            if (value instanceof Optional<?> opt) {
                // Optional 不应直接存入数据库，unwrap 或跳过
                value = opt.orElse(null);
            }
            if (value instanceof Instant instant) {
                cv.put(rc.getName(), instant.toEpochMilli());
            } else if (value instanceof String s) {
                cv.put(rc.getName(), s);
            } else if (value != null) {
                cv.put(rc.getName(), value.toString());
            }
        }
        return cv;
    }

    /** 快速演示入口 */
    public static void demo() throws ReflectiveOperationException {
        AuditEvent event = new AuditEvent(
                "LOGIN",
                Instant.now(),
                Optional.of("user_123")
        );
        ContentValues cv = recordToContentValues(event);
        System.out.println(cv);
    }
}
