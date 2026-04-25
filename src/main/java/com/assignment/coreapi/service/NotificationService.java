package com.assignment.coreapi.service;

import com.assignment.coreapi.util.RedisKeyConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class NotificationService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    public void processBotInteraction(Long humanUserId, Long botId) {
        String throttleKey = String.format(RedisKeyConstants.NOTIF_THROTTLE_PREFIX, humanUserId);
        
        Boolean isNew = redisTemplate.opsForValue().setIfAbsent(throttleKey, "1", 15, TimeUnit.MINUTES);
        
        if (Boolean.TRUE.equals(isNew)) {
            // No notification in the last 15 mins
            log.info("Push Notification Sent to User {}: Bot {} replied to your post", humanUserId, botId);
        } else {
            // Received notification recently, add to pending list
            String pendingKey = String.format(RedisKeyConstants.PENDING_NOTIFS_PREFIX, humanUserId);
            String message = String.format("Bot %d replied to your post", botId);
            
            redisTemplate.opsForList().rightPush(pendingKey, message);
            
            // Add user to the set of users with pending notifications for the cron job
            redisTemplate.opsForSet().add(RedisKeyConstants.PENDING_NOTIFS_USERS_SET, String.valueOf(humanUserId));
        }
    }

    @Scheduled(cron = "0 */5 * * * *") // Runs every 5 minutes
    public void sweepPendingNotifications() {
        Set<String> userIds = redisTemplate.opsForSet().members(RedisKeyConstants.PENDING_NOTIFS_USERS_SET);
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        for (String userIdStr : userIds) {
            String pendingKey = String.format(RedisKeyConstants.PENDING_NOTIFS_PREFIX, Long.parseLong(userIdStr));
            
            // Get all pending notifications and clear the list in a single go (well, we can fetch then delete)
            List<String> messages = redisTemplate.opsForList().range(pendingKey, 0, -1);
            if (messages != null && !messages.isEmpty()) {
                // Determine summary
                int total = messages.size();
                String firstBotMsg = messages.get(0); // e.g. "Bot X replied to your post"
                
                // Extract bot identifier if needed, but the assignment says:
                // "Summarized Push Notification: Bot X and [N] others interacted with your posts."
                // Since we store "Bot X replied...", we can do a simple summary:
                log.info("Summarized Push Notification for User {}: {} and {} others interacted with your posts.", 
                        userIdStr, firstBotMsg.replace(" replied to your post", ""), total - 1);
            }
            
            // Clear the list and remove user from the set
            redisTemplate.delete(pendingKey);
            redisTemplate.opsForSet().remove(RedisKeyConstants.PENDING_NOTIFS_USERS_SET, userIdStr);
        }
    }
}
