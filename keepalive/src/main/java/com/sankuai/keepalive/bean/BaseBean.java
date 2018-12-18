package com.sankuai.keepalive.bean;

import com.google.gson.Gson;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Created by guangwei on 16/6/8.
 */
public class BaseBean<T> implements CacheBean, JsonBean<T> {

    @Override
    public int getCacheType() {
        return TYPE_FILE | TYPE_MEMORY;
    }

    @Override
    public String toJSONString() {
        return new Gson().toJson(this);
    }

    @Override
    public final JSONObject toJSONObject() {
        String jsonStr = toJSONString();
        JSONObject jsonObject = null;
        try {
            jsonObject = new JSONObject(jsonStr);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return jsonObject;
    }

    @Override
    public T parseJSON(String jsonStr) {
        return (T) new Gson().fromJson(jsonStr, this.getClass());
    }

    @Override
    public final T parseJSON(JSONObject jsonObject) {
        return parseJSON(jsonObject.toString());
    }
}
