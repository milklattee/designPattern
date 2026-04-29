package org.example.decorator.realworld;

import org.example.decorator.core.DataSource;
import org.example.decorator.core.DataSourceDecorator;

/**
 * 真实场景：权限校验装饰器
 *
 * 展示装饰器模式如何优雅地实现「横切关注点」—— 这正是 AOP 要解决的问题。
 *
 * 对比其他方案：
 * 1. 继承：FileDataSourceWithAuth, FileDataSourceWithAuthAndLog... 类爆炸
 * 2. 硬编码：在每个方法里 if(hasPermission)... 违反单一职责
 * 3. 装饰器：职责分离，可以灵活组合和移除
 *
 * Spring Security 的 FilterChain 本质上就是这种模式的变体。
 */
public class AuthDecorator extends DataSourceDecorator {

    private final String currentUser;
    private final String requiredRole;

    public AuthDecorator(DataSource wrappee, String currentUser, String requiredRole) {
        super(wrappee);
        this.currentUser = currentUser;
        this.requiredRole = requiredRole;
    }

    @Override
    public void writeData(String data) {
        checkPermission("WRITE");
        super.writeData(data);
    }

    @Override
    public String readData() {
        checkPermission("READ");
        return super.readData();
    }

    private void checkPermission(String operation) {
        // 简化的权限模型：用户名包含角色名即视为有权限
        boolean hasPermission = currentUser.toUpperCase().contains(requiredRole.toUpperCase());
        System.out.printf("[Auth] %s 操作 | 用户: %s | 需要角色: %s | %s%n",
                operation, currentUser, requiredRole,
                hasPermission ? "通过" : "拒绝");
        if (!hasPermission) {
            throw new SecurityException(
                    "用户 '" + currentUser + "' 没有 '" + requiredRole + "' 角色，无法执行 " + operation);
        }
    }
}
