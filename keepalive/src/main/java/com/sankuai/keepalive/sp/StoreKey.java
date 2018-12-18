package com.sankuai.keepalive.sp;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author shen create on 2018/5/11.
 * MtSpManager 存储key优先从该注解获取
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface StoreKey {
    String key();
}
