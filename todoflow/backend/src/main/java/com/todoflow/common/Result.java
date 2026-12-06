package com.todoflow.common;
 
import lombok.Data;
 
import java.io.Serializable;
 
/**
 * 统一响应结构：{code, message, data, timestamp}
 */
@Data
public class Result<T> implements Serializable {
 
    private int code;
    private String message;
    private T data;
    private long timestamp;
 
    public Result() {
        this.timestamp = System.currentTimeMillis();
    }
 
    public static <T> Result<T> ok() {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMessage("操作成功");
        return r;
    }
 
    public static <T> Result<T> ok(T data) {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMessage("操作成功");
        r.setData(data);
        return r;
    }
 
    public static <T> Result<T> ok(String message, T data) {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMessage(message);
        r.setData(data);
        return r;
    }
 
    public static <T> Result<T> fail(int code, String message) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMessage(message);
        return r;
    }
 
    public static <T> Result<T> fail(String message) {
        return fail(500, message);
    }
}
