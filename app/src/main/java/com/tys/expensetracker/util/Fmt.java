package com.tys.expensetracker.util;
import java.text.*;
import java.util.*;


public class Fmt {
    // Locale Việt Nam cho số & tiền
    private static final Locale VI = new Locale("vi", "VN");
    private static final NumberFormat NF = NumberFormat.getInstance(VI);
    private static final DecimalFormat DF0 = (DecimalFormat) NumberFormat.getInstance(VI);
    static { DF0.applyPattern("###,###"); }


    // Chuẩn hóa tiền: 1000000 -> "1.000.000 đ"
    public static String money(double v){
        try { return DF0.format(Math.round(v)) + " đ"; } catch (Exception e) { return String.valueOf(v) + " đ"; }
    }
    // Tiền có dấu +/- (dùng khi muốn phân biệt thu/chi)
    public static String moneySigned(double v){
        String s = money(Math.abs(v));
        return (v < 0 ? "-" : "+") + s;
    }


    // Định dạng ngày cho server (YYYY-MM-DD)
    private static final ThreadLocal<SimpleDateFormat> ISO = ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd", Locale.US));
    // Định dạng ngày cho UI (DD/MM/YYYY)
    private static final ThreadLocal<SimpleDateFormat> UI = ThreadLocal.withInitial(() -> new SimpleDateFormat("dd/MM/yyyy", VI));


    public static String todayIso(){ return ISO.get().format(new Date()); }
    public static String toIso(Date d){ return ISO.get().format(d); }
    public static Date parseIso(String s){ try { return ISO.get().parse(s); } catch(Exception e){ return null; } }
    public static String isoToUi(String iso){ Date d = parseIso(iso); return d==null? iso : UI.get().format(d); }
}