package com.pathloom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pathloom.entity.KnowledgePoint;
import com.pathloom.entity.UserKpMastery;
import com.pathloom.mapper.KnowledgePointMapper;
import com.pathloom.mapper.UserKpMasteryMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 掌握度是系统唯一的数据主线：图谱着色、雷达图、薄弱点、任务打卡都读写这张表。
 */
@Service
public class MasteryService {

    public static final int DEFAULT_MASTERY = 45;

    private final UserKpMasteryMapper masteryMapper;
    private final KnowledgePointMapper kpMapper;

    public MasteryService(UserKpMasteryMapper masteryMapper, KnowledgePointMapper kpMapper) {
        this.masteryMapper = masteryMapper;
        this.kpMapper = kpMapper;
    }

    public Map<Long, Integer> mapOf(Long userId) {
        List<UserKpMastery> rows = masteryMapper.selectList(
                new LambdaQueryWrapper<UserKpMastery>().eq(UserKpMastery::getUserId, userId));
        Map<Long, Integer> map = new HashMap<>();
        rows.forEach(row -> map.put(row.getKpId(), row.getMastery()));
        return map;
    }

    public int get(Long userId, Long kpId) {
        UserKpMastery row = masteryMapper.selectOne(new LambdaQueryWrapper<UserKpMastery>()
                .eq(UserKpMastery::getUserId, userId)
                .eq(UserKpMastery::getKpId, kpId)
                .last("limit 1"));
        return row == null ? DEFAULT_MASTERY : row.getMastery();
    }

    public int applyDelta(Long userId, Long kpId, int delta) {
        UserKpMastery row = masteryMapper.selectOne(new LambdaQueryWrapper<UserKpMastery>()
                .eq(UserKpMastery::getUserId, userId)
                .eq(UserKpMastery::getKpId, kpId)
                .last("limit 1"));
        int before = row == null ? DEFAULT_MASTERY : row.getMastery();
        int after = clamp(before + delta);
        if (row == null) {
            row = new UserKpMastery();
            row.setUserId(userId);
            row.setKpId(kpId);
            row.setMastery(after);
            row.setUpdatedAt(LocalDateTime.now());
            masteryMapper.insert(row);
        } else {
            row.setMastery(after);
            row.setUpdatedAt(LocalDateTime.now());
            masteryMapper.updateById(row);
        }
        return after;
    }

    /**
     * 新用户初始化掌握度：基于知识点 id 生成稳定且分布合理的初始值（38-74）。
     */
    public void seed(Long userId) {
        List<KnowledgePoint> points = kpMapper.selectList(null);
        for (KnowledgePoint kp : points) {
            UserKpMastery row = new UserKpMastery();
            row.setUserId(userId);
            row.setKpId(kp.getId());
            row.setMastery(seedValue(kp.getId()));
            row.setUpdatedAt(LocalDateTime.now());
            masteryMapper.insert(row);
        }
    }

    public static int seedValue(Long kpId) {
        return 38 + (int) ((kpId * 17) % 37);
    }

    public static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
