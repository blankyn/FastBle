package com.clj.blesample;

import android.app.Application;
import android.test.ApplicationTestCase;

/**
 * 旧版 ApplicationTestCase 测试入口，用于构造测试 Application。当前没有 BLE 操作断言。
 */
public class ApplicationTest extends ApplicationTestCase<Application> {
    /** 向旧版测试基类指定待创建的 Application 类型。 */
    public ApplicationTest() {
        super(Application.class);
    }
}