package com.assignment.coreapi.util;

public class RedisKeyConstants {
    public static final String VIRALITY_SCORE_PREFIX = "post:%d:virality_score";
    public static final String BOT_COUNT_PREFIX = "post:%d:bot_count";
    public static final String COOLDOWN_PREFIX = "cooldown:bot_%d:human_%d";
    public static final String PENDING_NOTIFS_PREFIX = "user:%d:pending_notifs";
    public static final String NOTIF_THROTTLE_PREFIX = "user:%d:notif_cooldown";
    public static final String PENDING_NOTIFS_USERS_SET = "users_with_pending_notifs";
}
