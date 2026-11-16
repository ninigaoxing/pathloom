package com.pathloom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_kp_mastery")
public class UserKpMastery {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long kpId;
    private Integer mastery;
    private LocalDateTime updatedAt;
}
