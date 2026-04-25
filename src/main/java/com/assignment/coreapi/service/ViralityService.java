package com.assignment.coreapi.service;

import com.assignment.coreapi.util.RedisKeyConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class ViralityService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    public void updateViralityScore(Long postId, int points) {
        String key = String.format(RedisKeyConstants.VIRALITY_SCORE_PREFIX, postId);
        redisTemplate.opsForValue().increment(key, points);
    }

    private final String checkGuardrailsScript = 
        "local cooldownKey = KEYS[1]\n" +
        "local botCountKey = KEYS[2]\n" +
        "local hasHuman = ARGV[1]\n" +
        "local currentBotCount = tonumber(redis.call('GET', botCountKey) or '0')\n" +
        "if currentBotCount >= 100 then\n" +
        "    return 0\n" +
        "end\n" +
        "if hasHuman == 'true' then\n" +
        "    if redis.call('EXISTS', cooldownKey) == 1 then\n" +
        "        return 0\n" +
        "    end\n" +
        "end\n" +
        "redis.call('INCR', botCountKey)\n" +
        "if hasHuman == 'true' then\n" +
        "    redis.call('SETEX', cooldownKey, 600, '1')\n" +
        "end\n" +
        "return 1\n";

    /**
     * Checks all atomic locks for a bot interaction.
     * Returns true if allowed, false if rejected.
     */
    public boolean checkBotGuardrails(Long postId, Long botId, Long humanAuthorId) {
        String botCountKey = String.format(RedisKeyConstants.BOT_COUNT_PREFIX, postId);
        String cooldownKey = humanAuthorId != null 
            ? String.format(RedisKeyConstants.COOLDOWN_PREFIX, botId, humanAuthorId)
            : "dummy_cooldown_key";
            
        java.util.List<String> keys = java.util.Arrays.asList(cooldownKey, botCountKey);
        String hasHuman = humanAuthorId != null ? "true" : "false";

        org.springframework.data.redis.core.script.DefaultRedisScript<Long> script = 
            new org.springframework.data.redis.core.script.DefaultRedisScript<>();
        script.setScriptText(checkGuardrailsScript);
        script.setResultType(Long.class);

        Long result = redisTemplate.execute(script, keys, hasHuman);
        return result != null && result == 1L;
    }
}
