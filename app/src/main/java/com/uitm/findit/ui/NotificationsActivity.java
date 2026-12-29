package com.uitm.findit.ui;

import android.os.Bundle;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.Query;
import com.uitm.findit.R;
import com.uitm.findit.adapter.TextRowAdapter;
import com.uitm.findit.model.AppNotification;
import com.uitm.findit.util.DateUtils;
import com.uitm.findit.util.Db;

import java.util.ArrayList;
import java.util.List;

/** Sejarah notifikasi. Tekan untuk buka item, tekan ikon tong untuk padam. */
public class NotificationsActivity extends BaseListActivity {
    private final TextRowAdapter adapter = new TextRowAdapter();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (binding != null) binding.list.setAdapter(adapter);
    }

    @Override
    protected Query createQuery(String uid) {
        return Db.notifications().orderByChild("toUserId").equalTo(uid);
    }

    @Override
    protected void showData(DataSnapshot snapshot) {
        List<TextRowAdapter.Row> rows = new ArrayList<>();
        for (DataSnapshot child : snapshot.getChildren()) {
            AppNotification n = child.getValue(AppNotification.class);
            if (n == null) continue;
            rows.add(0, new TextRowAdapter.Row(R.drawable.ic_bell_blue, n.title, n.body + "\n" + DateUtils.formatTime(n.createdAt),
                    () -> { if (n.itemId != null) openItem(n.itemId); },
                    () -> child.getRef().removeValue()));
        }
        adapter.submit(rows);
    }
}
