package com.um.floodwatch.model;

import com.google.firebase.Timestamp;
import java.util.List;

public class User {
    public String name;
    public String role;
    public String commuteMode;
    public List<String> subscribedZoneIds;
    public Timestamp createdAt;

    public User() {}
}