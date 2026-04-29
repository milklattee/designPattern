package org.example.decorator.core;

import java.util.HashMap;
import java.util.Map;

/**
 * ConcreteComponent 角色 —— 具体构件
 *
 * 这里用内存 Map 模拟文件系统，避免引入 IO 复杂度，聚焦于模式本身。
 * 真实项目中这会是真正的文件/数据库/网络操作。
 */
public class FileDataSource implements DataSource {

    /** 模拟文件系统的存储 */
    private static final Map<String, String> FILE_SYSTEM = new HashMap<>();

    private final String filename;

    public FileDataSource(String filename) {
        this.filename = filename;
    }

    @Override
    public void writeData(String data) {
        FILE_SYSTEM.put(filename, data);
        System.out.println("[FileDataSource] 写入文件 '" + filename + "': " + truncate(data, 50));
    }

    @Override
    public String readData() {
        String data = FILE_SYSTEM.getOrDefault(filename, "");
        System.out.println("[FileDataSource] 读取文件 '" + filename + "': " + truncate(data, 50));
        return data;
    }

    @Override
    public String describe() {
        return "File(" + filename + ")";
    }

    private String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "...(" + s.length() + " chars)";
    }
}
