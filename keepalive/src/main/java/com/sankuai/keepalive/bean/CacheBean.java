package com.sankuai.keepalive.bean;

/**
 * Created by guangwei on 16/6/8.
 */
public interface CacheBean {
    int TYPE_FILE = 0x01;
    int TYPE_MEMORY = TYPE_FILE >> 1;

    int getCacheType();
}
