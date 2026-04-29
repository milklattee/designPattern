package org.example.decorator.decorators;

import org.example.decorator.core.DataSource;
import org.example.decorator.core.DataSourceDecorator;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * ConcreteDecorator —— 压缩装饰器
 *
 * 与 EncryptionDecorator 组合时，装饰顺序很重要：
 * - 先压缩后加密：Encryption(Compression(File))
 *   写入：原文 -> 压缩 -> 加密 -> 存储
 *   读取：存储 -> 解密 -> 解压 -> 原文
 *
 * - 先加密后压缩：Compression(Encryption(File))
 *   写入：原文 -> 加密 -> 压缩 -> 存储
 *   但加密后的数据几乎不可压缩（高熵），所以这种顺序是错误的！
 *
 * 这说明：装饰器虽然理论上可以任意组合，但实际中组合顺序有语义约束。
 * 这是装饰器模式的一个局限 —— 类型系统无法表达这种顺序约束。
 */
public class CompressionDecorator extends DataSourceDecorator {

    public CompressionDecorator(DataSource wrappee) {
        super(wrappee);
    }

    @Override
    public void writeData(String data) {
        System.out.println("[Compression] 压缩数据 (" + data.length() + " chars)...");
        String compressed = compress(data);
        System.out.println("[Compression] 压缩完成 (" + compressed.length() + " chars)");
        super.writeData(compressed);
    }

    @Override
    public String readData() {
        String data = super.readData();
        System.out.println("[Compression] 解压数据...");
        return decompress(data);
    }

    private String compress(String data) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            GZIPOutputStream gzip = new GZIPOutputStream(bos);
            gzip.write(data.getBytes());
            gzip.close();
            return Base64.getEncoder().encodeToString(bos.toByteArray());
        } catch (Exception e) {
            throw new RuntimeException("压缩失败", e);
        }
    }

    private String decompress(String data) {
        try {
            byte[] bytes = Base64.getDecoder().decode(data);
            GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(bytes));
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = gzip.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
            }
            return bos.toString();
        } catch (Exception e) {
            throw new RuntimeException("解压失败", e);
        }
    }
}
