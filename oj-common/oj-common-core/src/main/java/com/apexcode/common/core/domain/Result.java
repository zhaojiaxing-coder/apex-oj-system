package com.apexcode.common.core.domain;

import lombok.Data;

@Data
public class Result <T> {

 private int code;  //定义一些固定的code，前后端商量好的   0  1  请求成功  常量  2  3  枚举

 private String message;  //?  通常是code的辅助说明  一个code  对应一个msg

 private T data;  //请求某个接口返回的数据list  SysUser  泛型
}