package com.yupi.yuojcodesandbox.security;

import java.security.Permission;


public class DefaultSecurityManager extends SecurityManager {

    /**
     * 检查所有权限
     * @param perm   the requested permission.
     */
    @Override
    public void checkPermission(Permission perm) {
        // 默认不做任何限制
    }
}
