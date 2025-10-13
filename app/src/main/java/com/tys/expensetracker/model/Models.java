package com.tys.expensetracker.model;
import java.io.Serializable;
import java.util.List;


public class Models {
    public static class BaseRes<T>{
        public boolean ok; public String error; public T data;
    }
    public static class LoginRes { public boolean ok; public String error; public Data data; public static class Data { public String token; public User user; } }
    public static class RegisterReq{ public String email; public String full_name; public String password; public RegisterReq(String e,String n,String p){email=e;full_name=n;password=p;} }
    public static class LoginReq{ public String email; public String password; public LoginReq(String e,String p){email=e;password=p;} }
    public static class User{ public int id; public String email; public String full_name; }
    public static class Category{ public int id; public String name; public String type; }
    public static class Transaction implements Serializable { public int id; public int category_id; public double amount; public String note; public String trans_date; public String category_name; public String category_type; }
}