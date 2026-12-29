package com.uitm.findit;

import android.app.Application;

import com.uitm.findit.push.NotificationHelper;

public class FindItApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.createChannel(this);
    }
}
