package com.uitm.findit.model;

/** Node "items" dalam Firebase. */
public class Item {
    public static final String LOST = "lost";
    public static final String FOUND = "found";
    public static final String OPEN = "open";
    public static final String CLAIMED = "claimed";
    public static final String RETURNED = "returned";

    public String itemId;
    public String postedBy;
    public String postedByName;
    public String tagId;          // hanya ada kalau item dijumpai melalui QR tag
    public String type;           // lost | found
    public String category;
    public String title;
    public String description;
    public String photoBase64;
    public double latitude;
    public double longitude;
    public long dateReported;     // tarikh hilang / dijumpai
    public long createdAt;        // masa post dibuat
    public String secretQuestion;
    public String secretAnswer;   // hash SHA-256, bukan jawapan asal
    public String status;         // open | claimed | returned

    public Item() { }
}
