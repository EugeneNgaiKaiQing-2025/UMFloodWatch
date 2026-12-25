# User model review

`User.java` is implemented in `com.um.floodwatch.model` with public fields name, role, commuteMode, subscribedZoneIds and createdAt. The document ID is the UID in users/{uid}. The role is self-declared and never grants authorization.

The local rules validate the profile keys, types and allowed values. Subscriptions contain at most five unique existing zone IDs. Only name, commuteMode and subscribedZoneIds may change. Creation uses a server timestamp and createdAt is immutable.

The SDK mapper compatibility test covers User. A/B should review the proposed subscription limit and field choices before production use.