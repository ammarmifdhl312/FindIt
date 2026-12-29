package com.uitm.findit;

import android.app.Application;

import com.uitm.findit.push.NotificationHelper;
import com.uitm.findit.util.MapUtils;

public class FindItApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.createChannel(this);
        MapUtils.init(this);
    }
}
