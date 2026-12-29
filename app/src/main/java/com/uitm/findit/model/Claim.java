package com.uitm.findit.model;

/** Node "claims" dalam Firebase. */
public class Claim {
    public static final String PENDING = "pending";
    public static final String APPROVED = "approved";
    public static final String REJECTED = "rejected";

    public String claimId;
    public String itemId;
    public String itemTitle;
    public String tagId;
    public String claimantId;
    public String claimantName;
    public String claimantPhone;
    public String finderId;
    public String finderName;     // diisi bila finder approve
    public String finderPhone;    // diisi bila finder approve
    public String answerGiven;
    public String status;         // pending | approved | rejected
    public String handoverCode;   // kod dalam QR handover
    public long createdAt;

    public Claim() { }
}
