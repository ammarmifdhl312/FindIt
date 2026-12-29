package com.uitm.findit.ui;

import android.os.Bundle;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.Query;
import com.uitm.findit.R;
import com.uitm.findit.adapter.ItemAdapter;
import com.uitm.findit.adapter.TextRowAdapter;
import com.uitm.findit.model.Claim;
import com.uitm.findit.model.Item;
import com.uitm.findit.util.DateUtils;
import com.uitm.findit.util.Db;

import java.util.ArrayList;
import java.util.List;

/** My posts atau My claims, ikut EXTRA_MODE. */
public class MyListActivity extends BaseListActivity {
    public static final String EXTRA_MODE = "mode";
    public static final String MODE_POSTS = "posts";
    public static final String MODE_CLAIMS = "claims";

    private final ItemAdapter itemAdapter = new ItemAdapter(item -> openItem(item.itemId));
    private final TextRowAdapter claimAdapter = new TextRowAdapter();

    private boolean showsPosts() {
        return MODE_POSTS.equals(getIntent().getStringExtra(EXTRA_MODE));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (binding == null) return;
        setTitle(showsPosts() ? "My posts" : "My claims");
        binding.list.setAdapter(showsPosts() ? itemAdapter : claimAdapter);
    }

    @Override
    protected Query createQuery(String uid) {
        return showsPosts()
                ? Db.items().orderByChild("postedBy").equalTo(uid)
                : Db.claims().orderByChild("claimantId").equalTo(uid);
    }

    @Override
    protected void showData(DataSnapshot snapshot) {
        List<Item> items = new ArrayList<>();
        List<TextRowAdapter.Row> rows = new ArrayList<>();
        for (DataSnapshot child : snapshot.getChildren()) {
            if (showsPosts()) {
                Item item = child.getValue(Item.class);
                if (item != null) items.add(0, item);
            } else {
                Claim claim = child.getValue(Claim.class);
                if (claim == null) continue;
                rows.add(0, new TextRowAdapter.Row(R.drawable.ic_check, claim.itemTitle,
                        claim.status.toUpperCase() + " \u2022 " + DateUtils.formatTime(claim.createdAt),
                        () -> openItem(claim.itemId), null));
            }
        }
        if (showsPosts()) itemAdapter.submit(items);
        else claimAdapter.submit(rows);
    }
}
