package org.example.decorator.decorators;

import org.example.decorator.core.DataSource;
import org.example.decorator.core.DataSourceDecorator;

import java.util.Base64;

/**
 * ConcreteDecorator —— 加密装饰器
 *
 * 展示装饰器的核心手法：在委托前后插入额外逻辑。
 *
 * 注意 write 和 read 的对称性：
 * - write: 先加密，再委托写入（前置增强）
 * - read:  先委托读取，再解密（后置增强）
 *
 * 这种「对称装饰」在 IO 流装饰器中极为常见（Java IO 库就是这么设计的）。
 */
public class EncryptionDecorator extends DataSourceDecorator {

    public EncryptionDecorator(DataSource wrappee) {
        super(wrappee);
    }

    @Override
    public void writeData(String data) {
        System.out.println("[Encryption] 加密数据...");
        String encrypted = Base64.getEncoder().encodeToString(data.getBytes());
        super.writeData(encrypted);
    }

    @Override
    public String readData() {
        String data = super.readData();
        System.out.println("[Encryption] 解密数据...");
        return new String(Base64.getDecoder().decode(data));
    }
}
