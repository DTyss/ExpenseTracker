package com.tys.expensetracker.api;
import androidx.annotation.NonNull;
import java.io.IOException;
import okhttp3.*;
import com.tys.expensetracker.util.Prefs;
import android.content.Context;


public class AuthInterceptor implements Interceptor {
    private final Context appCtx;
    public AuthInterceptor(Context c){
        this.appCtx = c.getApplicationContext();
    }

    @NonNull @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request req = chain.request();
        String token = Prefs.getToken(appCtx);
        if (token != null && !token.isEmpty()) {
            req = req.newBuilder().addHeader("Authorization", "Bearer " + token).build();
        }
        return chain.proceed(req);
    }
}
